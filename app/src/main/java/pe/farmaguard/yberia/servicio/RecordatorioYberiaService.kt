package pe.farmaguard.yberia.servicio

import pe.farmaguard.yberia.datos.RepositorioYberia
import pe.farmaguard.yberia.modelo.MedicamentoYberia
import pe.farmaguard.yberia.modelo.MomentoComidaYberia
import pe.farmaguard.yberia.modelo.RecordatorioYberia
import pe.farmaguard.yberia.util.TextoYberia
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.time.temporal.ChronoUnit
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.math.ceil
import kotlin.math.max

class RecordatorioYberiaService(private val repositorioYberia: RepositorioYberia) {

    private val oyentesYberia = CopyOnWriteArrayList<() -> Unit>()

    fun listar(): List<RecordatorioYberia> = repositorioYberia.recordatoriosRecientes()

    fun alCambiar(oyente: () -> Unit) {
        oyentesYberia += oyente
    }

    fun quitarOyente(oyente: () -> Unit) {
        oyentesYberia -= oyente
    }

    fun guardar(recordatorioYberia: RecordatorioYberia): RecordatorioYberia {
        validar(recordatorioYberia)
        val guardado = repositorioYberia.guardarRecordatorio(recordatorioYberia)
        notificar()
        return guardado
    }

    fun editar(id: Long, datos: RecordatorioYberia): RecordatorioYberia {
        validar(datos)
        val existente = repositorioYberia.recordatorio(id)
            ?: throw IllegalArgumentException("El recordatorio ya no existe.")
        val guardado = repositorioYberia.guardarRecordatorio(existente.actualizadoDesde(datos))
        notificar()
        return guardado
    }

    fun eliminar(id: Long) {
        repositorioYberia.eliminarRecordatorio(id)
        notificar()
    }

    fun cambiarActivo(id: Long, activo: Boolean) {
        repositorioYberia.recordatorio(id)?.let { repositorioYberia.guardarRecordatorio(it.copy(activo = activo)) }
        notificar()
    }

    fun agregarAutomaticos(items: List<ItemCompraYberia>, ahora: LocalDateTime): ResultadoAutomaticoYberia {
        val creados = mutableListOf<RecordatorioYberia>()
        val omitidos = mutableListOf<String>()
        for (item in items) {
            val m = item.medicamento
            if (tieneRecordatorioVigente(m.nombre, ahora.toLocalDate())) {
                omitidos += m.nombre
                continue
            }
            val recordatorioYberia = sugerir(m, frecuenciaPara(item.unidadesDia), diasSugeridos(m), ahora)
            validar(recordatorioYberia)
            creados += repositorioYberia.guardarRecordatorio(recordatorioYberia)
        }
        if (creados.isNotEmpty()) notificar()
        return ResultadoAutomaticoYberia(creados, omitidos)
    }

    fun tieneRecordatorioVigente(medicamentoYberia: String, hoy: LocalDate): Boolean =
        listar().any {
            it.activo && TextoYberia.iguales(it.medicamento, medicamentoYberia) && !fechaFin(it).isBefore(hoy)
        }

    fun sugerir(m: MedicamentoYberia, frecuenciaHoras: Int, dias: Int, ahora: LocalDateTime): RecordatorioYberia {
        val momento = m.momentoComida
        val primera = primeraToma(momento, ahora)
        val hora = primera.toLocalTime().format(HORA_ISO)
        val fecha = primera.toLocalDate().toString()
        val notas = m.dosisSugerida ?: ""
        if (esSemanal(m)) {
            return RecordatorioYberia.cadaDias(
                m.nombre, 7, (SEMANAS_POR_DEFECTO - 1) * 7 + 1, momento, hora, fecha, notas
            )
        }
        return RecordatorioYberia(
            medicamento = m.nombre,
            frecuenciaHoras = frecuenciaHoras,
            duracionDias = dias,
            momentoComida = momento,
            horaInicio = hora,
            fechaInicio = fecha,
            notas = notas
        )
    }

    fun horarios(r: RecordatorioYberia): List<LocalTime> {
        val inicio = LocalTime.parse(r.horaInicio)
        val tomasPorDia = max(1, 24 / r.frecuenciaHoras)
        return (0 until tomasPorDia)
            .map { inicio.plusHours(it.toLong() * r.frecuenciaHoras) }
            .sorted()
    }

    fun fechaInicio(r: RecordatorioYberia): LocalDate = LocalDate.parse(r.fechaInicio)

    fun fechaFin(r: RecordatorioYberia): LocalDate = fechaInicio(r).plusDays(r.duracionDias - 1L)

