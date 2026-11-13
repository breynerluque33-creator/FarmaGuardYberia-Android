package pe.farmaguard.yberia

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import pe.farmaguard.yberia.ui.AnalisisPantallaYberia
import pe.farmaguard.yberia.ui.BotonIconoYberia
import pe.farmaguard.yberia.ui.CatalogoPantallaYberia
import pe.farmaguard.yberia.ui.EstadoAnalisisYberia
import pe.farmaguard.yberia.ui.EstilosYberia
import pe.farmaguard.yberia.ui.IconosYberia
import pe.farmaguard.yberia.ui.LocalPaletaYberia
import pe.farmaguard.yberia.ui.RecordatoriosPantallaYberia
import pe.farmaguard.yberia.ui.SegmentadoYberia
import pe.farmaguard.yberia.ui.TemaYberia
import pe.farmaguard.yberia.ui.TextoYberia

class MainActivityYberia : ComponentActivity() {

    private val permisoNotificacionesYberia =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val aplicacionYberia = AplicacionYberia.de(this)
        pedirPermisoNotificaciones()

        setContent {
            val sistemaOscuro = isSystemInDarkTheme()
            var oscuro by rememberSaveable {
                mutableStateOf(EstilosYberia.temaGuardado(this@MainActivityYberia) ?: sistemaOscuro)
            }
            val paleta = if (oscuro) EstilosYberia.oscuro else EstilosYberia.claro
            SideEffect {
                val barras = if (oscuro) SystemBarStyle.dark(paleta.fondo.toArgb())
                else SystemBarStyle.light(paleta.fondo.toArgb(), paleta.textoPrincipal.toArgb())
                enableEdgeToEdge(statusBarStyle = barras, navigationBarStyle = barras)
                WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = !oscuro
                    isAppearanceLightNavigationBars = !oscuro
                }
            }
            TemaYberia(oscuro) {
                AppYberia(aplicacionYberia, oscuro) {
                    oscuro = !oscuro
                    EstilosYberia.guardarTema(this@MainActivityYberia, oscuro)
                }
            }
        }
    }

    private fun pedirPermisoNotificaciones() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            permisoNotificacionesYberia.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}

private enum class PaginaYberia(val titulo: String) {
    ANALISIS("Analizar compra"),
    CATALOGO("Medicamentos"),
    RECORDATORIOS("Recordatorios")
}

@Composable
private fun AppYberia(aplicacionYberia: AplicacionYberia, oscuro: Boolean, alternarTema: () -> Unit) {
    val paleta = LocalPaletaYberia.current
    var pagina by rememberSaveable { mutableStateOf(PaginaYberia.ANALISIS) }
    val estadoAnalisis = remember { EstadoAnalisisYberia() }

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(paleta.fondo)
            .safeDrawingPadding()
    ) {
        val amplio = maxWidth >= 840.dp
        Column(Modifier.fillMaxSize().imePadding()) {
            val navegacion: @Composable (Modifier) -> Unit = { modificador ->
                SegmentadoYberia(
                    PaginaYberia.entries, pagina, { it.titulo }, { pagina = it }, modificador,
                    PaddingValues(horizontal = if (amplio) 20.dp else 4.dp, vertical = 9.dp)
                )
            }
            if (amplio) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 26.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MarcaYberia(Modifier.weight(1f))
                    navegacion(Modifier.widthIn(max = 560.dp))
                    Row(Modifier.weight(1f), horizontalArrangement = Arrangement.End) {
                        BotonTemaYberia(oscuro, alternarTema)
                    }
                }
            } else {
                Row(
                    Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 10.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MarcaYberia(Modifier.weight(1f))
                    BotonTemaYberia(oscuro, alternarTema)
                }
                navegacion(Modifier.fillMaxWidth().padding(horizontal = 14.dp))
                Spacer(Modifier.height(8.dp))
            }

            Column(Modifier.weight(1f)) {
                when (pagina) {
                    PaginaYberia.ANALISIS -> AnalisisPantallaYberia(
                        estadoAnalisis,
                        aplicacionYberia.medicamentoYberiaService,
                        aplicacionYberia.compatibilidadYberiaService,
                        aplicacionYberia.recordatorioYberiaService,
                        amplio
                    ) { pagina = PaginaYberia.RECORDATORIOS }
                    PaginaYberia.CATALOGO -> CatalogoPantallaYberia(
                        aplicacionYberia.medicamentoYberiaService,
                        aplicacionYberia.compatibilidadYberiaService,
                        amplio
                    )
                    PaginaYberia.RECORDATORIOS -> RecordatoriosPantallaYberia(
                        aplicacionYberia.recordatorioYberiaService,
                        aplicacionYberia.medicamentoYberiaService,
                        amplio
                    )
                }
            }

            if (amplio) {
                TextoYberia(
                    EstilosYberia.AVISO_LEGAL,
                    EstilosYberia.pequeno,
                    paleta.textoSecundario,
                    Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, bottom = 10.dp),
                    alineacion = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun MarcaYberia(modifier: Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        IconosYberia.Logo(38.dp)
        Column(Modifier.padding(start = 10.dp)) {
            TextoYberia("FarmaGuard", EstilosYberia.h2, lineas = 1)
            TextoYberia("Compras seguras en farmacia", EstilosYberia.pequeno, LocalPaletaYberia.current.textoSecundario, lineas = 1)
        }
    }
}

@Composable
private fun BotonTemaYberia(oscuro: Boolean, alternarTema: () -> Unit) {
    BotonIconoYberia(alternarTema, "Cambiar entre tema claro y oscuro") {
        IconosYberia.Tema(22.dp, oscuro)
    }
}
