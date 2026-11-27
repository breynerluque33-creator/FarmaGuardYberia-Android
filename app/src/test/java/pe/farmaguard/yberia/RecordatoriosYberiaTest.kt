package pe.farmaguard.yberia

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import pe.farmaguard.yberia.modelo.MomentoComidaYberia
import pe.farmaguard.yberia.modelo.RecordatorioYberia
import pe.farmaguard.yberia.servicio.ItemCompraYberia
import pe.farmaguard.yberia.servicio.MedicamentoYberiaService
import pe.farmaguard.yberia.servicio.RecordatorioYberiaService
import pe.farmaguard.yberia.modelo.EstadoTomaYberia
import java.time.LocalDate
import java.time.LocalTime

class RecordatoriosYberiaTest {

    private val repositorioYberia = RepositorioPruebaYberia()
    private val medicamentosYberia = MedicamentoYberiaService(repositorioYberia)
    private val recordatoriosYberia = RecordatorioYberiaService(repositorioYberia)

    private fun medicamento(nombre: String) = medicamentosYberia.buscar(nombre)!!

    @Test
    fun primeraTomaVaConLaSiguienteComidaSegunElMomento() {
        val media = LocalDate.of(2026, 10, 21).atTime(10, 15)
        assertEquals(media.withHour(12).withMinute(30), RecordatorioYberiaService.primeraToma(MomentoComidaYberia.ANTES, media))
        assertEquals(media.withHour(13).withMinute(0), RecordatorioYberiaService.primeraToma(MomentoComidaYberia.DURANTE, media))
        assertEquals(media.withHour(13).withMinute(30), RecordatorioYberiaService.primeraToma(MomentoComidaYberia.DESPUES, media))
        assertEquals(media.withMinute(20), RecordatorioYberiaService.primeraToma(MomentoComidaYberia.INDIFERENTE, media))

        val noche = media.withHour(21)
        assertEquals(
            media.toLocalDate().plusDays(1).atTime(8, 30),
            RecordatorioYberiaService.primeraToma(MomentoComidaYberia.DESPUES, noche)
        )
    }

    @Test
    fun frecuenciaYDiasSalenDelCatalogo() {
        assertEquals(8, RecordatorioYberiaService.frecuenciaPara(3))
        assertEquals(12, RecordatorioYberiaService.frecuenciaPara(2))
        assertEquals(24, RecordatorioYberiaService.frecuenciaPara(1))
        assertEquals(6, RecordatorioYberiaService.frecuenciaPara(5))
        assertEquals(5, RecordatorioYberiaService.diasSugeridos(medicamento("Ibuprofeno")))
        assertEquals(RecordatorioYberiaService.DIAS_POR_DEFECTO, RecordatorioYberiaService.diasSugeridos(medicamento("Paracetamol")))
    }

    @Test
    fun agregaLaListaDelAnalisisSinDuplicarYAvisaALaAgenda() {
        var avisos = 0
        recordatoriosYberia.alCambiar { avisos++ }
        val naproxeno = medicamento("Naproxeno")
        val loratadina = medicamento("Loratadina")
        val ahora = LocalDate.now().atTime(10, 0)

        val resultado = recordatoriosYberia.agregarAutomaticos(
            listOf(ItemCompraYberia.conDosisHabitual(naproxeno), ItemCompraYberia.conDosisHabitual(loratadina)), ahora
        )
        assertEquals(listOf(naproxeno.nombre, loratadina.nombre), resultado.creados.map { it.medicamento })
        val creado = resultado.creados[0]
        assertNotNull(creado.id)
        assertEquals(naproxeno.momentoComida, creado.momentoComida)
        assertEquals(RecordatorioYberiaService.frecuenciaPara(naproxeno.unidadesDiaHabitual), creado.frecuenciaHoras)
        assertTrue(avisos > 0)

        val repetido = recordatoriosYberia.agregarAutomaticos(listOf(ItemCompraYberia.conDosisHabitual(naproxeno)), ahora)
        assertTrue(repetido.creados.isEmpty())
        assertEquals(listOf(naproxeno.nombre), repetido.omitidos)
    }

