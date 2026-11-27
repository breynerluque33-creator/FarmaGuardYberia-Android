package pe.farmaguard.yberia.datos

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import pe.farmaguard.yberia.modelo.InteraccionYberia
import pe.farmaguard.yberia.modelo.MedicamentoYberia
import pe.farmaguard.yberia.modelo.MomentoComidaYberia
import pe.farmaguard.yberia.modelo.NivelRiesgoYberia
import pe.farmaguard.yberia.modelo.RecordatorioYberia
import pe.farmaguard.yberia.modelo.EstadoTomaYberia
import pe.farmaguard.yberia.modelo.TomaRegistradaYberia
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

class BaseDatosYberia(private val contexto: Context) :
    SQLiteOpenHelper(contexto, "farmaguard.db", null, 1), RepositorioYberia {

    override fun onCreate(db: SQLiteDatabase) {
        ejecutarScript(db, "db/schema.sql")
    }

    override fun onUpgrade(db: SQLiteDatabase, anterior: Int, nueva: Int) {
        ejecutarScript(db, "db/schema.sql")
    }

    override fun onOpen(db: SQLiteDatabase) {
        super.onOpen(db)
        if (!db.isReadOnly) {
            db.beginTransaction()
            try {
                ejecutarScript(db, "db/schema.sql")
                agregarColumnaSiFalta(db)
                ejecutarScript(db, "db/data.sql")
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
        }
    }

    private fun ejecutarScript(db: SQLiteDatabase, ruta: String) {
        val texto = contexto.assets.open(ruta).bufferedReader(Charsets.UTF_8).use { it.readText() }
        texto.split(";").map { it.trim() }.filter { it.isNotEmpty() }.forEach { db.execSQL(it) }
    }

    private fun agregarColumnaSiFalta(db: SQLiteDatabase) {
        val columnas = mutableListOf<String>()
        db.rawQuery("PRAGMA table_info(recordatorios)", null).use { cursor ->
            while (cursor.moveToNext()) columnas += cursor.getString(cursor.getColumnIndexOrThrow("name"))
        }
        if ("intervalo_dias" !in columnas) {
            db.execSQL(
                "ALTER TABLE recordatorios ADD COLUMN intervalo_dias " +
                    "INTEGER NOT NULL DEFAULT 1 CHECK (intervalo_dias BETWEEN 1 AND 30)"
            )
        }
        if ("horas_fijas" !in columnas) {
            db.execSQL("ALTER TABLE recordatorios ADD COLUMN horas_fijas TEXT")
        }
    }

    override fun medicamentosPorNombre(): List<MedicamentoYberia> = medicamentos("nombre")

    override fun medicamentosPorId(): List<MedicamentoYberia> = medicamentos("id")

    private fun medicamentos(orden: String): List<MedicamentoYberia> =
        readableDatabase.rawQuery("SELECT * FROM medicamentos ORDER BY $orden", null).use { cursor ->
            buildList { while (cursor.moveToNext()) add(leerMedicamento(cursor)) }
        }

    override fun interacciones(): List<InteraccionYberia> =
        readableDatabase.rawQuery("SELECT * FROM interacciones ORDER BY id", null).use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    add(
                        InteraccionYberia(
                            id = cursor.getLong(cursor.getColumnIndexOrThrow("id")),
                            principioA = cursor.texto("principio_a")!!,
                            principioB = cursor.texto("principio_b")!!,
                            nivelRiesgo = NivelRiesgoYberia.valueOf(cursor.texto("nivel_riesgo")!!),
                            explicacion = cursor.texto("explicacion")!!
                        )
                    )
                }
            }
        }

    override fun recordatoriosRecientes(): List<RecordatorioYberia> =
        readableDatabase.rawQuery("SELECT * FROM recordatorios ORDER BY id DESC", null).use { cursor ->
            buildList { while (cursor.moveToNext()) add(leerRecordatorio(cursor)) }
        }

    override fun recordatorio(id: Long): RecordatorioYberia? =
        readableDatabase.rawQuery("SELECT * FROM recordatorios WHERE id = ?", arrayOf(id.toString())).use { cursor ->
            if (cursor.moveToFirst()) leerRecordatorio(cursor) else null
        }

    override fun guardarRecordatorio(recordatorioYberia: RecordatorioYberia): RecordatorioYberia {
        val valores = ContentValues().apply {
            put("medicamento", recordatorioYberia.medicamento)
            put("frecuencia_horas", recordatorioYberia.frecuenciaHoras)
            put("duracion_dias", recordatorioYberia.duracionDias)
            put("intervalo_dias", recordatorioYberia.intervaloDias)
            put("momento_comida", recordatorioYberia.momentoComida.name)
            put("hora_inicio", recordatorioYberia.horaInicio)
            put("fecha_inicio", recordatorioYberia.fechaInicio)
            put("notas", recordatorioYberia.notas)
            put("activo", if (recordatorioYberia.activo) 1 else 0)
            put("horas_fijas", recordatorioYberia.horasFijas)
        }
        val id = recordatorioYberia.id
        return if (id == null) {
            recordatorioYberia.copy(id = writableDatabase.insertOrThrow("recordatorios", null, valores))
        } else {
            writableDatabase.update("recordatorios", valores, "id = ?", arrayOf(id.toString()))
            recordatorioYberia
        }
    }

    override fun eliminarRecordatorio(id: Long) {
        writableDatabase.delete("recordatorios", "id = ?", arrayOf(id.toString()))
        writableDatabase.delete("tomas", "recordatorio_id = ?", arrayOf(id.toString()))
    }

    override fun guardarToma(tomaYberia: TomaRegistradaYberia) {
        val valores = ContentValues().apply {
            put("recordatorio_id", tomaYberia.recordatorioId)
            put("medicamento", tomaYberia.medicamento)
            put("programada", tomaYberia.programada.truncatedTo(ChronoUnit.MINUTES).toString())
            put("estado", tomaYberia.estado.name)
            put("registrada", LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS).toString())
        }
        writableDatabase.insertWithOnConflict("tomas", null, valores, SQLiteDatabase.CONFLICT_REPLACE)
    }

    override fun tomasDesde(desde: LocalDateTime): List<TomaRegistradaYberia> =
        readableDatabase.rawQuery(
            "SELECT * FROM tomas WHERE programada >= ? ORDER BY programada",
            arrayOf(desde.truncatedTo(ChronoUnit.MINUTES).toString())
        ).use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    add(
                        TomaRegistradaYberia(
                            recordatorioId = cursor.getLong(cursor.getColumnIndexOrThrow("recordatorio_id")),
                            medicamento = cursor.texto("medicamento")!!,
                            programada = LocalDateTime.parse(cursor.texto("programada")!!),
                            estado = EstadoTomaYberia.desde(cursor.texto("estado"))
                        )
                    )
                }
            }
        }

    override fun botiquin(): List<Long> =
        readableDatabase.rawQuery("SELECT medicamento_id FROM botiquin ORDER BY agregado", null).use { cursor ->
            buildList { while (cursor.moveToNext()) add(cursor.getLong(0)) }
        }

    override fun agregarAlBotiquin(medicamentoId: Long) {
        val valores = ContentValues().apply {
            put("medicamento_id", medicamentoId)
            put("agregado", LocalDateTime.now().toString())
        }
        writableDatabase.insertWithOnConflict("botiquin", null, valores, SQLiteDatabase.CONFLICT_IGNORE)
    }

    override fun quitarDelBotiquin(medicamentoId: Long) {
        writableDatabase.delete("botiquin", "medicamento_id = ?", arrayOf(medicamentoId.toString()))
    }

    override fun borrarDatosPersonales() {
        writableDatabase.apply {
            delete("recordatorios", null, null)
            delete("tomas", null, null)
            delete("botiquin", null, null)
        }
    }

    private fun leerMedicamento(cursor: Cursor) = MedicamentoYberia(
        id = cursor.getLong(cursor.getColumnIndexOrThrow("id")),
        nombre = cursor.texto("nombre")!!,
        principioActivo = cursor.texto("principio_activo")!!,
        categoria = cursor.texto("categoria")!!,
        concentracion = cursor.texto("concentracion"),
        dosisMg = cursor.decimal("dosis_mg"),
        dosisMaxUnidadMg = cursor.decimal("dosis_max_unidad_mg"),
        dosisMaxDiariaMg = cursor.decimal("dosis_max_diaria_mg"),
        unidadesDiaHabitual = cursor.getInt(cursor.getColumnIndexOrThrow("unidades_dia_habitual")),
        dosisSugerida = cursor.texto("dosis_sugerida"),
        momentoComida = MomentoComidaYberia.desde(cursor.texto("momento_comida")),
        requiereReceta = cursor.getInt(cursor.getColumnIndexOrThrow("requiere_receta")) != 0,
        descripcion = cursor.texto("descripcion")!!,
        consejos = cursor.texto("consejos")
    )

    private fun leerRecordatorio(cursor: Cursor) = RecordatorioYberia(
        id = cursor.getLong(cursor.getColumnIndexOrThrow("id")),
        medicamento = cursor.texto("medicamento")!!,
        frecuenciaHoras = cursor.getInt(cursor.getColumnIndexOrThrow("frecuencia_horas")),
        duracionDias = cursor.getInt(cursor.getColumnIndexOrThrow("duracion_dias")),
        momentoComida = MomentoComidaYberia.desde(cursor.texto("momento_comida")),
        horaInicio = cursor.texto("hora_inicio")!!,
        fechaInicio = cursor.texto("fecha_inicio")!!,
        notas = cursor.texto("notas"),
        intervaloDias = cursor.getInt(cursor.getColumnIndexOrThrow("intervalo_dias")),
        activo = cursor.getInt(cursor.getColumnIndexOrThrow("activo")) != 0,
        horasFijas = cursor.texto("horas_fijas")
    )

    private fun Cursor.texto(columna: String): String? {
        val indice = getColumnIndexOrThrow(columna)
        return if (isNull(indice)) null else getString(indice)
    }

    private fun Cursor.decimal(columna: String): Double? {
        val indice = getColumnIndexOrThrow(columna)
        return if (isNull(indice)) null else getDouble(indice)
    }
}
