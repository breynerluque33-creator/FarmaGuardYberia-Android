package pe.farmaguard.yberia.servicio

import pe.farmaguard.yberia.modelo.MedicamentoYberia
import pe.farmaguard.yberia.modelo.NivelRiesgoYberia
import pe.farmaguard.yberia.modelo.RecordatorioYberia
import java.time.LocalDateTime
import java.time.LocalTime

data class AlertaYberia(val nivel: NivelRiesgoYberia, val titulo: String, val detalle: String)

data class InteraccionConocidaYberia(val con: String, val nivel: NivelRiesgoYberia, val explicacion: String)

data class InterpretacionListaYberia(val encontrados: List<MedicamentoYberia>, val noReconocidos: List<String>)

data class ItemCompraYberia(val medicamento: MedicamentoYberia, val unidadesDia: Int) {
    companion object {
        fun conDosisHabitual(medicamentoYberia: MedicamentoYberia) =
            ItemCompraYberia(medicamentoYberia, medicamentoYberia.unidadesDiaHabitual)
    }
}

data class ResultadoAnalisisYberia(
    val items: List<ItemCompraYberia>,
    val alertas: List<AlertaYberia>,
    val nivelGeneral: NivelRiesgoYberia
)

data class TomaProgramadaYberia(val recordatorio: RecordatorioYberia, val cuando: LocalDateTime)

data class ResultadoAutomaticoYberia(val creados: List<RecordatorioYberia>, val omitidos: List<String>)

data class PlanComidasYberia(val primera: LocalDateTime, val horas: List<LocalTime>, val horasFijas: String?)
