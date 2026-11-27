package pe.farmaguard.yberia.alarmas

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import pe.farmaguard.yberia.AplicacionYberia
import pe.farmaguard.yberia.MainActivityYberia
import pe.farmaguard.yberia.R
import pe.farmaguard.yberia.modelo.EstadoTomaYberia
import pe.farmaguard.yberia.modelo.RecordatorioYberia
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

object AlarmasYberia {

    private const val CANAL_ANTIGUO_YBERIA = "tomas_yberia"
    private const val CANAL_YBERIA = "tomas_sonido_yberia_v2"
    const val EXTRA_MOMENTO_YBERIA = "momento_yberia"
    const val EXTRA_RECORDATORIO_YBERIA = "recordatorio_yberia"
    const val EXTRA_NOTIFICACION_YBERIA = "notificacion_yberia"
    const val EXTRA_ABRIR_RECORDATORIOS_YBERIA = "abrir_recordatorios_yberia"
    const val ACCION_TOMADA_YBERIA = "pe.farmaguard.yberia.TOMADA"
    const val ACCION_POSPONER_YBERIA = "pe.farmaguard.yberia.POSPONER"
    private const val PREFERENCIAS_YBERIA = "alarmas_yberia"
    private const val CLAVE_ULTIMO_AVISO_YBERIA = "ultimo_aviso"
    private const val MINUTOS_POSPONER_YBERIA = 10L
    private val VIBRACION_YBERIA = longArrayOf(0, 180, 120, 260)
    private val HORA_YBERIA: DateTimeFormatter = DateTimeFormatter.ofPattern("h:mm a", Locale.US)

    fun crearCanal(contexto: Context) {
        val gestor = contexto.getSystemService(NotificationManager::class.java)
        gestor.deleteNotificationChannel(CANAL_ANTIGUO_YBERIA)
        val sonido = Uri.parse(
            ContentResolver.SCHEME_ANDROID_RESOURCE + "://" + contexto.packageName + "/" + R.raw.toma_yberia
        )
        val atributos = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val canal = NotificationChannel(CANAL_YBERIA, "Tomas de medicamentos", NotificationManager.IMPORTANCE_HIGH).apply {
            description = "Avisos a la hora de cada toma, con el sonido de FarmaGuard"
            setSound(sonido, atributos)
            enableVibration(true)
            vibrationPattern = VIBRACION_YBERIA
            enableLights(true)
            lightColor = 0xFF0F766E.toInt()
            lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
        }
        gestor.createNotificationChannel(canal)
    }

    fun programar(contexto: Context) {
        val servicio = AplicacionYberia.de(contexto).recordatorioYberiaService
        val preferencias = contexto.getSharedPreferences(PREFERENCIAS_YBERIA, Context.MODE_PRIVATE)
        val ahora = LocalDateTime.now().truncatedTo(ChronoUnit.MINUTES)
        val ultimo = preferencias.getLong(CLAVE_ULTIMO_AVISO_YBERIA, 0L)
        val desdeUltimo = aFecha(ultimo).plusMinutes(1)
        val desde = if (ultimo > 0 && desdeUltimo.isAfter(ahora)) desdeUltimo else ahora

        val proxima = servicio.proximaToma(desde)
        val pendiente = intencionAlarma(contexto, proxima?.cuando, null, 0)
        contexto.getSystemService(AlarmManager::class.java).cancel(pendiente)
        if (proxima == null) return
        poner(contexto, aMilis(proxima.cuando), pendiente)
    }

    fun posponer(contexto: Context, recordatorioId: Long, programada: Long) {
        val cuando = LocalDateTime.now().plusMinutes(MINUTOS_POSPONER_YBERIA)
        val pendiente = intencionAlarma(contexto, aFecha(programada), recordatorioId, codigoPosposicion(recordatorioId))
        poner(contexto, aMilis(cuando), pendiente)
    }

