package pe.farmaguard.yberia.modelo

import java.time.LocalDateTime

enum class EstadoTomaYberia(val etiqueta: String) {
    TOMADA("Tomada"),
    OMITIDA("Omitida"),
    OLVIDADA("Olvidada"),
    PENDIENTE("Pendiente");

    companion object {
        fun desde(valor: String?): EstadoTomaYberia = entries.firstOrNull { it.name == valor } ?: PENDIENTE
    }
}

data class TomaRegistradaYberia(
    val recordatorioId: Long,
    val medicamento: String,
    val programada: LocalDateTime,
    val estado: EstadoTomaYberia
)
