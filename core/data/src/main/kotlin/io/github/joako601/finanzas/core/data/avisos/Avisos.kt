package io.github.joako601.finanzas.core.data.avisos

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import io.github.joako601.finanzas.core.domain.aviso.AvisoBancario
import io.github.joako601.finanzas.core.domain.aviso.AvisoPendiente
import io.github.joako601.finanzas.core.domain.aviso.RepositorioAvisos
import io.github.joako601.finanzas.core.domain.dinero.Dinero
import io.github.joako601.finanzas.core.domain.libro.ClaseRegistro
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDateTime

/** Movimiento sugerido por un aviso bancario. La fecha del texto se guarda como ISO-8601. */
@Entity(tableName = "aviso_pendiente", indices = [Index(value = ["clave"], unique = true)])
internal data class AvisoPendienteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val clave: String,
    val paquete: String,
    val clase: String,
    val centavos: Long,
    val detalle: String?,
    val fecha: String?,
    val verificado: Boolean,
    @ColumnInfo(name = "recibido_en") val recibidoMillis: Long,
)

@Dao
internal interface AvisosDao {
    @Query("SELECT * FROM aviso_pendiente ORDER BY recibido_en DESC")
    fun observar(): Flow<List<AvisoPendienteEntity>>

    /** IGNORE: Android puede entregar el mismo aviso otra vez al reconectar el servicio. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertar(aviso: AvisoPendienteEntity)

    @Query("DELETE FROM aviso_pendiente WHERE id = :id")
    suspend fun borrar(id: Long)
}

internal class RepositorioAvisosRoom(private val dao: AvisosDao) : RepositorioAvisos {

    override fun observarPendientes(): Flow<List<AvisoPendiente>> = dao.observar().map { lista ->
        lista.map { e ->
            AvisoPendiente(
                id = e.id,
                paquete = e.paquete,
                aviso = AvisoBancario(
                    clase = ClaseRegistro.valueOf(e.clase),
                    monto = Dinero(e.centavos),
                    detalle = e.detalle,
                    fecha = e.fecha?.let(LocalDateTime::parse),
                    verificado = e.verificado,
                ),
                recibidoMillis = e.recibidoMillis,
            )
        }
    }

    override suspend fun agregar(clave: String, paquete: String, aviso: AvisoBancario, recibidoMillis: Long) {
        dao.insertar(
            AvisoPendienteEntity(
                clave = clave,
                paquete = paquete,
                clase = aviso.clase.name,
                centavos = aviso.monto.centavos,
                detalle = aviso.detalle,
                fecha = aviso.fecha?.toString(),
                verificado = aviso.verificado,
                recibidoMillis = recibidoMillis,
            ),
        )
    }

    override suspend fun quitar(id: Long) = dao.borrar(id)
}
