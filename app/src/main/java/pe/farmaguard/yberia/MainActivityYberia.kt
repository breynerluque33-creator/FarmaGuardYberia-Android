package pe.farmaguard.yberia

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import kotlinx.coroutines.launch
import pe.farmaguard.yberia.alarmas.AlarmasYberia
import pe.farmaguard.yberia.ui.AnalisisPantallaYberia
import pe.farmaguard.yberia.ui.BarrasDialogoYberia
import pe.farmaguard.yberia.ui.BotonIconoYberia
import pe.farmaguard.yberia.ui.CatalogoPantallaYberia
import pe.farmaguard.yberia.ui.ConfirmarEmergenciaYberia
import pe.farmaguard.yberia.ui.EstadoAnalisisYberia
import pe.farmaguard.yberia.ui.EstilosYberia
import pe.farmaguard.yberia.ui.GuiaYberia
import pe.farmaguard.yberia.ui.IconosYberia
import pe.farmaguard.yberia.ui.InformacionYberia
import pe.farmaguard.yberia.ui.LocalPaletaYberia
import pe.farmaguard.yberia.ui.PermisosYberia
import pe.farmaguard.yberia.ui.PreferenciasYberia
import pe.farmaguard.yberia.ui.RecordatoriosPantallaYberia
import pe.farmaguard.yberia.ui.TemaYberia
import pe.farmaguard.yberia.ui.TerminosPantallaYberia
import pe.farmaguard.yberia.ui.TextoYberia
import kotlin.math.abs
import kotlin.math.roundToInt

class MainActivityYberia : ComponentActivity() {

    private var paginaPedidaYberia by mutableIntStateOf(-1)
    private var pedirAlarmasYberia by mutableStateOf(false)

