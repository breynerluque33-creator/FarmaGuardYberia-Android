package pe.farmaguard.yberia.modelo

enum class NivelRiesgoYberia(val etiqueta: String) {
    SEGURO("Seguro"),
    PRECAUCION("Precaución"),
    PELIGRO("Incompatible / Venta redundante")
}
