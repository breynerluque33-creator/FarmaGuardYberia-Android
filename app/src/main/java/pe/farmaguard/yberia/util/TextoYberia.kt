package pe.farmaguard.yberia.util

import java.text.Normalizer
import java.util.Locale

object TextoYberia {

    private val marcasYberia = Regex("\\p{M}")
    private val espaciosYberia = Regex("\\s+")

    fun normalizar(texto: String?): String {
        if (texto == null) return ""
        val sinTildes = Normalizer.normalize(texto, Normalizer.Form.NFD).replace(marcasYberia, "")
        return sinTildes.lowercase(Locale.ROOT).trim().replace(espaciosYberia, " ")
    }

    fun iguales(a: String?, b: String?): Boolean = SinonimosYberia.canonico(a) == SinonimosYberia.canonico(b)
}
