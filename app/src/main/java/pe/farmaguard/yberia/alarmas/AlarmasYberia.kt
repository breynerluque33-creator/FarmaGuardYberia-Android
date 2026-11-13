package pe.farmaguard.yberia.alarmas

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import pe.farmaguard.yberia.AplicacionYberia
import pe.farmaguard.yberia.MainActivityYberia
import pe.farmaguard.yberia.R
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

object AlarmasYberia {

    private const val CANAL = "tomas_yberia"
    const val EXTRA_MOMENTO = "momento_yberia"
    private const val PREFERENCIAS = "alarmas_yberia"
    private const val CLAVE_ULTIMO_AVISO = "ultimo_aviso"
    private val HORA: DateTimeFormatter = DateTimeFormatter.ofPattern("h:mm a", Locale.US)

    fun crearCanal(contexto: Context) {
        val canal = NotificationChannel(CANAL, "Tomas de medicamentos", NotificationManager.IMPORTANCE_HIGH).apply {
            description = "Avisos a la hora de cada toma"
            enableVibration(true)
        }
        contexto.getSystemService(NotificationManager::class.java).createNotificationChannel(canal)
    }

    fun programar(contexto: Context) {
        val servicio = AplicacionYberia.de(contexto).recordatorioYberiaService
        val preferencias = contexto.getSharedPreferences(PREFERENCIAS, Context.MODE_PRIVATE)
        val ahora = LocalDateTime.now().truncatedTo(ChronoUnit.MINUTES)
        val ultimo = preferencias.getLong(CLAVE_ULTIMO_AVISO, 0L)
        val desdeUltimo = LocalDateTime.ofInstant(Instant.ofEpochMilli(ultimo), ZoneId.systemDefault())
            .plusMinutes(1)
        val desde = if (ultimo > 0 && desdeUltimo.isAfter(ahora)) desdeUltimo else ahora

        val alarmas = contexto.getSystemService(AlarmManager::class.java)
        val proxima = servicio.proximaToma(desde)
        val pendiente = intencion(contexto, proxima?.cuando)
        alarmas.cancel(pendiente)
        if (proxima == null) return

        val milis = proxima.cuando.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val exactas = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmas.canScheduleExactAlarms()
        if (exactas) {
            alarmas.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, milis, pendiente)
        } else {
            alarmas.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, milis, pendiente)
        }
    }

    private fun intencion(contexto: Context, cuando: LocalDateTime?): PendingIntent {
        val intent = Intent(contexto, ReceptorAlarmaYberia::class.java).apply {
            if (cuando != null) {
                putExtra(EXTRA_MOMENTO, cuando.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli())
            }
        }
        return PendingIntent.getBroadcast(
            contexto, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun avisar(contexto: Context, milis: Long) {
        val servicio = AplicacionYberia.de(contexto).recordatorioYberiaService
        val momento = LocalDateTime.ofInstant(Instant.ofEpochMilli(milis), ZoneId.systemDefault())
            .truncatedTo(ChronoUnit.MINUTES)
        val puedeNotificar = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(contexto, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

        if (puedeNotificar) {
            val abrir = PendingIntent.getActivity(
                contexto, 1,
                Intent(contexto, MainActivityYberia::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            servicio.tomasEn(momento).forEach { r ->
                val detalle = r.momentoComida.etiqueta + if (r.notas.isNullOrBlank()) "" else ". " + r.notas
                val notificacion = NotificationCompat.Builder(contexto, CANAL)
                    .setSmallIcon(R.drawable.ic_notificacion_yberia)
                    .setColor(0xFF0F766E.toInt())
                    .setSubText("Recordatorio · " + momento.format(HORA))
                    .setContentTitle("Toma tu " + r.medicamento)
                    .setContentText(detalle)
                    .setStyle(NotificationCompat.BigTextStyle().bigText(detalle))
                    .setPriority(NotificationCompat.PRIORITY_HIGH)
                    .setCategory(NotificationCompat.CATEGORY_REMINDER)
                    .setAutoCancel(true)
                    .setContentIntent(abrir)
                    .build()
                NotificationManagerCompat.from(contexto).notify(((r.id ?: 0L) * 1440 + momento.hour * 60 + momento.minute).toInt(), notificacion)
            }
        }

        contexto.getSharedPreferences(PREFERENCIAS, Context.MODE_PRIVATE).edit()
            .putLong(CLAVE_ULTIMO_AVISO, momento.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli())
            .apply()
        programar(contexto)
    }

}

class ReceptorAlarmaYberia : BroadcastReceiver() {
    override fun onReceive(contexto: Context, intent: Intent) {
        val milis = intent.getLongExtra(AlarmasYberia.EXTRA_MOMENTO, System.currentTimeMillis())
        AlarmasYberia.avisar(contexto, milis)
    }
}

class ReceptorArranqueYberia : BroadcastReceiver() {
    override fun onReceive(contexto: Context, intent: Intent) {
        AlarmasYberia.programar(contexto)
    }
}
