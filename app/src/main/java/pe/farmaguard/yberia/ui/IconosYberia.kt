package pe.farmaguard.yberia.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.background
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import pe.farmaguard.yberia.modelo.NivelRiesgoYberia
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

object IconosYberia {

    private fun DrawScope.trazo(ancho: Float) = Stroke(width = ancho, cap = StrokeCap.Round, join = StrokeJoin.Round)

    private fun DrawScope.linea(color: Color, x1: Float, y1: Float, x2: Float, y2: Float, ancho: Float) {
        drawLine(color, Offset(x1, y1), Offset(x2, y2), strokeWidth = ancho, cap = StrokeCap.Round)
    }

    @Composable
    fun Nivel(nivel: NivelRiesgoYberia, tam: Dp) {
        val paleta = LocalPaletaYberia.current
        val color = paleta.colorNivel(nivel)
        Canvas(Modifier.size(tam)) {
            val t = size.width
            if (nivel == NivelRiesgoYberia.PRECAUCION) {
                val triangulo = Path().apply {
                    moveTo(t * 0.5f, t * 0.1f)
                    lineTo(t * 0.93f, t * 0.86f)
                    lineTo(t * 0.07f, t * 0.86f)
                    close()
                }
                drawPath(triangulo, color, style = Fill)
                drawPath(triangulo, color, style = trazo(t * 0.1f))
            } else {
                drawCircle(color, radius = t / 2)
            }
            val ancho = t * 0.1f
            when (nivel) {
                NivelRiesgoYberia.SEGURO -> {
                    val check = Path().apply {
                        moveTo(t * 0.29f, t * 0.52f)
                        lineTo(t * 0.44f, t * 0.67f)
                        lineTo(t * 0.72f, t * 0.37f)
                    }
                    drawPath(check, Color.White, style = trazo(ancho))
                }
                NivelRiesgoYberia.PRECAUCION -> {
                    linea(Color.White, t * 0.5f, t * 0.4f, t * 0.5f, t * 0.6f, ancho)
                    val punto = t * 0.11f
                    drawCircle(Color.White, radius = punto / 2, center = Offset(t * 0.5f, t * 0.7f + punto / 2))
                }
                NivelRiesgoYberia.PELIGRO -> {
                    linea(Color.White, t * 0.35f, t * 0.35f, t * 0.65f, t * 0.65f, ancho)
                    linea(Color.White, t * 0.65f, t * 0.35f, t * 0.35f, t * 0.65f, ancho)
                }
            }
        }
    }

    @Composable
    fun Buscar(tam: Dp, color: Color = LocalPaletaYberia.current.textoSecundario) {
        Canvas(Modifier.size(tam)) {
            val t = size.width
            val ancho = max(1.5f * density, t * 0.1f)
            drawCircle(color, radius = t * 0.27f, center = Offset(t * 0.39f, t * 0.39f), style = trazo(ancho))
            linea(color, t * 0.6f, t * 0.6f, t * 0.86f, t * 0.86f, ancho)
        }
    }

    @Composable
    fun Eliminar(tam: Dp, color: Color = LocalPaletaYberia.current.textoSecundario) {
        Canvas(Modifier.size(tam)) {
            val t = size.width
            val ancho = max(1.4f * density, t * 0.08f)
            linea(color, t * 0.16f, t * 0.27f, t * 0.84f, t * 0.27f, ancho)
            val asa = Path().apply {
                moveTo(t * 0.38f, t * 0.27f)
                lineTo(t * 0.38f, t * 0.14f)
                lineTo(t * 0.62f, t * 0.14f)
                lineTo(t * 0.62f, t * 0.27f)
            }
            drawPath(asa, color, style = trazo(ancho))
            val cuerpo = Path().apply {
                moveTo(t * 0.25f, t * 0.27f)
                lineTo(t * 0.3f, t * 0.87f)
                lineTo(t * 0.7f, t * 0.87f)
                lineTo(t * 0.75f, t * 0.27f)
            }
            drawPath(cuerpo, color, style = trazo(ancho))
            linea(color, t * 0.44f, t * 0.42f, t * 0.44f, t * 0.72f, ancho)
            linea(color, t * 0.56f, t * 0.42f, t * 0.56f, t * 0.72f, ancho)
        }
    }

    @Composable
    fun Mas(tam: Dp, color: Color) {
        Canvas(Modifier.size(tam)) {
            val t = size.width
            val ancho = max(1.6f * density, t * 0.12f)
            linea(color, t * 0.5f, t * 0.2f, t * 0.5f, t * 0.8f, ancho)
            linea(color, t * 0.2f, t * 0.5f, t * 0.8f, t * 0.5f, ancho)
        }
    }

    @Composable
    fun Menos(tam: Dp, color: Color = LocalPaletaYberia.current.textoPrincipal) {
        Canvas(Modifier.size(tam)) {
            val t = size.width
            linea(color, t * 0.2f, t * 0.5f, t * 0.8f, t * 0.5f, max(1.6f * density, t * 0.12f))
        }
    }

