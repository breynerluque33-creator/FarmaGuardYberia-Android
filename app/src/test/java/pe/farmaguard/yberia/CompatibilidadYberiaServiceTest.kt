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
    fun catalogoAmpliadoTieneEntre150Y200Medicamentos() {
        assertTrue(medicamentosYberia.listarTodos().size in 150..200)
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
}