    fun horariosDelDia(r: RecordatorioYberia, dia: LocalDate): List<LocalTime> {
        val inicio = fechaInicio(r)
        if (!r.activo || dia.isBefore(inicio) || dia.isAfter(fechaFin(r)) ||
            ChronoUnit.DAYS.between(inicio, dia) % r.intervaloDias != 0L
        ) {
            return emptyList()
        }
        val horaInicio = LocalTime.parse(r.horaInicio)
        return horarios(r).filter { dia != inicio || !it.isBefore(horaInicio) }
    }

    fun tomasEn(momento: LocalDateTime): List<RecordatorioYberia> {
        val minuto = momento.toLocalTime().truncatedTo(ChronoUnit.MINUTES)
        return listar().filter { minuto in horariosDelDia(it, momento.toLocalDate()) }
    }

    fun proximaToma(r: RecordatorioYberia, desde: LocalDateTime): LocalDateTime? {
        val hoy = desde.toLocalDate()
        return generateSequence(hoy) { it.plusDays(1) }
            .take(r.intervaloDias + 1)
            .flatMap { dia -> horariosDelDia(r, dia).asSequence().map { LocalDateTime.of(dia, it) } }
            .firstOrNull { !it.isBefore(desde) }
    }

    fun proximaToma(desde: LocalDateTime): TomaProgramadaYberia? =
        listar()
            .mapNotNull { r -> proximaToma(r, desde)?.let { TomaProgramadaYberia(r, it) } }
            .minByOrNull { it.cuando }

    private fun notificar() {
        oyentesYberia.forEach { it() }
    }

    companion object {
        val FRECUENCIAS = listOf(4, 6, 8, 12, 24)
        val COMIDAS: List<LocalTime> = listOf(LocalTime.of(8, 0), LocalTime.of(13, 0), LocalTime.of(20, 0))
        const val DIAS_POR_DEFECTO = 5
        const val SEMANAS_POR_DEFECTO = 4

        private val HORA_ISO: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")
        private val DIAS = Regex("(\\d+)(?:\\s*a\\s*(\\d+))?\\s*dias")
        private const val MINUTOS_COMIDA = 30L

        fun esSemanal(m: MedicamentoYberia): Boolean =
            TextoYberia.normalizar(m.dosisSugerida).contains("vez por semana")

        fun frecuenciaPara(unidadesDia: Int): Int {
            val horas = ceil(24.0 / max(1, unidadesDia)).toInt()
            return FRECUENCIAS.firstOrNull { it >= horas } ?: 24
        }

        fun diasSugeridos(m: MedicamentoYberia): Int {
            var dias = 0
            DIAS.findAll(TextoYberia.normalizar(m.dosisSugerida)).forEach {
                val valor = it.groupValues[2].ifEmpty { it.groupValues[1] }.toInt()
                dias = max(dias, valor)
            }
            return if (dias in 1..365) dias else DIAS_POR_DEFECTO
        }

        fun primeraToma(momento: MomentoComidaYberia?, ahora: LocalDateTime): LocalDateTime {
            val minimo = ahora.truncatedTo(ChronoUnit.MINUTES).plusMinutes(1)
            if (momento == null || momento == MomentoComidaYberia.INDIFERENTE) {
                val resto = minimo.minute % 5
                return if (resto == 0) minimo else minimo.plusMinutes(5L - resto)
            }
            val desfase = when (momento) {
                MomentoComidaYberia.ANTES -> -MINUTOS_COMIDA
                MomentoComidaYberia.DESPUES -> MINUTOS_COMIDA
                else -> 0L
            }
            val hoy = ahora.toLocalDate()
            return listOf(hoy, hoy.plusDays(1))
                .flatMap { dia -> COMIDAS.map { comida -> dia.atTime(comida).plusMinutes(desfase) } }
                .first { !it.isBefore(minimo) }
        }

        private fun validar(r: RecordatorioYberia) {
            require(r.medicamento.isNotBlank()) { "Indica el nombre del medicamento." }
            require(r.frecuenciaHoras in 1..24) { "La frecuencia debe estar entre 1 y 24 horas." }
            require(r.intervaloDias in 1..30) { "El intervalo debe estar entre 1 y 30 días." }
            require(r.duracionDias in 1..365) { "La duración debe estar entre 1 y 365 días." }
            try {
                LocalTime.parse(r.horaInicio)
                LocalDate.parse(r.fechaInicio)
            } catch (e: DateTimeParseException) {
                throw IllegalArgumentException("La fecha u hora de inicio no es válida.")
            }
        }
    }
}
