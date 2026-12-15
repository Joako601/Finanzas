package io.github.joako601.finanzas.core.domain.aviso

import kotlinx.coroutines.flow.Flow

/** Un aviso leído que espera a que el usuario lo confirme o lo descarte. */
public data class AvisoPendiente(
    val id: Long,
    /** Paquete de la app que avisó; la pantalla muestra su nombre. */
    val paquete: String,
    val aviso: AvisoBancario,
    /** Hora del aviso, en milisegundos: la fecha si el texto no trae una. */
    val recibidoMillis: Long,
)

/**
 * Movimientos sugeridos por avisos bancarios. Solo viven en el teléfono: no se guarda el
 * texto del aviso, solo lo que se sacó de él, y nada llega al libro sin confirmar.
 */
public interface RepositorioAvisos {
    public fun observarPendientes(): Flow<List<AvisoPendiente>>

    /** [clave] identifica el aviso (clave de Android + hora): uno repetido no se agrega dos veces. */
    public suspend fun agregar(clave: String, paquete: String, aviso: AvisoBancario, recibidoMillis: Long)

    /** Se llama al guardarlo en el libro o al descartarlo. */
    public suspend fun quitar(id: Long)
}
