package pe.farmaguard.yberia.datos

import pe.farmaguard.yberia.modelo.InteraccionYberia
import pe.farmaguard.yberia.modelo.MedicamentoYberia
import pe.farmaguard.yberia.modelo.RecordatorioYberia
import pe.farmaguard.yberia.modelo.TomaRegistradaYberia
import java.time.LocalDateTime

interface RepositorioYberia {
    fun medicamentosPorNombre(): List<MedicamentoYberia>
    fun medicamentosPorId(): List<MedicamentoYberia>
    fun interacciones(): List<InteraccionYberia>
    fun recordatoriosRecientes(): List<RecordatorioYberia>
    fun recordatorio(id: Long): RecordatorioYberia?
    fun guardarRecordatorio(recordatorioYberia: RecordatorioYberia): RecordatorioYberia
    fun eliminarRecordatorio(id: Long)
    fun guardarToma(tomaYberia: TomaRegistradaYberia)
    fun tomasDesde(desde: LocalDateTime): List<TomaRegistradaYberia>
    fun botiquin(): List<Long>
    fun agregarAlBotiquin(medicamentoId: Long)
    fun quitarDelBotiquin(medicamentoId: Long)
    fun borrarDatosPersonales()
}
