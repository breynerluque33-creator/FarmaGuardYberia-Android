package pe.farmaguard.yberia.servicio

import pe.farmaguard.yberia.datos.RepositorioYberia
import pe.farmaguard.yberia.modelo.InteraccionYberia
import pe.farmaguard.yberia.modelo.MedicamentoYberia
import pe.farmaguard.yberia.modelo.NivelRiesgoYberia
import pe.farmaguard.yberia.util.SinonimosYberia
import pe.farmaguard.yberia.util.TextoYberia

class CompatibilidadYberiaService(private val repositorioYberia: RepositorioYberia) {

    private val reglasYberia: List<InteraccionYberia> by lazy { repositorioYberia.interacciones() }

    fun analizar(
        items: List<ItemCompraYberia>,
        noReconocidos: List<String>,
        yaTomados: List<MedicamentoYberia> = emptyList()
    ): ResultadoAnalisisYberia {
        val alertas = mutableListOf<AlertaYberia>()
        val comprados = items.map { it.medicamento }.distinct()
        val adicionales = yaTomados.filter { it !in comprados }
        val medicamentos = comprados + adicionales

        alertas += revisarDuplicidades(medicamentos)

        val redundantesPorCategoria = LinkedHashMap<String, LinkedHashSet<MedicamentoYberia>>()
        for (i in medicamentos.indices) {
            for (j in i + 1 until medicamentos.size) {
                val a = medicamentos[i]
                val b = medicamentos[j]
                val delPar = compararPar(a, b)
                alertas += delPar
                if (delPar.isEmpty() && !compartenPrincipio(a, b) && TextoYberia.iguales(a.categoria, b.categoria) &&
                    TextoYberia.normalizar(a.categoria) !in CATEGORIAS_COMBINABLES_YBERIA
                ) {
                    redundantesPorCategoria.getOrPut(a.categoria) { LinkedHashSet() }.apply {
                        add(a)
                        add(b)
                    }
                }
            }
        }
        redundantesPorCategoria.forEach { (categoria, grupoYberia) ->
            val dos = grupoYberia.size == 2
            alertas += AlertaYberia(
                NivelRiesgoYberia.PRECAUCION, "Posible venta redundante: " + nombres(grupoYberia),
                (if (dos) "Ambos son" else "Todos son") + " del grupo \"" + categoria +
                    "\" y suelen usarse para lo mismo. Normalmente basta con uno. Pregunta por qué te ofrecen " +
                    (if (dos) "los dos" else "todos") + " antes de comprarlos."
            )
        }

        comprados.forEach { alertas += revisarProducto(it) }
        alertas += revisarDosisDiaria(items + adicionales.map { ItemCompraYberia.conDosisHabitual(it) })

        if (noReconocidos.isNotEmpty()) {
            alertas += AlertaYberia(
                NivelRiesgoYberia.PRECAUCION, "Productos no reconocidos",
                "No encontramos en el catálogo: " + noReconocidos.joinToString(", ") +
                    ". FarmaGuard no puede evaluarlos: verifica el nombre o consulta al químico farmacéutico."
            )
        }

        val ordenadas = alertas.distinct().sortedByDescending { it.nivel }
        val general = ordenadas.maxOfOrNull { it.nivel } ?: NivelRiesgoYberia.SEGURO
        return ResultadoAnalisisYberia(items + adicionales.map { ItemCompraYberia.conDosisHabitual(it) }, ordenadas, general)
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

    private fun revisarDuplicidades(medicamentos: List<MedicamentoYberia>): List<AlertaYberia> {
        val nombrePrincipio = LinkedHashMap<String, String>()
        val porPrincipio = LinkedHashMap<String, LinkedHashSet<MedicamentoYberia>>()
        for (m in medicamentos) {
            for (principio in m.principios) {
                val clave = SinonimosYberia.canonico(principio)
                nombrePrincipio.putIfAbsent(clave, principio)
                porPrincipio.getOrPut(clave) { LinkedHashSet() } += m
            }
        }
        val principiosPorGrupo = LinkedHashMap<Set<MedicamentoYberia>, MutableList<String>>()
        porPrincipio.forEach { (clave, productos) ->
            if (productos.size > 1) principiosPorGrupo.getOrPut(productos) { mutableListOf() } += nombrePrincipio.getValue(clave)
        }
        return principiosPorGrupo.map { (productos, principios) ->
            val dos = productos.size == 2
            val bajoRiesgo = productos.all { TextoYberia.normalizar(it.categoria) in CATEGORIAS_BAJO_RIESGO_YBERIA }
            AlertaYberia(
                if (bajoRiesgo) NivelRiesgoYberia.PRECAUCION else NivelRiesgoYberia.PELIGRO,
                "Duplicidad: " + nombres(productos),
                (if (dos) "Ambos contienen " else "Todos contienen ") + principios.joinToString(", ").lowercase() +
                    ". Es el mismo componente con otro nombre o presentación: tomarlos juntos " +
                    (if (bajoRiesgo) "no suma beneficio" else "duplica la dosis") +
                    ". Es una venta redundante, basta con uno."
            )
        }
    }

    private fun compararPar(a: MedicamentoYberia, b: MedicamentoYberia): List<AlertaYberia> {
        val alertas = aplicarReglas(a, b, reglasYberia.filter { !esReglaDeGrupo(it) }).toMutableList()
        if (alertas.isEmpty() && !compartenPrincipio(a, b)) {
            alertas += aplicarReglas(a, b, reglasYberia.filter { esReglaDeGrupo(it) })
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
            TextoYberia.iguales(grupo(termino), medicamentoYberia.categoria) &&
                TextoYberia.iguales(principio, medicamentoYberia.principioPrincipal)
        } else {
            TextoYberia.iguales(termino, principio)
        }

    private fun aplicaA(termino: String, medicamentoYberia: MedicamentoYberia): Boolean =
        medicamentoYberia.principios.any { coincide(termino, medicamentoYberia, it) }

    private fun esReglaDeGrupo(reglaYberia: InteraccionYberia): Boolean =
        esGrupo(reglaYberia.principioA) || esGrupo(reglaYberia.principioB)

    private fun esGrupo(termino: String): Boolean = TextoYberia.normalizar(termino).startsWith(PREFIJO_GRUPO_YBERIA)

    private fun grupo(termino: String): String = termino.substring(termino.indexOf(':') + 1).trim()

    private fun revisarProducto(m: MedicamentoYberia): List<AlertaYberia> {
        val alertas = mutableListOf<AlertaYberia>()

        if (m.requiereReceta) {
            if (TextoYberia.iguales(m.categoria, ANTIBIOTICO_YBERIA)) {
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

        if (TextoYberia.iguales(m.categoria, SUPLEMENTO_YBERIA)) {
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
                porPrincipio.getOrPut(SinonimosYberia.canonico(item.medicamento.principioPrincipal)) { mutableListOf() }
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
        private const val ANTIBIOTICO_YBERIA = "Antibiótico"
        private const val SUPLEMENTO_YBERIA = "Suplemento vitamínico"
        private const val PREFIJO_GRUPO_YBERIA = "grupo:"

        private val CATEGORIAS_COMBINABLES_YBERIA = setOf(
            "antihipertensivo", "diuretico", "antidiabetico", "hipolipemiante (colesterol)",
            "anticonvulsivante", "antianemico y prenatal", "prostata", "suplemento vitaminico",
            "antiparasitario", "malestar estomacal", "probiotico", "rehidratacion oral",
            "antianginoso", "antiarritmico", "inmunosupresor"
        )

        private val CATEGORIAS_BAJO_RIESGO_YBERIA = setOf(
            "suplemento vitaminico", "antianemico y prenatal", "probiotico", "rehidratacion oral", "malestar estomacal"
        )

        private fun compartenPrincipio(a: MedicamentoYberia, b: MedicamentoYberia): Boolean =
            a.principios.any { pa -> b.principios.any { pb -> TextoYberia.iguales(pa, pb) } }

        private fun nombres(productos: Collection<MedicamentoYberia>): String =
            productos.joinToString(" + ") { it.nombre }

        private fun mg(valor: Double): String =
            if (valor == Math.rint(valor)) String.format("%.0f mg", valor) else String.format("%.1f mg", valor)
    }
}
