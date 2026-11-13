package pe.farmaguard.yberia.modelo

enum class MomentoComidaYberia(val etiqueta: String) {
    ANTES("Antes de comer"),
    DURANTE("Durante la comida"),
    DESPUES("Después de comer"),
    INDIFERENTE("Con o sin comida");

    companion object {
        fun desde(valor: String?): MomentoComidaYberia =
            entries.firstOrNull { it.name == valor } ?: INDIFERENTE
    }
}
