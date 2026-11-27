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
import androidx.compose.ui.graphics.drawscope.rotate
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
    fun Info(tam: Dp, color: Color = LocalPaletaYberia.current.textoSecundario) {
        Canvas(Modifier.size(tam)) {
            val t = size.width
            val ancho = max(1.5f * density, t * 0.08f)
            drawCircle(color, radius = t * 0.42f, style = trazo(ancho))
            linea(color, t * 0.5f, t * 0.46f, t * 0.5f, t * 0.7f, max(1.7f * density, t * 0.1f))
            drawCircle(color, radius = max(1.2f * density, t * 0.06f), center = Offset(t * 0.5f, t * 0.31f))
        }
    }

    @Composable
    fun Ayuda(tam: Dp, color: Color = LocalPaletaYberia.current.textoSecundario) {
        Canvas(Modifier.size(tam)) {
            val t = size.width
            val ancho = max(1.5f * density, t * 0.08f)
            drawCircle(color, radius = t * 0.42f, style = trazo(ancho))
            val gancho = Path().apply {
                moveTo(t * 0.37f, t * 0.38f)
                cubicTo(t * 0.37f, t * 0.24f, t * 0.63f, t * 0.24f, t * 0.63f, t * 0.38f)
                cubicTo(t * 0.63f, t * 0.48f, t * 0.5f, t * 0.48f, t * 0.5f, t * 0.59f)
            }
            drawPath(gancho, color, style = trazo(max(1.6f * density, t * 0.09f)))
            drawCircle(color, radius = max(1.2f * density, t * 0.06f), center = Offset(t * 0.5f, t * 0.72f))
        }
    }

    @Composable
    fun Telefono(tam: Dp, color: Color) {
        Canvas(Modifier.size(tam)) {
            val t = size.width
            val auricular = Path().apply {
                moveTo(t * 0.22f, t * 0.14f)
                lineTo(t * 0.38f, t * 0.14f)
                lineTo(t * 0.44f, t * 0.32f)
                lineTo(t * 0.34f, t * 0.4f)
                cubicTo(t * 0.4f, t * 0.52f, t * 0.48f, t * 0.6f, t * 0.6f, t * 0.66f)
                lineTo(t * 0.68f, t * 0.56f)
                lineTo(t * 0.86f, t * 0.62f)
                lineTo(t * 0.86f, t * 0.78f)
                cubicTo(t * 0.86f, t * 0.84f, t * 0.82f, t * 0.88f, t * 0.76f, t * 0.88f)
                cubicTo(t * 0.42f, t * 0.86f, t * 0.14f, t * 0.58f, t * 0.12f, t * 0.24f)
                cubicTo(t * 0.12f, t * 0.18f, t * 0.16f, t * 0.14f, t * 0.22f, t * 0.14f)
                close()
            }
            drawPath(auricular, color)
        }
    }

    @Composable
    fun Analizar(tam: Dp, color: Color) {
        Canvas(Modifier.size(tam)) {
            val t = size.width
            val ancho = max(1.6f * density, t * 0.085f)
            val bolsa = Path().apply {
                moveTo(t * 0.2f, t * 0.32f)
                lineTo(t * 0.8f, t * 0.32f)
                lineTo(t * 0.74f, t * 0.88f)
                lineTo(t * 0.26f, t * 0.88f)
                close()
            }
            drawPath(bolsa, color, style = trazo(ancho))
            val asa = Path().apply {
                moveTo(t * 0.37f, t * 0.32f)
                cubicTo(t * 0.37f, t * 0.1f, t * 0.63f, t * 0.1f, t * 0.63f, t * 0.32f)
            }
            drawPath(asa, color, style = trazo(ancho))
            val check = Path().apply {
                moveTo(t * 0.37f, t * 0.6f)
                lineTo(t * 0.47f, t * 0.7f)
                lineTo(t * 0.64f, t * 0.5f)
            }
            drawPath(check, color, style = trazo(ancho))
        }
    }

    @Composable
    fun Pildora(tam: Dp, color: Color) {
        Canvas(Modifier.size(tam)) {
            val t = size.width
            val ancho = max(1.6f * density, t * 0.085f)
            rotate(-45f) {
                drawRoundRect(
                    color, Offset(t * 0.12f, t * 0.34f), Size(t * 0.76f, t * 0.32f),
                    CornerRadius(t * 0.16f), style = trazo(ancho)
                )
                drawRoundRect(color, Offset(t * 0.12f, t * 0.34f), Size(t * 0.38f, t * 0.32f), CornerRadius(t * 0.16f))
                drawRect(color, Offset(t * 0.34f, t * 0.34f), Size(t * 0.16f, t * 0.32f))
            }
        }
    }

    @Composable
    fun Botiquin(tam: Dp, color: Color = LocalPaletaYberia.current.acento) {
        Canvas(Modifier.size(tam)) {
            val t = size.width
            val ancho = max(1.6f * density, t * 0.085f)
            drawRoundRect(color, Offset(t * 0.1f, t * 0.28f), Size(t * 0.8f, t * 0.6f), CornerRadius(t * 0.1f), style = trazo(ancho))
            drawRoundRect(color, Offset(t * 0.36f, t * 0.12f), Size(t * 0.28f, t * 0.16f), CornerRadius(t * 0.05f), style = trazo(ancho))
            linea(color, t * 0.5f, t * 0.46f, t * 0.5f, t * 0.72f, ancho)
            linea(color, t * 0.37f, t * 0.59f, t * 0.63f, t * 0.59f, ancho)
        }
    }

    @Composable
    fun Compartir(tam: Dp, color: Color) {
        Canvas(Modifier.size(tam)) {
            val t = size.width
            val ancho = max(1.5f * density, t * 0.08f)
            val a = Offset(t * 0.72f, t * 0.22f)
            val b = Offset(t * 0.28f, t * 0.5f)
            val c = Offset(t * 0.72f, t * 0.78f)
            drawLine(color, a, b, strokeWidth = ancho)
            drawLine(color, b, c, strokeWidth = ancho)
            listOf(a, b, c).forEach { drawCircle(color, radius = t * 0.12f, center = it) }
        }
    }

    @Composable
    fun Historial(tam: Dp, color: Color = LocalPaletaYberia.current.textoSecundario) {
        Canvas(Modifier.size(tam)) {
            val t = size.width
            val ancho = max(1.5f * density, t * 0.085f)
            drawRoundRect(color, Offset(t * 0.14f, t * 0.18f), Size(t * 0.72f, t * 0.68f), CornerRadius(t * 0.08f), style = trazo(ancho))
            linea(color, t * 0.14f, t * 0.38f, t * 0.86f, t * 0.38f, ancho)
            linea(color, t * 0.34f, t * 0.1f, t * 0.34f, t * 0.24f, ancho)
            linea(color, t * 0.66f, t * 0.1f, t * 0.66f, t * 0.24f, ancho)
            val check = Path().apply {
                moveTo(t * 0.36f, t * 0.6f)
                lineTo(t * 0.46f, t * 0.7f)
                lineTo(t * 0.64f, t * 0.52f)
            }
            drawPath(check, color, style = trazo(ancho))
        }
    }

    @Composable
    fun Teclado(tam: Dp, color: Color = LocalPaletaYberia.current.textoSecundario) {
        Canvas(Modifier.size(tam)) {
            val t = size.width
            val ancho = max(1.4f * density, t * 0.07f)
            drawRoundRect(color, Offset(t * 0.08f, t * 0.24f), Size(t * 0.84f, t * 0.52f), CornerRadius(t * 0.08f), style = trazo(ancho))
            for (fila in 0..1) {
                for (col in 0..3) {
                    drawCircle(color, radius = t * 0.035f, center = Offset(t * (0.26f + col * 0.16f), t * (0.4f + fila * 0.12f)))
                }
            }
            linea(color, t * 0.32f, t * 0.64f, t * 0.68f, t * 0.64f, ancho)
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