    private fun poner(contexto: Context, milis: Long, pendiente: PendingIntent) {
        val alarmas = contexto.getSystemService(AlarmManager::class.java)
        val exactas = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmas.canScheduleExactAlarms()
        if (exactas) {
            alarmas.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, milis, pendiente)
        } else {
            alarmas.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, milis, pendiente)
        }
    }

    private fun intencionAlarma(contexto: Context, cuando: LocalDateTime?, recordatorioId: Long?, codigo: Int): PendingIntent {
        val intent = Intent(contexto, ReceptorAlarmaYberia::class.java).apply {
            if (cuando != null) putExtra(EXTRA_MOMENTO_YBERIA, aMilis(cuando))
            if (recordatorioId != null) putExtra(EXTRA_RECORDATORIO_YBERIA, recordatorioId)
        }
        return PendingIntent.getBroadcast(
            contexto, codigo, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun avisar(contexto: Context, milis: Long) {
        val servicio = AplicacionYberia.de(contexto).recordatorioYberiaService
        val momento = aFecha(milis).truncatedTo(ChronoUnit.MINUTES)
        servicio.tomasEn(momento).forEach { notificar(contexto, it, momento, pospuesta = false) }
        contexto.getSharedPreferences(PREFERENCIAS_YBERIA, Context.MODE_PRIVATE).edit()
            .putLong(CLAVE_ULTIMO_AVISO_YBERIA, aMilis(momento))
            .apply()
        programar(contexto)
    }

    fun avisarPospuesta(contexto: Context, recordatorioId: Long, programada: Long) {
        val r = AplicacionYberia.de(contexto).recordatorioYberiaService.porId(recordatorioId) ?: return
        if (r.activo) notificar(contexto, r, aFecha(programada), pospuesta = true)
    }

    private fun notificar(contexto: Context, r: RecordatorioYberia, programada: LocalDateTime, pospuesta: Boolean) {
        val puedeNotificar = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(contexto, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        if (!puedeNotificar) return
        val id = r.id ?: return
        val servicio = AplicacionYberia.de(contexto).recordatorioYberiaService
        val notificacionId = (id * 1440 + programada.hour * 60 + programada.minute).toInt()
        val abrir = PendingIntent.getActivity(
            contexto, 1,
            Intent(contexto, MainActivityYberia::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
                .putExtra(EXTRA_ABRIR_RECORDATORIOS_YBERIA, true),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val restantes = servicio.diasRestantes(r, programada.toLocalDate())
        val detalle = buildString {
            append(r.momentoComida.etiqueta)
            if (!r.notas.isNullOrBlank()) append(". ").append(r.notas)
            if (!r.semanal && r.duracionDias > 2 && restantes in 1..2) {
                append(if (restantes == 1L) ". Hoy es el último día del tratamiento." else ". Quedan 2 días de tratamiento.")
            }
        }
        val notificacion = NotificationCompat.Builder(contexto, CANAL_YBERIA)
            .setSmallIcon(R.drawable.ic_notificacion_yberia)
            .setColor(0xFF0F766E.toInt())
            .setSubText((if (pospuesta) "Pospuesto · " else "Recordatorio · ") + programada.format(HORA_YBERIA))
            .setContentTitle("Toma tu " + r.medicamento)
            .setContentText(detalle)
            .setStyle(NotificationCompat.BigTextStyle().bigText(detalle))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setContentIntent(abrir)
            .addAction(0, "Ya la tomé", accion(contexto, ACCION_TOMADA_YBERIA, id, programada, notificacionId))
            .addAction(0, "Posponer 10 min", accion(contexto, ACCION_POSPONER_YBERIA, id, programada, notificacionId))
            .build()
        NotificationManagerCompat.from(contexto).notify(notificacionId, notificacion)
    }

    private fun accion(contexto: Context, accion: String, id: Long, programada: LocalDateTime, notificacionId: Int): PendingIntent {
        val intent = Intent(contexto, ReceptorAccionYberia::class.java).apply {
            action = accion
            putExtra(EXTRA_RECORDATORIO_YBERIA, id)
            putExtra(EXTRA_MOMENTO_YBERIA, aMilis(programada))
            putExtra(EXTRA_NOTIFICACION_YBERIA, notificacionId)
        }
        val codigo = notificacionId * 2 + if (accion == ACCION_TOMADA_YBERIA) 0 else 1
        return PendingIntent.getBroadcast(contexto, codigo, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    private fun codigoPosposicion(recordatorioId: Long): Int = 100_000 + recordatorioId.toInt()

    private fun aMilis(fecha: LocalDateTime): Long = fecha.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

    private fun aFecha(milis: Long): LocalDateTime = LocalDateTime.ofInstant(Instant.ofEpochMilli(milis), ZoneId.systemDefault())

    fun registrarTomada(contexto: Context, recordatorioId: Long, programada: Long) {
        AplicacionYberia.de(contexto).recordatorioYberiaService
            .registrarToma(recordatorioId, aFecha(programada), EstadoTomaYberia.TOMADA)
    }
}

class ReceptorAlarmaYberia : BroadcastReceiver() {
    override fun onReceive(contexto: Context, intent: Intent) {
        val milis = intent.getLongExtra(AlarmasYberia.EXTRA_MOMENTO_YBERIA, System.currentTimeMillis())
        val recordatorioId = intent.getLongExtra(AlarmasYberia.EXTRA_RECORDATORIO_YBERIA, -1L)
        if (recordatorioId >= 0) {
            AlarmasYberia.avisarPospuesta(contexto, recordatorioId, milis)
        } else {
            AlarmasYberia.avisar(contexto, milis)
        }
    }
}

class ReceptorAccionYberia : BroadcastReceiver() {
    override fun onReceive(contexto: Context, intent: Intent) {
        val recordatorioId = intent.getLongExtra(AlarmasYberia.EXTRA_RECORDATORIO_YBERIA, -1L)
        val programada = intent.getLongExtra(AlarmasYberia.EXTRA_MOMENTO_YBERIA, 0L)
        val notificacionId = intent.getIntExtra(AlarmasYberia.EXTRA_NOTIFICACION_YBERIA, 0)
        if (recordatorioId < 0) return
        NotificationManagerCompat.from(contexto).cancel(notificacionId)
        when (intent.action) {
            AlarmasYberia.ACCION_TOMADA_YBERIA -> AlarmasYberia.registrarTomada(contexto, recordatorioId, programada)
            AlarmasYberia.ACCION_POSPONER_YBERIA -> AlarmasYberia.posponer(contexto, recordatorioId, programada)
        }
    }
}

class ReceptorArranqueYberia : BroadcastReceiver() {
    override fun onReceive(contexto: Context, intent: Intent) {
        AlarmasYberia.crearCanal(contexto)
        AlarmasYberia.programar(contexto)
    }
}
