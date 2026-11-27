package pe.farmaguard.yberia

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import pe.farmaguard.yberia.modelo.MomentoComidaYberia
import pe.farmaguard.yberia.modelo.NivelRiesgoYberia
import pe.farmaguard.yberia.modelo.RecordatorioYberia
import pe.farmaguard.yberia.servicio.CompatibilidadYberiaService
import pe.farmaguard.yberia.servicio.ItemCompraYberia
import pe.farmaguard.yberia.servicio.MedicamentoYberiaService
import pe.farmaguard.yberia.servicio.RecordatorioYberiaService
import pe.farmaguard.yberia.servicio.ResultadoAnalisisYberia
import pe.farmaguard.yberia.servicio.BotiquinYberiaService
import pe.farmaguard.yberia.util.SinonimosYberia
import pe.farmaguard.yberia.util.TextoYberia
import java.time.LocalDate
import java.time.LocalTime

class CompatibilidadYberiaServiceTest {

    private val repositorioYberia = RepositorioPruebaYberia()
    private val medicamentosYberia = MedicamentoYberiaService(repositorioYberia)
    private val compatibilidadYberia = CompatibilidadYberiaService(repositorioYberia)
    private val recordatoriosYberia = RecordatorioYberiaService(repositorioYberia)

    private fun analizar(vararg nombres: String): ResultadoAnalisisYberia {
        val items = nombres.map { ItemCompraYberia.conDosisHabitual(medicamentosYberia.buscar(it)!!) }
        return compatibilidadYberia.analizar(items, emptyList())
    }

    private fun titulos(resultado: ResultadoAnalisisYberia) = resultado.alertas.map { it.titulo }

    @Test
    fun productoSinProblemasEsSeguro() {
        assertEquals(NivelRiesgoYberia.SEGURO, analizar("Loratadina").nivelGeneral)
    }

    @Test
    fun mismoPrincipioActivoConDistintaMarcaEsDuplicidad() {
        val resultado = analizar("Paracetamol", "Panadol")
        assertEquals(NivelRiesgoYberia.PELIGRO, resultado.nivelGeneral)
        assertTrue(titulos(resultado).any { it.startsWith("Duplicidad") })
    }

    @Test
    fun dosAntiinflamatoriosSonIncompatibles() {
        val resultado = analizar("Advil", "Apronax")
        assertEquals(NivelRiesgoYberia.PELIGRO, resultado.nivelGeneral)
        assertTrue(titulos(resultado).any { it.startsWith("Interacción") })
    }

    @Test
    fun sumaDeParacetamolEntreProductosSuperaElMaximo() {
        assertTrue(titulos(analizar("Paracetamol", "Panadol", "Panadol Antigripal")).any { it.startsWith("Dosis diaria excesiva") })
    }

    @Test
    fun detectaInteraccionDeUnComponenteDentroDeUnProductoCombinado() {
        val resultado = analizar("Panadol Antigripal", "Losartán")
        assertTrue(resultado.alertas.any { it.titulo.startsWith("Interacción") && it.detalle.contains("Fenilefrina") })
    }

    @Test
    fun mismoGrupoSinReglaEsPosibleVentaRedundante() {
        assertTrue(titulos(analizar("Amoxicilina", "Azitromicina")).any { it.startsWith("Posible venta redundante") })
    }

    @Test
    fun interpretaListaConMarcasTildesYConcentraciones() {
        val lista = medicamentosYberia.interpretarLista("1) PANADOL x2, amoxicilina 500mg\n- losartan\nxyz123")
        assertEquals(listOf("Panadol", "Amoxicilina", "Losartán"), lista.encontrados.map { it.nombre })
        assertEquals(listOf("xyz123"), lista.noReconocidos)
    }

    @Test
    fun catalogoAmpliadoTieneEntre150Y250Medicamentos() {
        assertTrue(medicamentosYberia.listarTodos().size in 150..250)
    }

    @Test
    fun cadaReglaApuntaAComponentesOGruposExistentes() {
        val catalogo = medicamentosYberia.listarTodos()
        val principios = catalogo.flatMap { it.principios }.map { TextoYberia.normalizar(it) }.toSet()
        val categorias = catalogo.map { TextoYberia.normalizar(it.categoria) }.toSet()
        for (regla in repositorioYberia.interacciones()) {
            for (termino in listOf(regla.principioA, regla.principioB)) {
                val normalizado = TextoYberia.normalizar(termino)
                if (normalizado.startsWith("grupo:")) {
                    assertTrue("grupo de la regla ${regla.id}", normalizado.removePrefix("grupo:").trim() in categorias)
                } else {
                    assertTrue("componente de la regla ${regla.id}", normalizado in principios)
                }
            }
        }
    }

    @Test
    fun reglaDeGrupoDetectaDosAntiinflamatoriosSinReglaEspecifica() {
        val resultado = analizar("Meloxicam", "Arcoxia")
        assertEquals(NivelRiesgoYberia.PELIGRO, resultado.nivelGeneral)
        assertTrue(titulos(resultado).any { it.startsWith("Interacción") })
    }