    private val permisoNotificacionesYberia =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { revisarAlarmasExactas() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val aplicacionYberia = AplicacionYberia.de(this)
        leerIntencion(intent)

        setContent {
            val sistemaOscuro = isSystemInDarkTheme()
            var oscuro by rememberSaveable {
                mutableStateOf(EstilosYberia.temaGuardado(this@MainActivityYberia) ?: sistemaOscuro)
            }
            var accesible by rememberSaveable { mutableStateOf(PreferenciasYberia.accesible(this@MainActivityYberia)) }
            var terminosAceptados by remember { mutableStateOf(PreferenciasYberia.terminosAceptados(this@MainActivityYberia)) }
            var mostrarGuia by remember { mutableStateOf(!PreferenciasYberia.guiaVista(this@MainActivityYberia)) }
            val paleta = EstilosYberia.paleta(oscuro, accesible)
            SideEffect {
                val barras = if (oscuro) SystemBarStyle.dark(paleta.fondo.toArgb())
                else SystemBarStyle.light(paleta.fondo.toArgb(), paleta.textoPrincipal.toArgb())
                enableEdgeToEdge(statusBarStyle = barras, navigationBarStyle = barras)
                WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = !oscuro
                    isAppearanceLightNavigationBars = !oscuro
                }
            }
            LaunchedEffect(terminosAceptados, mostrarGuia) {
                if (terminosAceptados && !mostrarGuia) pedirPermisos()
            }
            TemaYberia(oscuro, accesible) {
                if (!terminosAceptados) {
                    TerminosPantallaYberia(soloLectura = false, alAceptar = {
                        PreferenciasYberia.aceptarTerminos(this@MainActivityYberia)
                        terminosAceptados = true
                    })
                } else {
                    AppYberia(
                        aplicacionYberia,
                        oscuro,
                        accesible,
                        paginaPedidaYberia,
                        alAtenderPagina = { paginaPedidaYberia = -1 },
                        alternarTema = {
                            oscuro = !oscuro
                            EstilosYberia.guardarTema(this@MainActivityYberia, oscuro)
                        },
                        alCambiarAccesible = {
                            accesible = it
                            PreferenciasYberia.guardarAccesible(this@MainActivityYberia, it)
                        },
                        alVerGuia = { mostrarGuia = true },
                        alBorrarDatos = {
                            aplicacionYberia.recordatorioYberiaService.borrarTodo()
                            PreferenciasYberia.borrarTodo(this@MainActivityYberia)
                            AlarmasYberia.programar(this@MainActivityYberia)
                            recreate()
                        }
                    )
                    if (mostrarGuia) {
                        GuiaYberia {
                            PreferenciasYberia.marcarGuiaVista(this@MainActivityYberia)
                            mostrarGuia = false
                        }
                    }
                    if (pedirAlarmasYberia) {
                        AlertDialog(
                            onDismissRequest = { pedirAlarmasYberia = false },
                            title = { Text("Avisos a la hora exacta") },
                            text = {
                                Text(
                                    "Para que el recordatorio suene a la hora justa, permite a FarmaGuard usar " +
                                        "«Alarmas y recordatorios» en la siguiente pantalla."
                                )
                            },
                            confirmButton = {
                                TextButton(onClick = {
                                    pedirAlarmasYberia = false
                                    PermisosYberia.abrirAjustesAlarmasExactas(this@MainActivityYberia)
                                }) { Text("Permitir") }
                            },
                            dismissButton = { TextButton(onClick = { pedirAlarmasYberia = false }) { Text("Ahora no") } }
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        leerIntencion(intent)
    }

    override fun onResume() {
        super.onResume()
        AlarmasYberia.programar(this)
    }

    private fun leerIntencion(intencion: Intent?) {
        if (intencion?.getBooleanExtra(AlarmasYberia.EXTRA_ABRIR_RECORDATORIOS_YBERIA, false) == true) {
            paginaPedidaYberia = PaginaYberia.RECORDATORIOS.ordinal
        }
    }

    private fun pedirPermisos() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            permisoNotificacionesYberia.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            revisarAlarmasExactas()
        }
    }

    private fun revisarAlarmasExactas() {
        if (!PermisosYberia.alarmasExactasPermitidas(this)) pedirAlarmasYberia = true
    }
}

private enum class PaginaYberia(val tituloYberia: String) {
    ANALISIS("Analizar"),
    CATALOGO("Medicamentos"),
    RECORDATORIOS("Recordatorios")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AppYberia(
    aplicacionYberia: AplicacionYberia,
    oscuro: Boolean,
    accesible: Boolean,
    paginaPedida: Int,
    alAtenderPagina: () -> Unit,
    alternarTema: () -> Unit,
    alCambiarAccesible: (Boolean) -> Unit,
    alVerGuia: () -> Unit,
    alBorrarDatos: () -> Unit
) {
    val paleta = LocalPaletaYberia.current
    val estadoPaginas = rememberPagerState { PaginaYberia.entries.size }
    val alcance = rememberCoroutineScope()
    val estadoAnalisis = remember { EstadoAnalisisYberia() }
    var mostrarInformacion by remember { mutableStateOf(false) }
    var mostrarTerminos by remember { mutableStateOf(false) }
    var confirmarEmergencia by remember { mutableStateOf(false) }

    val foco = LocalFocusManager.current
    val tecladoVisible = WindowInsets.isImeVisible
    LaunchedEffect(estadoPaginas.currentPage) { foco.clearFocus() }
    LaunchedEffect(paginaPedida) {
        if (paginaPedida >= 0) {
            estadoPaginas.scrollToPage(paginaPedida)
            alAtenderPagina()
        }
    }

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(paleta.fondo)
            .safeDrawingPadding()
    ) {
        val amplio = maxWidth >= 840.dp
        Column(Modifier.fillMaxSize().imePadding()) {
            Row(
                Modifier.fillMaxWidth().padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MarcaYberia(Modifier.weight(1f), amplio)
                Box(
                    Modifier
                        .size(40.dp)
                        .background(paleta.emergencia, CircleShape)
                        .clickable(role = Role.Button, onClickLabel = "Emergencia: llamar al 106") { confirmarEmergencia = true },
                    contentAlignment = Alignment.Center
                ) {
                    IconosYberia.Telefono(20.dp, Color.White)
                }
                Spacer(Modifier.size(4.dp))
                BotonIconoYberia(alVerGuia, "Guía de uso") { IconosYberia.Ayuda(23.dp) }
                BotonIconoYberia(alternarTema, "Cambiar entre tema claro y oscuro") { IconosYberia.Tema(22.dp, oscuro) }
                BotonIconoYberia({ mostrarInformacion = true }, "Aviso importante y ajustes") { IconosYberia.Info(23.dp) }
            }

            HorizontalPager(
                estadoPaginas,
                Modifier.weight(1f).fillMaxWidth(),
                beyondViewportPageCount = 1,
                key = { it }
            ) { indice ->
                Column(Modifier.fillMaxSize()) {
                    when (PaginaYberia.entries[indice]) {
                        PaginaYberia.ANALISIS -> AnalisisPantallaYberia(
                            estadoAnalisis,
                            aplicacionYberia.medicamentoYberiaService,
                            aplicacionYberia.compatibilidadYberiaService,
                            aplicacionYberia.recordatorioYberiaService,
                            aplicacionYberia.botiquinYberiaService,
                            amplio
                        ) { alcance.launch { estadoPaginas.animateScrollToPage(PaginaYberia.RECORDATORIOS.ordinal) } }
                        PaginaYberia.CATALOGO -> CatalogoPantallaYberia(
                            aplicacionYberia.medicamentoYberiaService,
                            aplicacionYberia.compatibilidadYberiaService,
                            aplicacionYberia.botiquinYberiaService,
                            amplio
                        )
                        PaginaYberia.RECORDATORIOS -> RecordatoriosPantallaYberia(
                            aplicacionYberia.recordatorioYberiaService,
                            aplicacionYberia.medicamentoYberiaService,
                            amplio
                        )
                    }
                }
            }

            if (!tecladoVisible) {
                BarraNavegacionYberia(estadoPaginas) { alcance.launch { estadoPaginas.animateScrollToPage(it) } }
            }
        }
    }

    if (mostrarInformacion) {
        InformacionYberia(
            accesible = accesible,
            alCambiarAccesible = alCambiarAccesible,
            alVerTerminos = {
                mostrarInformacion = false
                mostrarTerminos = true
            },
            alVerGuia = {
                mostrarInformacion = false
                alVerGuia()
            },
            alEmergencia = {
                mostrarInformacion = false
                confirmarEmergencia = true
            },
            alBorrarDatos = {
                mostrarInformacion = false
                alBorrarDatos()
            },
            alCerrar = { mostrarInformacion = false }
        )
    }
    if (mostrarTerminos) {
        androidx.compose.ui.window.Dialog(
            onDismissRequest = { mostrarTerminos = false },
            properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
        ) {
            BarrasDialogoYberia()
            TerminosPantallaYberia(soloLectura = true, alAceptar = {}, alCerrar = { mostrarTerminos = false })
        }
    }
    if (confirmarEmergencia) {
        ConfirmarEmergenciaYberia { confirmarEmergencia = false }
    }
}

@Composable
private fun BarraNavegacionYberia(estado: PagerState, alElegir: (Int) -> Unit) {
    val paleta = LocalPaletaYberia.current
    BoxWithConstraints(
        Modifier
            .fillMaxWidth()
            .background(paleta.superficie)
    ) {
        val anchoItem = maxWidth / PaginaYberia.entries.size
        val posicion = (estado.currentPage + estado.currentPageOffsetFraction)
            .coerceIn(0f, (PaginaYberia.entries.size - 1).toFloat())
        Box(Modifier.fillMaxWidth().height(1.dp).background(paleta.lineaSuave))
        Box(
            Modifier
                .offset(x = anchoItem * posicion + (anchoItem - 64.dp) / 2, y = 8.dp)
                .size(64.dp, 32.dp)
                .background(paleta.acentoSuave, CircleShape)
        )
        Row(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 8.dp)) {
            PaginaYberia.entries.forEachIndexed { indice, pagina ->
                val cercania = (1f - abs(posicion - indice)).coerceIn(0f, 1f)
                val elegida = posicion.roundToInt() == indice
                val color = if (cercania > 0.5f) paleta.acento else paleta.textoSecundario
                Column(
                    Modifier
                        .weight(1f)
                        .clickable(role = Role.Tab, onClickLabel = pagina.tituloYberia) { alElegir(indice) },
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(Modifier.size(64.dp, 32.dp), contentAlignment = Alignment.Center) {
                        when (pagina) {
                            PaginaYberia.ANALISIS -> IconosYberia.Analizar(24.dp, color)
                            PaginaYberia.CATALOGO -> IconosYberia.Pildora(24.dp, color)
                            PaginaYberia.RECORDATORIOS -> IconosYberia.Reloj(24.dp, color)
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    TextoYberia(
                        pagina.tituloYberia,
                        EstilosYberia.pequeno.copy(fontWeight = if (elegida) FontWeight.Bold else FontWeight.Medium),
                        color,
                        lineas = 1,
                        alineacion = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun MarcaYberia(modifier: Modifier, amplio: Boolean) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Start) {
        IconosYberia.Logo(34.dp)
        Column(Modifier.padding(start = 10.dp)) {
            TextoYberia("FarmaGuard", EstilosYberia.h3, lineas = 1)
            if (amplio) {
                TextoYberia("Compras seguras en farmacia", EstilosYberia.pequeno, LocalPaletaYberia.current.textoSecundario, lineas = 1)
            }
        }
    }
}
