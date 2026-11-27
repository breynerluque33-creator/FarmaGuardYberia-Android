package pe.farmaguard.yberia.util

import java.util.concurrent.ConcurrentHashMap

object SinonimosYberia {

    private const val ARCHIVO_YBERIA = "/sinonimos.txt"
    private const val MIN_PREFIJO_YBERIA = 3

    private val canonicoYberia = LinkedHashMap<String, String>()
    private val otrosNombresYberia = LinkedHashMap<String, MutableList<String>>()
    private val marcasYberia = LinkedHashMap<String, MutableList<String>>()
    private val cacheYberia = ConcurrentHashMap<String, String>()
    private val puntuacionYberia = Regex("(?<=\\p{L})[.\\-]")
    private val espaciosYberia = Regex("\\s+")
    private val patronYberia: Regex?

    init {
        cargar()
        val alternativas = canonicoYberia.keys
            .sortedByDescending { it.length }
            .joinToString("|") { Regex.escape(it) }
        patronYberia = if (alternativas.isEmpty()) null
        else Regex("(?<![\\p{L}\\d])(?:$alternativas)(?![\\p{L}\\d])")
    }

    fun canonico(texto: String?): String {
        val normalizado = preparar(texto)
        val patron = patronYberia ?: return normalizado
        if (normalizado.isEmpty()) return normalizado
        return cacheYberia.getOrPut(normalizado) {
            patron.replace(normalizado) { canonicoYberia.getValue(it.value) }
        }
    }

    fun terminosDeBusqueda(consulta: String?): Set<String> {
        val terminos = LinkedHashSet<String>()
        val canonica = canonico(consulta)
        if (canonica.isEmpty()) return terminos
        terminos += canonica
        val normalizada = preparar(consulta)
        if (normalizada.length >= MIN_PREFIJO_YBERIA) {
            canonicoYberia.forEach { (clave, valor) -> if (clave.startsWith(normalizada)) terminos += valor }
        }
        return terminos
    }

    fun coincide(texto: String?, terminos: Set<String>): Boolean {
        val objetivo = canonico(texto)
        return terminos.any { objetivo.contains(it) }
    }

    fun otrosNombres(principio: String): List<String> = otrosNombresYberia[canonico(principio)].orEmpty()

    fun marcas(principio: String): List<String> = marcasYberia[canonico(principio)].orEmpty()

    private fun preparar(texto: String?): String =
        TextoYberia.normalizar(texto).replace(puntuacionYberia, " ").replace(espaciosYberia, " ").trim()

    private fun cargar() {
        val entrada = SinonimosYberia::class.java.getResourceAsStream(ARCHIVO_YBERIA) ?: return
        var seccion = otrosNombresYberia
        entrada.bufferedReader(Charsets.UTF_8).useLines { lineas ->
            lineas.map { it.trim() }.filter { it.isNotEmpty() && !it.startsWith("#") }.forEach { linea ->
                when {
                    linea.equals("[sinonimos]", ignoreCase = true) -> seccion = otrosNombresYberia
                    linea.equals("[marcas]", ignoreCase = true) -> seccion = marcasYberia
                    '=' in linea -> {
                        val canonico = preparar(linea.substringBefore('='))
                        canonicoYberia.putIfAbsent(canonico, canonico)
                        linea.substringAfter('=').split(',').map { it.trim() }.forEach { alias ->
                            val clave = preparar(alias)
                            if (clave.isNotEmpty() && clave != canonico) {
                                canonicoYberia[clave] = canonico
                                seccion.getOrPut(canonico) { mutableListOf() } += alias
                            }
                        }
                    }
                }
            }
        }
    }
}