    @Test
    fun reglaEspecificaTienePrioridadSobreLaDeGrupo() {
        assertEquals(1, titulos(analizar("Ibuprofeno", "Naproxeno")).count { it.startsWith("Interacción") })
    }

    @Test
    fun corticoideOInmunosupresorConAineEsAlertaGrave() {
        for (corticoide in listOf("Dexametasona", "Prednisona", "Betametasona", "Deflazacort", "Metotrexato")) {
            for (aine in listOf("Ibuprofeno", "Naproxeno", "Ketorolaco")) {
                assertTrue(
                    "$corticoide + $aine",
                    analizar(corticoide, aine).alertas.any {
                        it.nivel == NivelRiesgoYberia.PELIGRO && it.titulo.startsWith("Interacción")
                    }
                )
            }
        }
    }

    @Test
    fun tratamientosCronicosCombinadosNoSeMarcanComoVentaRedundante() {
        assertTrue(titulos(analizar("Losartán", "Amlodipino")).none { it.startsWith("Posible venta redundante") })
    }

    @Test
    fun interpretaFraseDictadaYTextoDeReceta() {
        assertEquals(
            listOf("Paracetamol", "Nastizol"),
            medicamentosYberia.interpretarFrase("Quiero analizar Paracetamol con Nastizol").encontrados.map { it.nombre }
        )
        assertEquals(
            listOf("Ibuprofeno 800 mg", "Panadol Antigripal"),
            medicamentosYberia.interpretarFrase("Rp. 1. Ibuprofeno 800mg c/8h\n2. Panadol Antigripal").encontrados.map { it.nombre }
        )
    }

    @Test
    fun recordatorioSemanalSoloTieneTomasCada7Dias() {
        val inicio = LocalDate.now()
        val semanal = recordatoriosYberia.guardar(
            RecordatorioYberia.cadaDias("Metotrexato", 7, 22, MomentoComidaYberia.INDIFERENTE, "09:00", inicio.toString(), null)
        )
        val nueve = listOf(LocalTime.of(9, 0))
        assertEquals(nueve, recordatoriosYberia.horariosDelDia(semanal, inicio))
        assertTrue(recordatoriosYberia.horariosDelDia(semanal, inicio.plusDays(1)).isEmpty())
        assertTrue(recordatoriosYberia.horariosDelDia(semanal, inicio.plusDays(6)).isEmpty())
        assertEquals(nueve, recordatoriosYberia.horariosDelDia(semanal, inicio.plusDays(7)))
        assertEquals(nueve, recordatoriosYberia.horariosDelDia(semanal, inicio.plusDays(21)))
        assertTrue(recordatoriosYberia.horariosDelDia(semanal, inicio.plusDays(28)).isEmpty())
        assertEquals(inicio.plusDays(7).atTime(9, 0), recordatoriosYberia.proximaToma(semanal, inicio.atTime(10, 0)))
    }

    @Test
    fun guardaRecordatorioYCalculaHorarios() {
        val guardado = recordatoriosYberia.guardar(
            RecordatorioYberia(
                medicamento = "Amoxicilina", frecuenciaHoras = 8, duracionDias = 7,
                momentoComida = MomentoComidaYberia.INDIFERENTE, horaInicio = "08:00",
                fechaInicio = LocalDate.now().toString(), notas = null
            )
        )
        assertNotNull(guardado.id)
        assertEquals(
            listOf(LocalTime.of(0, 0), LocalTime.of(8, 0), LocalTime.of(16, 0)),
            recordatoriosYberia.horarios(guardado)
        )
        assertEquals(
            listOf(LocalTime.of(8, 0), LocalTime.of(16, 0)),
            recordatoriosYberia.horariosDelDia(guardado, LocalDate.now())
        )
    }

    @Test
    fun sinonimosLlevanAlMismoPrincipioActivo() {
        listOf("Clorfenamina", "clorfeniramina", "Maleato de clorfenamina", "MALEATO DE CLORFENIRAMINA", "maleato de clorfeniramina 4 mg")
            .forEach { assertEquals(it, "Clorfenamina", medicamentosYberia.buscar(it)?.nombre) }
        assertEquals("Paracetamol", medicamentosYberia.buscar("Acetaminofén")?.nombre)
        assertEquals("Metamizol", medicamentosYberia.buscar("dipirona")?.nombre)
        assertTrue(TextoYberia.iguales("Clorfeniramina", "Clorfenamina"))
        assertTrue(!TextoYberia.iguales("Paracetamol", "Clorfenamina"))
        assertTrue(SinonimosYberia.otrosNombres("Clorfenamina").contains("Clorfeniramina"))
    }

