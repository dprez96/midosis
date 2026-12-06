package cl.midosis.core.aplicacion.emision

import cl.midosis.core.dominio.canje.RepositorioDeSobres
import cl.midosis.core.dominio.catalogo.CatalogoDeProductos
import cl.midosis.core.dominio.catalogo.Gtin
import cl.midosis.core.dominio.comuna.CodigoComuna
import cl.midosis.core.dominio.emision.EmisionInvalida
import cl.midosis.core.infraestructura.persistencia.ContextoComuna
import java.sql.Timestamp
import java.time.Instant
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.stereotype.Service
import tools.jackson.databind.json.JsonMapper

/**
 * Revocación de un código emitido por error (HU-07): queda invalidado para el canje en línea y
 * la revocación queda registrada con quién, cuándo y por qué.
 *
 * El QR impreso se verifica sin conexión y no se puede «desimprimir»: si el paciente ya lo
 * escaneó, lo corrige el código de reemplazo de la HU-33. Este es el alcance declarado.
 */
@Service
class RevocacionDeCodigos(
    private val contexto: ContextoComuna,
    private val jdbc: JdbcClient,
    private val sobres: RepositorioDeSobres,
    private val catalogo: CatalogoDeProductos,
) {
    private val json = JsonMapper.builder().build()

    /**
     * Una emisión reciente, con lo que el mesón necesita para reconocerla y decidir qué hacer:
     * nada del paciente, igual que el registro de emisión (sección 7.7).
     */
    data class Reciente(
        val id: String,
        val emitidaEn: Instant,
        val expiraEn: Instant,
        /** Los nombres de los productos, para reconocer la atención. */
        val productos: List<String>,
        val revocadaEn: Instant?,
        /** Por producto: duración indicada, días que cubre lo entregado y cuánto se entregó (ADR-010). */
        val detalle: List<ProductoEmitido> = emptyList(),
        /** Si la emitió el mismo usuario que consulta. Los demás no se identifican. */
        val emitidaPorUsted: Boolean = false,
        /** Si un químico farmacéutico validó la posología en el mesón (HU-32). */
        val validada: Boolean = false,
        val motivoRevocacion: String? = null,
        /**
         * Si el código corto todavía se puede usar. Falso cuando el paciente ya cargó el tratamiento
         * con él, o cuando se revocó. Si lo cargó escaneando el QR, el servidor no lo sabe (ADR-017).
         */
        val codigoCortoDisponible: Boolean = false,
        /** El jti del código de reemplazo, si se corrigió (HU-33). */
        val corregidaPor: String? = null,
        /** El jti del código que esta emisión corrige, si es un reemplazo (HU-33). */
        val reemplazaA: String? = null,
    )

    data class ProductoEmitido(
        val nombre: String,
        val duracionIndicadaDias: Int,
        val coberturaDias: Int,
        val dosisEntregadas: Int,
        /** En la unidad del producto (comprimidos, ml); las emisiones antiguas no lo guardaban. */
        val unidadesEntregadas: Double?,
    )

    sealed interface Resultado {
        data object Revocada : Resultado
        data object NoEncontrada : Resultado
        data object YaRevocada : Resultado
        data object Vencida : Resultado
    }

    /** Las emisiones de la comuna que todavía se pueden canjear o que se revocaron hace poco. */
    fun recientes(comuna: CodigoComuna, consultadoPor: String? = null, ahora: Instant = Instant.now()): List<Reciente> =
        contexto.en(comuna) {
            jdbc.sql(
                """
                SELECT e.id, e.emitida_en, e.expira_en, e.revocada_en, e.motivo_revocacion, e.productos,
                       e.emitida_por, e.validada_en IS NOT NULL AS validada,
                       EXISTS (SELECT 1 FROM sobre s WHERE s.emision = e.id) AS con_sobre,
                       (SELECT c.reemplazo FROM correccion c WHERE c.original = e.id) AS corregida_por,
                       (SELECT c.original FROM correccion c WHERE c.reemplazo = e.id) AS reemplaza_a
                FROM emision e
                WHERE e.expira_en > :ahora ORDER BY e.emitida_en DESC LIMIT 50
                """.trimIndent(),
            )
                .param("ahora", Timestamp.from(ahora))
                .query { rs, _ ->
                    val productos = json.readTree(rs.getString("productos")).toList()
                    Reciente(
                        id = rs.getString("id"),
                        emitidaEn = rs.getTimestamp("emitida_en").toInstant(),
                        expiraEn = rs.getTimestamp("expira_en").toInstant(),
                        productos = productos.map { it.get("gtin").asString() },
                        revocadaEn = rs.getTimestamp("revocada_en")?.toInstant(),
                        detalle = productos.map {
                            ProductoEmitido(
                                nombre = it.get("gtin").asString(),
                                duracionIndicadaDias = it.get("du").asInt(),
                                coberturaDias = it.get("co").asInt(),
                                dosisEntregadas = it.get("e").asInt(),
                                unidadesEntregadas = it.get("u")?.asDouble(),
                            )
                        },
                        emitidaPorUsted = consultadoPor != null && rs.getString("emitida_por") == consultadoPor,
                        validada = rs.getBoolean("validada"),
                        motivoRevocacion = rs.getString("motivo_revocacion"),
                        codigoCortoDisponible = rs.getBoolean("con_sobre"),
                        corregidaPor = rs.getString("corregida_por")?.trim(),
                        reemplazaA = rs.getString("reemplaza_a")?.trim(),
                    )
                }
                .list()
                .map { r ->
                    r.copy(
                        productos = r.productos.map(::nombre),
                        detalle = r.detalle.map { it.copy(nombre = nombre(it.nombre)) },
                    )
                }
        }

    private fun nombre(gtin: String): String = catalogo.buscar(Gtin.de(gtin))?.nombre ?: gtin

    fun revocar(comuna: CodigoComuna, id: String, autor: String, motivo: String, ahora: Instant = Instant.now()): Resultado {
        val limpio = motivo.filterNot { Character.getType(it) == Character.CONTROL.toInt() }.trim()
        if (limpio.length !in 3..200) throw EmisionInvalida("indique el motivo de la revocación, de 3 a 200 caracteres")
        return contexto.en(comuna) {
            val actualizadas = jdbc.sql(
                """
                UPDATE emision SET revocada_en = :ahora, revocada_por = :autor, motivo_revocacion = :motivo
                WHERE id = :id AND revocada_en IS NULL AND expira_en > :ahora
                """.trimIndent(),
            )
                .param("ahora", Timestamp.from(ahora))
                .param("autor", autor)
                .param("motivo", limpio)
                .param("id", id)
                .update()
            if (actualizadas == 1) {
                sobres.destruirDeEmision(id)
                Resultado.Revocada
            } else {
                estadoDe(id, ahora)
            }
        }
    }

    /** Por qué no se pudo revocar. Una emisión de otra comuna no se ve: responde como inexistente. */
    private fun estadoDe(id: String, ahora: Instant): Resultado {
        val fila = jdbc.sql("SELECT revocada_en, expira_en FROM emision WHERE id = :id")
            .param("id", id)
            .query { rs, _ -> rs.getTimestamp("revocada_en") to rs.getTimestamp("expira_en").toInstant() }
            .optional()
            .orElse(null) ?: return Resultado.NoEncontrada
        return when {
            fila.first != null -> Resultado.YaRevocada
            !ahora.isBefore(fila.second) -> Resultado.Vencida
            else -> Resultado.NoEncontrada
        }
    }
}