    @Composable
    fun Cerrar(tam: Dp, color: Color) {
        Canvas(Modifier.size(tam)) {
            val t = size.width
            val ancho = max(1.6f * density, t * 0.14f)
            linea(color, t * 0.15f, t * 0.15f, t * 0.85f, t * 0.85f, ancho)
            linea(color, t * 0.85f, t * 0.15f, t * 0.15f, t * 0.85f, ancho)
        }
    }

    @Composable
    fun Check(tam: Dp) {
        val paleta = LocalPaletaYberia.current
        Canvas(Modifier.size(tam)) {
            val t = size.width
            drawCircle(paleta.acentoSuave, radius = t / 2)
            val check = Path().apply {
                moveTo(t * 0.29f, t * 0.52f)
                lineTo(t * 0.44f, t * 0.66f)
                lineTo(t * 0.71f, t * 0.37f)
            }
            drawPath(check, paleta.acento, style = trazo(max(1.5f * density, t * 0.11f)))
        }
    }

    @Composable
    fun Reloj(tam: Dp, color: Color = LocalPaletaYberia.current.acento) {
        Canvas(Modifier.size(tam)) {
            val t = size.width
            val ancho = max(1.6f * density, t * 0.09f)
            drawCircle(color, radius = t * 0.42f, style = trazo(ancho))
            val agujas = Path().apply {
                moveTo(t * 0.5f, t * 0.27f)
                lineTo(t * 0.5f, t * 0.5f)
                lineTo(t * 0.67f, t * 0.62f)
            }
            drawPath(agujas, color, style = trazo(ancho))
        }
    }

    @Composable
    fun Logo(tam: Dp) {
        val acento = LocalPaletaYberia.current.acento
        Canvas(Modifier.size(tam)) {
            val t = size.width
            drawRoundRect(acento, cornerRadius = CornerRadius(t * 0.19f))
            val grosor = t * 0.2f
            val largo = t * 0.56f
            val inicio = (t - largo) / 2
            val centro = (t - grosor) / 2
            val radio = CornerRadius(grosor * 0.3f)
            drawRoundRect(Color.White, Offset(centro, inicio), Size(grosor, largo), radio)
            drawRoundRect(Color.White, Offset(inicio, centro), Size(largo, grosor), radio)
        }
    }

    @Composable
    fun Tema(tam: Dp, oscuro: Boolean) {
        val color = LocalPaletaYberia.current.textoSecundario
        Canvas(Modifier.size(tam)) {
            val t = size.width
            if (oscuro) {
                drawCircle(color, radius = t * 0.2f)
                val ancho = max(1.5f * density, t * 0.08f)
                for (i in 0 until 8) {
                    val angulo = Math.PI / 4 * i
                    linea(
                        color,
                        (t * 0.5 + cos(angulo) * t * 0.33).toFloat(), (t * 0.5 + sin(angulo) * t * 0.33).toFloat(),
                        (t * 0.5 + cos(angulo) * t * 0.44).toFloat(), (t * 0.5 + sin(angulo) * t * 0.44).toFloat(),
                        ancho
                    )
                }
            } else {
                val luna = Path().apply {
                    addOval(Rect(t * 0.12f, t * 0.12f, t * 0.88f, t * 0.88f))
                }
                val sombra = Path().apply {
                    addOval(Rect(t * 0.36f, t * 0.02f, t * 0.98f, t * 0.64f))
                }
                drawPath(Path.combine(PathOperation.Difference, luna, sombra), color)
            }
        }
    }

    @Composable
    fun Editar(tam: Dp, color: Color = LocalPaletaYberia.current.textoSecundario) {
        Canvas(Modifier.size(tam)) {
            val t = size.width
            val ancho = max(1.4f * density, t * 0.08f)
            val lapiz = Path().apply {
                moveTo(t * 0.16f, t * 0.84f)
                lineTo(t * 0.2f, t * 0.64f)
                lineTo(t * 0.66f, t * 0.18f)
                lineTo(t * 0.82f, t * 0.34f)
                lineTo(t * 0.36f, t * 0.8f)
                close()
            }
            drawPath(lapiz, color, style = trazo(ancho))
            linea(color, t * 0.56f, t * 0.28f, t * 0.72f, t * 0.44f, ancho)
        }
    }

    @Composable
    fun Atras(tam: Dp, color: Color = LocalPaletaYberia.current.acento) {
        Canvas(Modifier.size(tam)) {
            val t = size.width
            val ancho = max(1.6f * density, t * 0.1f)
            val flecha = Path().apply {
                moveTo(t * 0.6f, t * 0.22f)
                lineTo(t * 0.32f, t * 0.5f)
                lineTo(t * 0.6f, t * 0.78f)
            }
            drawPath(flecha, color, style = trazo(ancho))
        }
    }

    @Composable
    fun Avatar(texto: String?, tam: Dp) {
        val paleta = LocalPaletaYberia.current
        val inicial = if (texto.isNullOrBlank()) "?" else texto.substring(0, 1).uppercase()
        Box(
            Modifier.size(tam).background(paleta.acentoSuave, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                inicial,
                style = TextStyle(
                    color = paleta.acento,
                    fontWeight = FontWeight.Bold,
                    fontSize = (tam.value * 0.44f).sp
                )
            )
        }
    }
}
