package pe.farmaguard.yberia.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import pe.farmaguard.yberia.modelo.MedicamentoYberia
import pe.farmaguard.yberia.servicio.BotiquinYberiaService
import pe.farmaguard.yberia.servicio.CompatibilidadYberiaService
import pe.farmaguard.yberia.servicio.MedicamentoYberiaService
import pe.farmaguard.yberia.util.TextoYberia

@Composable
fun CatalogoPantallaYberia(
    medicamentoYberiaService: MedicamentoYberiaService,
    compatibilidadYberiaService: CompatibilidadYberiaService,
    botiquinYberiaService: BotiquinYberiaService,
    amplio: Boolean
) {
    val catalogo = remember { medicamentoYberiaService.listarTodos() }
    var filtro by rememberSaveable { mutableStateOf("") }
    var seleccionadoId by rememberSaveable { mutableStateOf<Long?>(if (amplio) catalogo.firstOrNull()?.id else null) }
    val consulta = TextoYberia.normalizar(filtro)
    val filtrados = remember(consulta) { medicamentoYberiaService.filtrar(consulta, incluirCategoria = true) }
    val seleccionado = catalogo.firstOrNull { it.id == seleccionadoId }

    val lista: @Composable (Modifier) -> Unit = { modificador ->
        TarjetaYberia(modificador) {
            TextoYberia("Catálogo", EstilosYberia.h3)
            Spacer(Modifier.height(2.dp))
            TextoYberia(
                catalogo.size.toString() + " medicamentos comunes en boticas del Perú",
                EstilosYberia.pequeno,
                LocalPaletaYberia.current.textoSecundario
            )
            Spacer(Modifier.height(12.dp))
            CampoTextoYberia(
                valor = filtro,
                alCambiar = { filtro = it },
                ayuda = "Filtrar por nombre, componente o grupo",
                modifier = Modifier.fillMaxWidth(),
                accionTeclado = ImeAction.Search,
                iconoInicial = { IconosYberia.Buscar(18.dp) },
                conBorrar = true
            )
            Spacer(Modifier.height(12.dp))
            LazyColumn(Modifier.fillMaxWidth().weight(1f)) {
                items(filtrados, key = { it.id }) { m ->
                    FilaMedicamentoYberia(m, seleccionado = amplio && m.id == seleccionadoId) { seleccionadoId = m.id }
                }
            }
        }
    }

    if (amplio) {
        Row(Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            lista(Modifier.widthIn(max = 360.dp).fillMaxHeight())
            Column(Modifier.weight(1f).fillMaxHeight()) {
                seleccionado?.let { DetalleCatalogoYberia(it, compatibilidadYberiaService, botiquinYberiaService, PaddingValues(0.dp)) }
            }
        }
    } else if (seleccionado == null) {
        lista(Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 6.dp))
    } else {
        BackHandler { seleccionadoId = null }
        Column(Modifier.fillMaxSize()) {
            Row(Modifier.padding(horizontal = 10.dp)) {
                BotonEnlaceYberia("Volver al catálogo", { seleccionadoId = null }, icono = { IconosYberia.Atras(18.dp) })
            }
            DetalleCatalogoYberia(seleccionado, compatibilidadYberiaService, botiquinYberiaService, PaddingValues(horizontal = 14.dp))
        }
    }
}

@Composable
private fun DetalleCatalogoYberia(
    m: MedicamentoYberia,
    compatibilidadYberiaService: CompatibilidadYberiaService,
    botiquinYberiaService: BotiquinYberiaService,
    relleno: PaddingValues
) {
    val desplazamiento = rememberScrollState()
    LaunchedEffect(m.id) { desplazamiento.scrollTo(0) }
    val interacciones = remember(m.id) { compatibilidadYberiaService.interaccionesConocidas(m) }
    var enBotiquin by remember(m.id) { mutableStateOf(botiquinYberiaService.contiene(m)) }
    Column(Modifier.fillMaxSize().verticalScroll(desplazamiento).padding(relleno)) {
        FichaMedicamentoYberia(m, grande = true) {
            if (enBotiquin) {
                BotonSecundarioYberia("Quitar de mi botiquín", {
                    botiquinYberiaService.quitar(m)
                    enBotiquin = false
                }, Modifier.fillMaxWidth())
            } else {
                BotonPrimarioYberia("Lo tomo: agregar a mi botiquín", {
                    botiquinYberiaService.agregar(m)
                    enBotiquin = true
                }, Modifier.fillMaxWidth(), conMas = true)
            }
        }
        if (interacciones.isNotEmpty()) {
            SeccionYberia("Precauciones al combinarlo")
            interacciones.forEach {
                TarjetaAlertaYberia(it.nivel, it.con, it.explicacion, grande = false)
                Spacer(Modifier.height(8.dp))
            }
        }
        Spacer(Modifier.height(10.dp))
        TextoYberia(
            EstilosYberia.AVISO_LEGAL,
            EstilosYberia.pequeno,
            LocalPaletaYberia.current.textoSecundario,
            Modifier.padding(horizontal = 8.dp)
        )
        Spacer(Modifier.height(16.dp))
    }
}