    @Test
    fun editarCambiaLosDatosYConservaElId() {
        val original = recordatoriosYberia.guardar(
            RecordatorioYberia(
                medicamento = "Omeprazol", frecuenciaHoras = 24, duracionDias = 14,
                momentoComida = MomentoComidaYberia.ANTES, horaInicio = "07:30",
                fechaInicio = LocalDate.now().toString(), notas = ""
            )
        )
        val editado = recordatoriosYberia.editar(
            original.id!!,
            RecordatorioYberia(
                medicamento = "Omeprazol", frecuenciaHoras = 12, duracionDias = 7,
                momentoComida = MomentoComidaYberia.ANTES, horaInicio = "07:00",
                fechaInicio = original.fechaInicio, notas = "En ayunas"
            )
        )
        assertEquals(original.id, editado.id)
        assertEquals(12, editado.frecuenciaHoras)
        assertEquals(7, editado.duracionDias)
        assertEquals("En ayunas", editado.notas)
        assertThrows(IllegalArgumentException::class.java) {
            recordatoriosYberia.editar(
                original.id,
                RecordatorioYberia(
                    medicamento = "Omeprazol", frecuenciaHoras = 0, duracionDias = 7,
                    momentoComida = MomentoComidaYberia.ANTES, horaInicio = "07:00",
                    fechaInicio = original.fechaInicio, notas = ""
                )
            )
        }
    }

    @Test
    fun medicamentoConComidasTresVecesAlDiaVaConCadaComida() {
        val media = LocalDate.of(2026, 10, 21).atTime(10, 15)
        val plan = RecordatorioYberiaService.planConComidas(MomentoComidaYberia.DESPUES, 8, media)!!
        assertEquals(listOf(LocalTime.of(8, 30), LocalTime.of(13, 30), LocalTime.of(20, 30)), plan.horas)
        assertEquals(media.withHour(13).withMinute(30), plan.primera)
        assertEquals("08:30,13:30,20:30", plan.horasFijas)
        assertEquals(
            listOf(LocalTime.of(7, 30), LocalTime.of(19, 30)),
            RecordatorioYberiaService.planConComidas(MomentoComidaYberia.ANTES, 12, media)!!.horas
        )
        assertEquals(null, RecordatorioYberiaService.planConComidas(MomentoComidaYberia.INDIFERENTE, 8, media))
        assertEquals(
            listOf(LocalTime.of(8, 0), LocalTime.of(13, 0), LocalTime.of(20, 0)),
            RecordatorioYberiaService.planConComidas(MomentoComidaYberia.INDIFERENTE, 8, media, siempre = true)!!.horas
        )
    }

    @Test
    fun recordatorioAutomaticoRespetaElMomentoDeComida() {
        val ahora = LocalDate.now().atTime(10, 15)
        val conComida = recordatoriosYberia.sugerir(medicamento("Ibuprofeno"), 8, 5, ahora)
        assertEquals(MomentoComidaYberia.DESPUES, conComida.momentoComida)
        assertEquals(listOf(LocalTime.of(8, 30), LocalTime.of(13, 30), LocalTime.of(20, 30)), recordatoriosYberia.horarios(conComida))
        val enAyunas = recordatoriosYberia.sugerir(medicamento("Omeprazol"), 24, 14, ahora)
        assertEquals("07:30", enAyunas.horaInicio)
        assertEquals("08:30,13:30,20:30", recordatoriosYberia.guardar(conComida).horasFijas)
    }

    @Test
    fun historialMarcaTomadasYOlvidadas() {
        val hoy = LocalDate.now()
        val r = recordatoriosYberia.guardar(
            RecordatorioYberia(
                medicamento = "Amoxicilina", frecuenciaHoras = 8, duracionDias = 7,
                momentoComida = MomentoComidaYberia.INDIFERENTE, horaInicio = "06:00",
                fechaInicio = hoy.toString(), notas = null
            )
        )
        val ahora = hoy.atTime(15, 30)
        recordatoriosYberia.registrarToma(r.id!!, hoy.atTime(6, 0), EstadoTomaYberia.TOMADA)
        val historial = recordatoriosYberia.historial(ahora)
        assertEquals(listOf(EstadoTomaYberia.OLVIDADA, EstadoTomaYberia.TOMADA), historial.map { it.estado })
        assertEquals(hoy.atTime(14, 0), historial.first().programada)
    }

    @Test
    fun avisaCuandoQuedanPocosDiasDeTratamiento() {
        val hoy = LocalDate.now()
        recordatoriosYberia.guardar(
            RecordatorioYberia(
                medicamento = "Amoxicilina", frecuenciaHoras = 8, duracionDias = 7,
                momentoComida = MomentoComidaYberia.INDIFERENTE, horaInicio = "08:00",
                fechaInicio = hoy.minusDays(5).toString(), notas = null
            )
        )
        val porTerminar = recordatoriosYberia.porTerminar(hoy)
        assertEquals(listOf("Amoxicilina"), porTerminar.map { it.medicamento })
        assertEquals(2L, recordatoriosYberia.diasRestantes(porTerminar[0], hoy))
        assertTrue(recordatoriosYberia.porTerminar(hoy.minusDays(3)).isEmpty())
    }
}
