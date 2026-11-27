package pe.farmaguard.yberia.modelo

data class RecordatorioYberia(
    val id: Long? = null,
    val medicamento: String,
    val frecuenciaHoras: Int,
    val duracionDias: Int,
    val momentoComida: MomentoComidaYberia,
    val horaInicio: String,
    val fechaInicio: String,
    val notas: String?,
    val intervaloDias: Int = 1,
    val activo: Boolean = true,
    val horasFijas: String? = null
) {
    val semanal: Boolean get() = intervaloDias == 7

    val conComidas: Boolean get() = !horasFijas.isNullOrBlank()

    fun actualizadoDesde(datos: RecordatorioYberia): RecordatorioYberia =
        datos.copy(id = id, activo = activo)

    companion object {
        fun cadaDias(
            medicamento: String,
            intervaloDias: Int,
            duracionDias: Int,
            momentoComida: MomentoComidaYberia,
            horaInicio: String,
            fechaInicio: String,
            notas: String?
        ): RecordatorioYberia = RecordatorioYberia(
            medicamento = medicamento,
            frecuenciaHoras = 24,
            duracionDias = duracionDias,
            momentoComida = momentoComida,
            horaInicio = horaInicio,
            fechaInicio = fechaInicio,
            notas = notas,
            intervaloDias = intervaloDias
        )
    }
}
