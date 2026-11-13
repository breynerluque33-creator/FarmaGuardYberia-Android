package pe.farmaguard.yberia.servicio

import pe.farmaguard.yberia.datos.RepositorioYberia
import pe.farmaguard.yberia.modelo.InteraccionYberia
import pe.farmaguard.yberia.modelo.MedicamentoYberia
import pe.farmaguard.yberia.modelo.NivelRiesgoYberia
import pe.farmaguard.yberia.util.TextoYberia

class CompatibilidadYberiaService(private val repositorioYberia: RepositorioYberia) {

    private val reglasYberia: List<InteraccionYberia> by lazy { repositorioYberia.interacciones() }

    fun analizar(items: List<ItemCompraYberia>, noReconocidos: List<String>): ResultadoAnalisisYberia {
        val alertas = mutableListOf<AlertaYberia>()
        for (i in items.indices) {
            for (j in i + 1 until items.size) {
                alertas += compararPar(items[i].medicamento, items[j].medicamento, reglasYberia)
            }
        }
        items.forEach { alertas += revisarProducto(it.medicamento) }
        alertas += revisarDosisDiaria(items)

        if (noReconocidos.isNotEmpty()) {
            alertas += AlertaYberia(
                NivelRiesgoYberia.PRECAUCION, "Productos no reconocidos",
                "No encontramos en el catálogo: " + noReconocidos.joinToString(", ") +
                    ". FarmaGuard no puede evaluarlos: verifica el nombre o consulta al químico farmacéutico."
            )
        }

        val ordenadas = alertas.sortedByDescending { it.nivel }
        val general = ordenadas.maxOfOrNull { it.nivel } ?: NivelRiesgoYberia.SEGURO
        return ResultadoAnalisisYberia(items.toList(), ordenadas, general)
    }

    fun interaccionesConocidas(medicamentoYberia: MedicamentoYberia): List<InteraccionConocidaYberia> {
        val conocidas = mutableListOf<InteraccionConocidaYberia>()
        for (reglaYberia in reglasYberia) {
            val ladoA = aplicaA(reglaYberia.principioA, medicamentoYberia)
            val ladoB = aplicaA(reglaYberia.principioB, medicamentoYberia)
            if (!ladoA && !ladoB) continue
            val otro = if (ladoA) reglaYberia.principioB else reglaYberia.principioA
            val con = if (esGrupo(otro)) {
                "Con otro medicamento del grupo " + grupo(otro).lowercase()
            } else {
                "Con " + otro.lowercase()
            }
            conocidas += InteraccionConocidaYberia(con, reglaYberia.nivelRiesgo, reglaYberia.explicacion)
        }
        return conocidas.sortedByDescending { it.nivel }
    }

    private fun compararPar(
        a: MedicamentoYberia,
        b: MedicamentoYberia,
        reglas: List<InteraccionYberia>
    ): List<AlertaYberia> {
        val alertas = mutableListOf<AlertaYberia>()
        val par = a.nombre + " + " + b.nombre

        val compartidos = a.principios.filter { pa -> b.principios.any { pb -> TextoYberia.iguales(pa, pb) } }
        if (compartidos.isNotEmpty()) {
            alertas += AlertaYberia(
                NivelRiesgoYberia.PELIGRO, "Duplicidad: $par",
                "Ambos contienen " + compartidos.joinToString(", ").lowercase() +
                    ". Es el mismo componente con otro nombre o presentación: tomarlos juntos duplica la dosis. " +
                    "Es una venta redundante, basta con uno de los dos."
            )
        }

        alertas += aplicarReglas(a, b, reglas.filter { !esReglaDeGrupo(it) })
        if (alertas.isEmpty()) {
            alertas += aplicarReglas(a, b, reglas.filter { esReglaDeGrupo(it) })
        }

        if (alertas.isEmpty() && TextoYberia.iguales(a.categoria, b.categoria) &&
            TextoYberia.normalizar(a.categoria) !in CATEGORIAS_COMBINABLES
        ) {
            alertas += AlertaYberia(
                NivelRiesgoYberia.PRECAUCION, "Posible venta redundante: $par",
                "Ambos son del grupo \"" + a.categoria + "\" y sirven para lo mismo. Normalmente basta con uno. " +
                    "Pregunta por qué te ofrecen los dos antes de comprarlos."
            )
        }
        return alertas
    }

    private fun aplicarReglas(
        a: MedicamentoYberia,
        b: MedicamentoYberia,
        reglas: List<InteraccionYberia>
    ): List<AlertaYberia> {
        val compuesto = a.principios.size > 1 || b.principios.size > 1
        val alertas = mutableListOf<AlertaYberia>()
        for (reglaYberia in reglas) {
            val componentes = componentesAfectados(reglaYberia, a, b) ?: continue
            val prefijo = if (compuesto) "(" + componentes.first + " con " + componentes.second + ") " else ""
            alertas += AlertaYberia(
                reglaYberia.nivelRiesgo, "Interacción: " + a.nombre + " + " + b.nombre,
                prefijo + reglaYberia.explicacion
            )
        }
        return alertas
    }

    private fun componentesAfectados(
        reglaYberia: InteraccionYberia,
        a: MedicamentoYberia,
        b: MedicamentoYberia
    ): Pair<String, String>? {
        for (pa in a.principios) {
            for (pb in b.principios) {
                if (TextoYberia.iguales(pa, pb)) continue
                val directo = coincide(reglaYberia.principioA, a, pa) && coincide(reglaYberia.principioB, b, pb)
                val inverso = coincide(reglaYberia.principioA, b, pb) && coincide(reglaYberia.principioB, a, pa)
                if (directo || inverso) return pa to pb
            }
        }
        return null
    }

