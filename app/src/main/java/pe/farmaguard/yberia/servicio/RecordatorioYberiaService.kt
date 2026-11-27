package pe.farmaguard.yberia.servicio

import pe.farmaguard.yberia.datos.RepositorioYberia
import pe.farmaguard.yberia.modelo.EstadoTomaYberia
import pe.farmaguard.yberia.modelo.MedicamentoYberia
import pe.farmaguard.yberia.modelo.MomentoComidaYberia
import pe.farmaguard.yberia.modelo.RecordatorioYberia
import pe.farmaguard.yberia.modelo.TomaRegistradaYberia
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

    fun porId(id: Long): RecordatorioYberia? = repositorioYberia.recordatorio(id)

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

    fun borrarTodo() {
        repositorioYberia.borrarDatosPersonales()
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
        val notas = m.dosisSugerida ?: ""
        if (esSemanal(m)) {
            val primera = primeraToma(momento, ahora)
            return RecordatorioYberia.cadaDias(
                m.nombre, 7, (SEMANAS_POR_DEFECTO_YBERIA - 1) * 7 + 1, momento,
                primera.toLocalTime().format(HORA_ISO_YBERIA), primera.toLocalDate().toString(), notas
            )
        }
        val plan = planConComidas(momento, frecuenciaHoras, ahora)
        val primera = plan?.primera ?: primeraToma(momento, ahora)
        return RecordatorioYberia(
            medicamento = m.nombre,
            frecuenciaHoras = frecuenciaHoras,
            duracionDias = dias,
            momentoComida = momento,
            horaInicio = primera.toLocalTime().format(HORA_ISO_YBERIA),
            fechaInicio = primera.toLocalDate().toString(),
            notas = notas,
            horasFijas = plan?.horasFijas
        )
    }

    fun horarios(r: RecordatorioYberia): List<LocalTime> {
        val fijas = r.horasFijas
        if (!fijas.isNullOrBlank()) {
            return fijas.split(',').map { LocalTime.parse(it.trim()) }.sorted()
        }
        val inicio = LocalTime.parse(r.horaInicio)
        val tomasPorDia = max(1, 24 / r.frecuenciaHoras)
        return (0 until tomasPorDia)
            .map { inicio.plusHours(it.toLong() * r.frecuenciaHoras) }
            .sorted()
    }

    fun fechaInicio(r: RecordatorioYberia): LocalDate = LocalDate.parse(r.fechaInicio)

    fun fechaFin(r: RecordatorioYberia): LocalDate = fechaInicio(r).plusDays(r.duracionDias - 1L)

    fun diasRestantes(r: RecordatorioYberia, hoy: LocalDate): Long = ChronoUnit.DAYS.between(hoy, fechaFin(r)) + 1

    fun porTerminar(hoy: LocalDate): List<RecordatorioYberia> =
        listar().filter { it.activo && !it.semanal && diasRestantes(it, hoy) in 1..DIAS_AVISO_FIN_YBERIA.toLong() && it.duracionDias > DIAS_AVISO_FIN_YBERIA }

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

    fun registrarToma(recordatorioId: Long, programada: LocalDateTime, estado: EstadoTomaYberia) {
        val r = repositorioYberia.recordatorio(recordatorioId) ?: return
        repositorioYberia.guardarToma(
            TomaRegistradaYberia(recordatorioId, r.medicamento, programada.truncatedTo(ChronoUnit.MINUTES), estado)
        )
        notificar()
    }

    fun historial(ahora: LocalDateTime, dias: Int = DIAS_HISTORIAL_YBERIA): List<TomaRegistradaYberia> {
        val hoy = ahora.toLocalDate()
        val desde = hoy.minusDays(dias - 1L)
        val registradas = repositorioYberia.tomasDesde(desde.atStartOfDay())
            .associateBy { it.recordatorioId to it.programada }
        val limiteOlvido = ahora.minusMinutes(MINUTOS_PARA_OLVIDO_YBERIA)
        val tomas = mutableListOf<TomaRegistradaYberia>()
        for (r in listar()) {
            val id = r.id ?: continue
            var dia = desde
            while (!dia.isAfter(hoy)) {
                for (hora in horariosDelDia(r, dia)) {
                    val programada = LocalDateTime.of(dia, hora)
                    if (programada.isAfter(ahora)) continue
                    val estado = registradas[id to programada]?.estado
                        ?: if (programada.isBefore(limiteOlvido)) EstadoTomaYberia.OLVIDADA else EstadoTomaYberia.PENDIENTE
                    tomas += TomaRegistradaYberia(id, r.medicamento, programada, estado)
                }
                dia = dia.plusDays(1)
            }
        }
        return tomas.sortedByDescending { it.programada }
    }

    private fun notificar() {
        oyentesYberia.forEach { it() }
    }

    companion object {
        val FRECUENCIAS = listOf(4, 6, 8, 12, 24)
        val COMIDAS: List<LocalTime> = listOf(LocalTime.of(8, 0), LocalTime.of(13, 0), LocalTime.of(20, 0))
        const val DIAS_POR_DEFECTO = 5
        const val SEMANAS_POR_DEFECTO_YBERIA = 4
        const val DIAS_AVISO_FIN_YBERIA = 2
        const val DIAS_HISTORIAL_YBERIA = 7

        private val DESAYUNO_YBERIA = listOf(LocalTime.of(8, 0))
        private val DESAYUNO_Y_CENA_YBERIA = listOf(LocalTime.of(8, 0), LocalTime.of(20, 0))
        private val HORA_ISO_YBERIA: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")
        private val DIAS_YBERIA = Regex("(\\d+)(?:\\s*a\\s*(\\d+))?\\s*dias")
        private const val MINUTOS_COMIDA_YBERIA = 30L
        private const val MINUTOS_PARA_OLVIDO_YBERIA = 60L

        fun esSemanal(m: MedicamentoYberia): Boolean =
            TextoYberia.normalizar(m.dosisSugerida).contains("vez por semana")

        fun frecuenciaPara(unidadesDia: Int): Int {
            val horas = ceil(24.0 / max(1, unidadesDia)).toInt()
            return FRECUENCIAS.firstOrNull { it >= horas } ?: 24
        }

        fun diasSugeridos(m: MedicamentoYberia): Int {
            var dias = 0
            DIAS_YBERIA.findAll(TextoYberia.normalizar(m.dosisSugerida)).forEach {
                val valor = it.groupValues[2].ifEmpty { it.groupValues[1] }.toInt()
                dias = max(dias, valor)
            }
            return if (dias in 1..365) dias else DIAS_POR_DEFECTO
        }

        fun desfase(momento: MomentoComidaYberia?): Long = when (momento) {
            MomentoComidaYberia.ANTES -> -MINUTOS_COMIDA_YBERIA
            MomentoComidaYberia.DESPUES -> MINUTOS_COMIDA_YBERIA
            else -> 0L
        }

        fun horaDeComida(comida: LocalTime, momento: MomentoComidaYberia?): LocalTime = comida.plusMinutes(desfase(momento))

        fun horasConCadaComida(momento: MomentoComidaYberia?): List<LocalTime> = COMIDAS.map { horaDeComida(it, momento) }

        fun planConComidas(
            momento: MomentoComidaYberia?,
            frecuenciaHoras: Int,
            ahora: LocalDateTime,
            siempre: Boolean = false
        ): PlanComidasYberia? {
            if (!siempre && (momento == null || momento == MomentoComidaYberia.INDIFERENTE)) return null
            val comidas = when (frecuenciaHoras) {
                24 -> DESAYUNO_YBERIA
                12 -> DESAYUNO_Y_CENA_YBERIA
                8 -> COMIDAS
                else -> return null
            }
            val horas = comidas.map { horaDeComida(it, momento) }
            val minimo = ahora.truncatedTo(ChronoUnit.MINUTES).plusMinutes(1)
            val hoy = ahora.toLocalDate()
            val primera = listOf(hoy, hoy.plusDays(1))
                .flatMap { dia -> horas.map { dia.atTime(it) } }
                .first { !it.isBefore(minimo) }
            val fijas = if (frecuenciaHoras == 8) horas.joinToString(",") { it.format(HORA_ISO_YBERIA) } else null
            return PlanComidasYberia(primera, horas, fijas)
        }

        fun primeraToma(momento: MomentoComidaYberia?, ahora: LocalDateTime): LocalDateTime {
            val minimo = ahora.truncatedTo(ChronoUnit.MINUTES).plusMinutes(1)
            if (momento == null || momento == MomentoComidaYberia.INDIFERENTE) {
                val resto = minimo.minute % 5
                return if (resto == 0) minimo else minimo.plusMinutes(5L - resto)
            }
            val hoy = ahora.toLocalDate()
            return listOf(hoy, hoy.plusDays(1))
                .flatMap { dia -> COMIDAS.map { comida -> dia.atTime(horaDeComida(comida, momento)) } }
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
                r.horasFijas?.takeIf { it.isNotBlank() }?.split(',')?.forEach { LocalTime.parse(it.trim()) }
            } catch (e: DateTimeParseException) {
                throw IllegalArgumentException("La fecha u hora de inicio no es válida.")
            }
        }
    }
}
