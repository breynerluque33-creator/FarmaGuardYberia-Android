package pe.farmaguard.yberia.modelo

import pe.farmaguard.yberia.util.TextoYberia

data class MedicamentoYberia(
    val id: Long,
    val nombre: String,
    val principioActivo: String,
    val categoria: String,
    val concentracion: String?,
    val dosisMg: Double?,
    val dosisMaxUnidadMg: Double?,
    val dosisMaxDiariaMg: Double?,
    val unidadesDiaHabitual: Int,
    val dosisSugerida: String?,
    val momentoComida: MomentoComidaYberia,
    val requiereReceta: Boolean,
    val descripcion: String,
    val consejos: String?
) {
    val principios: List<String> by lazy {
        principioActivo.split("+").map { it.trim() }.filter { it.isNotEmpty() }
    }

    val principioPrincipal: String get() = principios.first()

    val nombreNormalizado: String by lazy { TextoYberia.normalizar(nombre) }

    val principioNormalizado: String by lazy { TextoYberia.normalizar(principioActivo) }

    val categoriaNormalizada: String by lazy { TextoYberia.normalizar(categoria) }

    override fun equals(other: Any?): Boolean = other is MedicamentoYberia && other.id == id

    override fun hashCode(): Int = id.hashCode()

    override fun toString(): String = nombre
}
