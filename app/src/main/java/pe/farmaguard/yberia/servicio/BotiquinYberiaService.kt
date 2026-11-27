package pe.farmaguard.yberia.servicio

import pe.farmaguard.yberia.datos.RepositorioYberia
import pe.farmaguard.yberia.modelo.MedicamentoYberia
import java.util.concurrent.CopyOnWriteArrayList

class BotiquinYberiaService(
    private val repositorioYberia: RepositorioYberia,
    private val medicamentoYberiaService: MedicamentoYberiaService
) {

    private val oyentesYberia = CopyOnWriteArrayList<() -> Unit>()

    fun listar(): List<MedicamentoYberia> =
        repositorioYberia.botiquin().mapNotNull { medicamentoYberiaService.porId(it) }

    fun contiene(m: MedicamentoYberia): Boolean = m.id in repositorioYberia.botiquin()

    fun agregar(m: MedicamentoYberia) {
        repositorioYberia.agregarAlBotiquin(m.id)
        oyentesYberia.forEach { it() }
    }

    fun quitar(m: MedicamentoYberia) {
        repositorioYberia.quitarDelBotiquin(m.id)
        oyentesYberia.forEach { it() }
    }

    fun alCambiar(oyente: () -> Unit) {
        oyentesYberia += oyente
    }

    fun quitarOyente(oyente: () -> Unit) {
        oyentesYberia -= oyente
    }
}
