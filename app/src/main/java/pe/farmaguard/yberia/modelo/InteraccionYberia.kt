package pe.farmaguard.yberia.modelo

import pe.farmaguard.yberia.util.TextoYberia

data class InteraccionYberia(
    val id: Long,
    val principioA: String,
    val principioB: String,
    val nivelRiesgo: NivelRiesgoYberia,
    val explicacion: String
) {
    fun involucra(principio1: String, principio2: String): Boolean =
        (TextoYberia.iguales(principioA, principio1) && TextoYberia.iguales(principioB, principio2)) ||
            (TextoYberia.iguales(principioA, principio2) && TextoYberia.iguales(principioB, principio1))
}
