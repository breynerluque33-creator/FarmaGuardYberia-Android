package pe.farmaguard.yberia.datos

import pe.farmaguard.yberia.modelo.InteraccionYberia
import pe.farmaguard.yberia.modelo.MedicamentoYberia
import pe.farmaguard.yberia.modelo.RecordatorioYberia

interface RepositorioYberia {
    fun medicamentosPorNombre(): List<MedicamentoYberia>
    fun medicamentosPorId(): List<MedicamentoYberia>
    fun interacciones(): List<InteraccionYberia>
    fun recordatoriosRecientes(): List<RecordatorioYberia>
    fun recordatorio(id: Long): RecordatorioYberia?
    fun guardarRecordatorio(recordatorioYberia: RecordatorioYberia): RecordatorioYberia
    fun eliminarRecordatorio(id: Long)
}