    private fun coincide(termino: String, medicamentoYberia: MedicamentoYberia, principio: String): Boolean =
        if (esGrupo(termino)) {
            TextoYberia.iguales(grupo(termino), medicamentoYberia.categoria)
        } else {
            TextoYberia.iguales(termino, principio)
        }

    private fun aplicaA(termino: String, medicamentoYberia: MedicamentoYberia): Boolean =
        medicamentoYberia.principios.any { coincide(termino, medicamentoYberia, it) }

    private fun esReglaDeGrupo(reglaYberia: InteraccionYberia): Boolean =
        esGrupo(reglaYberia.principioA) || esGrupo(reglaYberia.principioB)

    private fun esGrupo(termino: String): Boolean = TextoYberia.normalizar(termino).startsWith(PREFIJO_GRUPO)

    private fun grupo(termino: String): String = termino.substring(termino.indexOf(':') + 1).trim()

    private fun revisarProducto(m: MedicamentoYberia): List<AlertaYberia> {
        val alertas = mutableListOf<AlertaYberia>()

        if (m.requiereReceta) {
            if (TextoYberia.iguales(m.categoria, ANTIBIOTICO)) {
                alertas += AlertaYberia(
                    NivelRiesgoYberia.PRECAUCION, "Antibiótico: " + m.nombre,
                    "En Perú los antibióticos se venden solo con receta médica. Tomarlos sin necesidad " +
                        "(por ejemplo, para una gripe, que es causada por virus) no ayuda y genera bacterias resistentes. " +
                        "Si te lo ofrecieron sin receta, consulta primero a un médico."
                )
            } else {
                alertas += AlertaYberia(
                    NivelRiesgoYberia.PRECAUCION, "Requiere receta médica: " + m.nombre,
                    m.nombre + " es de venta con receta. Si nadie te lo recetó y te lo ofrecen en la botica, " +
                        "pide una explicación o consulta a un médico antes de comprarlo."
                )
            }
        }

        val dosis = m.dosisMg
        val maximo = m.dosisMaxUnidadMg
        if (dosis != null && maximo != null && dosis > maximo) {
            alertas += AlertaYberia(
                NivelRiesgoYberia.PRECAUCION, "Concentración alta: " + m.nombre,
                "Cada unidad tiene " + mg(dosis) + " de " + m.principioPrincipal.lowercase() +
                    ", más que la dosis habitual sin receta (" + mg(maximo) + "). " +
                    "Para una molestia común suele bastar una presentación menor. Pregunta si realmente la necesitas."
            )
        }

        if (TextoYberia.iguales(m.categoria, SUPLEMENTO)) {
            alertas += AlertaYberia(
                NivelRiesgoYberia.PRECAUCION, "Posible venta innecesaria: " + m.nombre,
                "Los suplementos suelen ofrecerse como venta adicional. Solo hacen falta si tienes una deficiencia " +
                    "comprobada o te los indicó un médico. Una alimentación variada normalmente es suficiente."
            )
        }
        return alertas
    }

    private fun revisarDosisDiaria(items: List<ItemCompraYberia>): List<AlertaYberia> {
        val porPrincipio = LinkedHashMap<String, MutableList<ItemCompraYberia>>()
        for (item in items) {
            if (item.medicamento.dosisMg != null) {
                porPrincipio.getOrPut(TextoYberia.normalizar(item.medicamento.principioPrincipal)) { mutableListOf() }
                    .add(item)
            }
        }

        val alertas = mutableListOf<AlertaYberia>()
        for (grupoYberia in porPrincipio.values) {
            val limite = grupoYberia.mapNotNull { it.medicamento.dosisMaxDiariaMg }.maxOrNull() ?: continue
            val total = grupoYberia.sumOf { (it.medicamento.dosisMg ?: 0.0) * it.unidadesDia }
            if (total > limite) {
                val principio = grupoYberia[0].medicamento.principioPrincipal
                val desglose = grupoYberia.joinToString(", ") {
                    it.medicamento.nombre + ": " + it.unidadesDia + " × " + mg(it.medicamento.dosisMg ?: 0.0)
                }
                alertas += AlertaYberia(
                    NivelRiesgoYberia.PELIGRO, "Dosis diaria excesiva de " + principio.lowercase(),
                    "Con lo que planeas tomar (" + desglose + ") sumas " + mg(total) + " de " + principio.lowercase() +
                        " al día. El máximo recomendado para un adulto es " + mg(limite) +
                        ". Reduce las unidades o elimina los productos repetidos."
                )
            }
        }
        return alertas
    }

    companion object {
        private const val ANTIBIOTICO = "Antibiótico"
        private const val SUPLEMENTO = "Suplemento vitamínico"
        private const val PREFIJO_GRUPO = "grupo:"

        private val CATEGORIAS_COMBINABLES = setOf(
            "antihipertensivo", "diuretico", "antidiabetico", "hipolipemiante (colesterol)",
            "anticonvulsivante", "antianemico y prenatal", "prostata"
        )

        private fun mg(valor: Double): String =
            if (valor == Math.rint(valor)) String.format("%.0f mg", valor) else String.format("%.1f mg", valor)
    }
}
