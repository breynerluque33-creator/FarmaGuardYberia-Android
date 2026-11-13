package pe.farmaguard.yberia.servicio

import pe.farmaguard.yberia.datos.RepositorioYberia
import pe.farmaguard.yberia.modelo.MedicamentoYberia
import pe.farmaguard.yberia.util.TextoYberia
import java.util.TreeMap

class MedicamentoYberiaService(private val repositorioYberia: RepositorioYberia) {

    private val catalogoPorNombreYberia: List<MedicamentoYberia> by lazy { repositorioYberia.medicamentosPorNombre() }
    private val catalogoPorIdYberia: List<MedicamentoYberia> by lazy { repositorioYberia.medicamentosPorId() }

    fun listarTodos(): List<MedicamentoYberia> = catalogoPorNombreYberia

    fun buscar(texto: String): MedicamentoYberia? {
        val consulta = TextoYberia.normalizar(texto)
        return buscarEn(catalogoPorIdYberia, consulta)
            ?: buscarEn(catalogoPorIdYberia, consulta.replace(CONCENTRACION, "").trim())
    }

    fun interpretarLista(texto: String): InterpretacionListaYberia {
        val encontrados = mutableListOf<MedicamentoYberia>()
        val noReconocidos = mutableListOf<String>()
        for (linea in texto.split(SEPARADORES)) {
            val nombre = CANTIDAD_FINAL.replaceFirst(VINETA_INICIAL.replaceFirst(linea, ""), "").trim()
            if (nombre.isEmpty()) continue
            val medicamentoYberia = buscar(nombre)
            if (medicamentoYberia == null) {
                noReconocidos += nombre
            } else if (medicamentoYberia !in encontrados) {
                encontrados += medicamentoYberia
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

    companion object {
        private val SEPARADORES = Regex("[,;\\n\\r+]+")
        private val CONCENTRACION = Regex("\\d+([.,]\\d+)?\\s*(mg|g|ml|mcg)?\\b")
        private val VINETA_INICIAL = Regex("^[\\s\\-*•\\d.)]+")
        private val CANTIDAD_FINAL = Regex("(?i)\\s+x\\s*\\d+$")
        private val UNIDAD_PEGADA = Regex("(\\d)\\s*(mg|g|ml|mcg)\\b")
        private val NO_PALABRA = Regex("[^\\p{L}\\d.]+")

        private fun normalizarParaFrase(texto: String): String =
            TextoYberia.normalizar(texto)
                .replace(UNIDAD_PEGADA, "$1 $2")
                .replace(NO_PALABRA, " ")
                .trim()

        private fun buscarEn(catalogo: List<MedicamentoYberia>, consulta: String): MedicamentoYberia? {
            if (consulta.isEmpty()) return null
            val resultado = catalogo.firstOrNull { it.nombreNormalizado == consulta }
                ?: catalogo.firstOrNull { it.principioNormalizado == consulta }
                ?: catalogo.firstOrNull { it.nombreNormalizado.startsWith(consulta) }
            if (resultado != null || consulta.length < 4) return resultado
            return catalogo.firstOrNull {
                it.nombreNormalizado.contains(consulta) ||
                    it.principioNormalizado.contains(consulta)
            }
        }
    }
}
