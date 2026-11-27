package pe.farmaguard.yberia

import pe.farmaguard.yberia.datos.RepositorioYberia
import pe.farmaguard.yberia.modelo.InteraccionYberia
import pe.farmaguard.yberia.modelo.MedicamentoYberia
import pe.farmaguard.yberia.modelo.MomentoComidaYberia
import pe.farmaguard.yberia.modelo.NivelRiesgoYberia
import pe.farmaguard.yberia.modelo.RecordatorioYberia
import pe.farmaguard.yberia.modelo.TomaRegistradaYberia
import java.time.LocalDateTime
import java.io.File
import java.sql.DriverManager
import java.sql.ResultSet

class RepositorioPruebaYberia : RepositorioYberia {

    private val conexionYberia = DriverManager.getConnection("jdbc:sqlite::memory:").apply {
        listOf("schema.sql", "data.sql").forEach { archivo ->
            File("src/main/assets/db/$archivo").readText(Charsets.UTF_8)
                .split(";").map { it.trim() }.filter { it.isNotEmpty() }
                .forEach { sentencia -> createStatement().use { it.execute(sentencia) } }
        }
    }

    private val recordatoriosYberia = mutableListOf<RecordatorioYberia>()
    private var siguienteIdYberia = 1L
    private val tomasYberia = mutableListOf<TomaRegistradaYberia>()
    private val botiquinYberia = LinkedHashSet<Long>()

    override fun medicamentosPorNombre(): List<MedicamentoYberia> = medicamentos("nombre")

    override fun medicamentosPorId(): List<MedicamentoYberia> = medicamentos("id")

    private fun medicamentos(orden: String): List<MedicamentoYberia> =
        consultar("SELECT * FROM medicamentos ORDER BY $orden") { r ->
            MedicamentoYberia(
                id = r.getLong("id"),
                nombre = r.getString("nombre"),
                principioActivo = r.getString("principio_activo"),
                categoria = r.getString("categoria"),
                concentracion = r.getString("concentracion"),
                dosisMg = r.decimal("dosis_mg"),
                dosisMaxUnidadMg = r.decimal("dosis_max_unidad_mg"),
                dosisMaxDiariaMg = r.decimal("dosis_max_diaria_mg"),
                unidadesDiaHabitual = r.getInt("unidades_dia_habitual"),
                dosisSugerida = r.getString("dosis_sugerida"),
                momentoComida = MomentoComidaYberia.desde(r.getString("momento_comida")),
                requiereReceta = r.getInt("requiere_receta") != 0,
                descripcion = r.getString("descripcion"),
                consejos = r.getString("consejos")
            )
        }

    override fun interacciones(): List<InteraccionYberia> =
        consultar("SELECT * FROM interacciones ORDER BY id") { r ->
            InteraccionYberia(
                id = r.getLong("id"),
                principioA = r.getString("principio_a"),
                principioB = r.getString("principio_b"),
                nivelRiesgo = NivelRiesgoYberia.valueOf(r.getString("nivel_riesgo")),
                explicacion = r.getString("explicacion")
            )
        }

    override fun recordatoriosRecientes(): List<RecordatorioYberia> = recordatoriosYberia.sortedByDescending { it.id }

    override fun recordatorio(id: Long): RecordatorioYberia? = recordatoriosYberia.firstOrNull { it.id == id }

    override fun guardarRecordatorio(recordatorioYberia: RecordatorioYberia): RecordatorioYberia {
        val guardado = recordatorioYberia.id?.let { recordatorioYberia }
            ?: recordatorioYberia.copy(id = siguienteIdYberia++)
        recordatoriosYberia.removeAll { it.id == guardado.id }
        recordatoriosYberia += guardado
        return guardado
    }

    override fun eliminarRecordatorio(id: Long) {
        recordatoriosYberia.removeAll { it.id == id }
        tomasYberia.removeAll { it.recordatorioId == id }
    }

    override fun guardarToma(tomaYberia: TomaRegistradaYberia) {
        tomasYberia.removeAll { it.recordatorioId == tomaYberia.recordatorioId && it.programada == tomaYberia.programada }
        tomasYberia += tomaYberia
    }

    override fun tomasDesde(desde: LocalDateTime): List<TomaRegistradaYberia> =
        tomasYberia.filter { !it.programada.isBefore(desde) }.sortedBy { it.programada }

    override fun botiquin(): List<Long> = botiquinYberia.toList()

    override fun agregarAlBotiquin(medicamentoId: Long) {
        botiquinYberia += medicamentoId
    }

    override fun quitarDelBotiquin(medicamentoId: Long) {
        botiquinYberia -= medicamentoId
    }

    override fun borrarDatosPersonales() {
        recordatoriosYberia.clear()
        tomasYberia.clear()
        botiquinYberia.clear()
    }

    private fun <T> consultar(sql: String, leer: (ResultSet) -> T): List<T> =
        conexionYberia.createStatement().use { sentencia ->
            sentencia.executeQuery(sql).use { r -> buildList { while (r.next()) add(leer(r)) } }
        }

    private fun ResultSet.decimal(columna: String): Double? {
        val valor = getDouble(columna)
        return if (wasNull()) null else valor
    }
}
