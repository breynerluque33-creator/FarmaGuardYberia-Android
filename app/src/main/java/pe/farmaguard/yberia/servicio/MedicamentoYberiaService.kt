package pe.farmaguard.yberia.servicio

import pe.farmaguard.yberia.datos.RepositorioYberia
import pe.farmaguard.yberia.modelo.MedicamentoYberia
import pe.farmaguard.yberia.util.SinonimosYberia
import pe.farmaguard.yberia.util.TextoYberia
import java.util.TreeMap

class MedicamentoYberiaService(private val repositorioYberia: RepositorioYberia) {

    private val catalogoPorNombreYberia: List<MedicamentoYberia> by lazy { repositorioYberia.medicamentosPorNombre() }
    private val catalogoPorIdYberia: List<MedicamentoYberia> by lazy { repositorioYberia.medicamentosPorId() }

    fun listarTodos(): List<MedicamentoYberia> = catalogoPorNombreYberia

    fun porId(id: Long): MedicamentoYberia? = catalogoPorIdYberia.firstOrNull { it.id == id }

    fun buscar(texto: String): MedicamentoYberia? {
        val consulta = SinonimosYberia.canonico(texto)
        return buscarEn(catalogoPorIdYberia, consulta)
            ?: buscarEn(catalogoPorIdYberia, SinonimosYberia.canonico(TextoYberia.normalizar(texto).replace(CONCENTRACION_YBERIA, "")))
    }

    fun filtrar(texto: String, incluirCategoria: Boolean = false): List<MedicamentoYberia> {
        val terminos = SinonimosYberia.terminosDeBusqueda(texto)
        if (terminos.isEmpty()) return catalogoPorNombreYberia
        return catalogoPorNombreYberia
            .filter {
                SinonimosYberia.coincide(it.nombre, terminos) ||
                    SinonimosYberia.coincide(it.principioActivo, terminos) ||
                    (incluirCategoria && SinonimosYberia.coincide(it.categoria, terminos))
            }
            .sortedBy { prioridad(it, terminos) }
    }

    fun interpretarLista(texto: String): InterpretacionListaYberia {
        val encontrados = mutableListOf<MedicamentoYberia>()
        val noReconocidos = mutableListOf<String>()
        for (linea in texto.split(SEPARADORES_LINEA_YBERIA)) {
            val renglon = limpiar(linea)
            if (renglon.isEmpty()) continue
            val completo = if ('+' in renglon) buscarCompuesto(renglon) else null
            val partes = if (completo != null) listOf(renglon) else renglon.split('+')
            for (parte in partes) {
                val nombre = limpiar(parte)
                if (nombre.isEmpty()) continue
                val hallado = completo ?: buscar(nombre)
                if (hallado == null) {
                    noReconocidos += nombre
                } else if (hallado !in encontrados) {
                    encontrados += hallado
                }
            }
        }
        return InterpretacionListaYberia(encontrados, noReconocidos)
    }

    fun interpretarFrase(texto: String): InterpretacionListaYberia {
        val candidatos = LinkedHashMap<String, MedicamentoYberia>()
        for (m in catalogoPorIdYberia) {
            candidatos.putIfAbsent(normalizarParaFrase(m.nombre), m)
        }
        for (m in catalogoPorIdYberia) {
            if (m.principios.size == 1) {
                candidatos.putIfAbsent(normalizarParaFrase(m.principioActivo), m)
            }
        }

        val restante = StringBuilder(" " + normalizarParaFrase(texto) + " ")
        val porPosicion = TreeMap<Int, MedicamentoYberia>()
        candidatos.entries
            .sortedByDescending { it.key.length }
            .forEach { (clave, medicamentoYberia) ->
                val patron = Regex("(?<![\\p{L}\\d])" + Regex.escape(clave) + "(?![\\p{L}\\d])")
                var coincidencia = patron.find(restante)
                while (coincidencia != null) {
                    val inicio = coincidencia.range.first
                    val fin = coincidencia.range.last + 1
                    porPosicion.putIfAbsent(inicio, medicamentoYberia)
                    restante.replace(inicio, fin, " ".repeat(fin - inicio))
                    coincidencia = patron.find(restante, fin)
                }
            }
        return InterpretacionListaYberia(porPosicion.values.distinct(), emptyList())
    }

    private fun buscarCompuesto(renglon: String): MedicamentoYberia? {
        val buscados = componentes(renglon)
        return catalogoPorIdYberia.firstOrNull {
            componentes(it.nombre) == buscados || componentes(it.principioActivo) == buscados
        }
    }

    companion object {
        private val SEPARADORES_LINEA_YBERIA = Regex("[,;\\n\\r]+")
        private val CONCENTRACION_YBERIA = Regex("\\d+([.,]\\d+)?\\s*(mg|g|ml|mcg)?\\b")
        private val VINETA_INICIAL_YBERIA = Regex("^[\\s\\-*•\\d.)]+")
        private val CANTIDAD_FINAL_YBERIA = Regex("(?i)\\s+x\\s*\\d+$")
        private val UNIDAD_PEGADA_YBERIA = Regex("(\\d)\\s*(mg|g|ml|mcg)\\b")
        private val NO_PALABRA_YBERIA = Regex("[^\\p{L}\\d.]+")
        private val NO_LETRA_YBERIA = Regex("[^\\p{L}\\s]")

        private fun limpiar(texto: String): String =
            CANTIDAD_FINAL_YBERIA.replaceFirst(VINETA_INICIAL_YBERIA.replaceFirst(texto, ""), "").trim()

        private fun componentes(texto: String): Set<String> =
            texto.split('+')
                .map {
                    SinonimosYberia.canonico(
                        TextoYberia.normalizar(it).replace(CONCENTRACION_YBERIA, "").replace(NO_LETRA_YBERIA, " ")
                    )
                }
                .filter { it.isNotEmpty() }
                .toSet()

        private fun normalizarParaFrase(texto: String): String =
            SinonimosYberia.canonico(texto)
                .replace(UNIDAD_PEGADA_YBERIA, "$1 $2")
                .replace(NO_PALABRA_YBERIA, " ")
                .trim()

        fun prioridad(m: MedicamentoYberia, terminos: Set<String>): Int {
            val nombre = SinonimosYberia.canonico(m.nombre)
            val principio = SinonimosYberia.canonico(m.principioActivo)
            return when {
                terminos.any { nombre == it } -> 0
                terminos.any { nombre.startsWith(it) } -> 1
                terminos.any { principio == it } -> 2
                else -> 3
            }
        }

        private fun buscarEn(catalogo: List<MedicamentoYberia>, consulta: String): MedicamentoYberia? {
            if (consulta.isEmpty()) return null
            val resultado = catalogo.firstOrNull { SinonimosYberia.canonico(it.nombre) == consulta }
                ?: catalogo.firstOrNull { SinonimosYberia.canonico(it.principioActivo) == consulta }
                ?: catalogo.firstOrNull { SinonimosYberia.canonico(it.nombre).startsWith(consulta) }
            if (resultado != null || consulta.length < 4) return resultado
            return catalogo.firstOrNull {
                SinonimosYberia.canonico(it.nombre).contains(consulta) ||
                    SinonimosYberia.canonico(it.principioActivo).contains(consulta)
            }
        }
    }
}