    @Test
    fun filtroDelCatalogoDaLaMismaFichaConCualquierNombre() {
        assertEquals("Clorfenamina", medicamentosYberia.filtrar("clorfeniramina").first().nombre)
        assertEquals("Clorfenamina", medicamentosYberia.filtrar("clorfeni").first().nombre)
        assertEquals("Alprazolam", medicamentosYberia.filtrar("Xanax").first().nombre)
        assertEquals("Dr. Flu", medicamentosYberia.filtrar("dr flu").first().nombre)
        assertEquals("Ibuprofeno", medicamentosYberia.filtrar("ibuprofeno").first().nombre)
    }

    @Test
    fun marcasPeruanasSeReconocen() {
        assertEquals("Alprazolam", medicamentosYberia.buscar("Xanax")?.nombre)
        assertEquals("Metamizol", medicamentosYberia.buscar("Repriman")?.nombre)
        assertEquals("Cetirizina", medicamentosYberia.buscar("Findaler")?.nombre)
        assertEquals("Abubron BR", medicamentosYberia.buscar("Abudron BR")?.nombre)
        val drFlu = medicamentosYberia.buscar("dr flu")!!
        assertTrue(drFlu.principios.containsAll(listOf("Paracetamol", "Clorfenamina", "Dextrometorfano", "Fenilefrina")))
    }

    @Test
    fun marcaCompuestaSeComparaPorCadaComponente() {
        assertTrue(titulos(analizar("Dr. Flu", "Panadol")).any { it.startsWith("Duplicidad") })
        assertTrue(analizar("Dr. Flu", "Sertralina").alertas.any { it.titulo.startsWith("Interacción") })
        assertTrue(titulos(analizar("Abubron BR", "Amoxicilina")).any { it.startsWith("Duplicidad") })
        assertEquals(NivelRiesgoYberia.PELIGRO, analizar("Dolomax Plus", "Advil").nivelGeneral)
        assertTrue(analizar("Gaseovet MS", "Ciprofloxacino").alertas.any { it.titulo.startsWith("Interacción") })
    }

    @Test
    fun sinonimoEnUnaRecetaSeComparaComoElMismoComponente() {
        val lista = medicamentosYberia.interpretarLista("Maleato de clorfeniramina\nPanadol Antigripal")
        assertEquals(listOf("Clorfenamina", "Panadol Antigripal"), lista.encontrados.map { it.nombre })
        val resultado = compatibilidadYberia.analizar(lista.encontrados.map { ItemCompraYberia.conDosisHabitual(it) }, emptyList())
        assertTrue(titulos(resultado).any { it.startsWith("Duplicidad") })
    }

    @Test
    fun productoCompuestoEnUnaRecetaNoSeParteEnDos() {
        val lista = medicamentosYberia.interpretarLista("Amoxicilina 875 mg + Ácido clavulánico 125 mg\nLosartán + Hidroclorotiazida")
        assertEquals(listOf("Amoxicilina + Ácido clavulánico", "Losartán + Hidroclorotiazida"), lista.encontrados.map { it.nombre })
        assertTrue(lista.noReconocidos.isEmpty())
        assertEquals(listOf("Paracetamol", "Loratadina"), medicamentosYberia.interpretarLista("Paracetamol + Loratadina").encontrados.map { it.nombre })
    }

    @Test
    fun recetaGrandeAgrupaDuplicidadesEnUnaSolaAlerta() {
        val resultado = analizar("Paracetamol", "Panadol", "Nastizol", "Dr. Flu")
        assertEquals(2, titulos(resultado).count { it.startsWith("Duplicidad") })
        assertEquals(resultado.alertas.size, resultado.alertas.distinct().size)
    }

    @Test
    fun suplementosRepetidosSonPrecaucionYNoPeligro() {
        val duplicidades = analizar("Vitamina C 1 g", "Redoxon").alertas.filter { it.titulo.startsWith("Duplicidad") }
        assertTrue(duplicidades.isNotEmpty())
        assertTrue(duplicidades.all { it.nivel == NivelRiesgoYberia.PRECAUCION })
    }

    @Test
    fun tratamientoHabitualNoDaFalsosPositivosDeRedundancia() {
        assertTrue(titulos(analizar("Calcio + Vitamina D", "Ácido fólico", "Omega 3")).none { it.startsWith("Posible venta redundante") })
        assertTrue(titulos(analizar("Albendazol", "Nitazoxanida")).none { it.startsWith("Posible venta redundante") })
    }

    @Test
    fun botiquinGuardaYQuitaMedicamentos() {
        val botiquin = BotiquinYberiaService(repositorioYberia, medicamentosYberia)
        val losartan = medicamentosYberia.buscar("Losartán")!!
        botiquin.agregar(losartan)
        botiquin.agregar(losartan)
        assertEquals(listOf(losartan), botiquin.listar())
        val resultado = compatibilidadYberia.analizar(analizar("Ibuprofeno").items, emptyList(), botiquin.listar())
        assertTrue(resultado.alertas.any { it.titulo.startsWith("Interacción") })
        assertTrue(resultado.alertas.none { it.titulo.startsWith("Requiere receta") })
        botiquin.quitar(losartan)
        assertTrue(botiquin.listar().isEmpty())
    }
}
