package io.github.joako601.finanzas.core.data

import android.content.Context
import io.github.joako601.finanzas.core.data.avisos.RepositorioAvisosRoom
import io.github.joako601.finanzas.core.data.libro.RepositorioLibroRoom
import io.github.joako601.finanzas.core.data.metas.RepositorioMetasRoom
import io.github.joako601.finanzas.core.data.recordatorios.RepositorioRecordatoriosRoom
import io.github.joako601.finanzas.core.data.recurrentes.RepositorioRecurrentesRoom
import io.github.joako601.finanzas.core.data.respaldo.Respaldo
import io.github.joako601.finanzas.core.data.tarjetas.RepositorioTarjetasRoom
import io.github.joako601.finanzas.core.domain.aviso.RepositorioAvisos
import io.github.joako601.finanzas.core.domain.libro.RepositorioLibro
import io.github.joako601.finanzas.core.domain.metas.RepositorioMetas
import io.github.joako601.finanzas.core.domain.recordatorios.RepositorioRecordatorios
import io.github.joako601.finanzas.core.domain.recurrentes.RepositorioRecurrentes
import io.github.joako601.finanzas.core.domain.tarjetas.RepositorioTarjetas

/**
 * Única puerta pública de core:data. La base, los DAO y las entidades son `internal`:
 * los demás módulos solo ven los puertos del dominio y no pueden saltarse los
 * repositorios para escribir SQL por su cuenta. El compilador impone esa regla.
 */
public class Datos private constructor(context: Context, baseDeDatos: FinanzasDatabase) {

    public val repositorioLibro: RepositorioLibro = RepositorioLibroRoom(baseDeDatos)

    /** Comparte la base con el libro: `repositorioLibro.enTransaccion` cubre a ambos. */
    public val repositorioTarjetas: RepositorioTarjetas = RepositorioTarjetasRoom(baseDeDatos.tarjetasDao())

    public val repositorioRecordatorios: RepositorioRecordatorios =
        RepositorioRecordatoriosRoom(baseDeDatos.recordatoriosDao())

    public val repositorioRecurrentes: RepositorioRecurrentes = RepositorioRecurrentesRoom(baseDeDatos.recurrentesDao())

    public val repositorioMetas: RepositorioMetas = RepositorioMetasRoom(baseDeDatos.metasDao())

    /** Movimientos sugeridos por avisos bancarios, pendientes de confirmar. */
    public val repositorioAvisos: RepositorioAvisos = RepositorioAvisosRoom(baseDeDatos.avisosDao())

    /** Respaldo cifrado de toda la base y su restauración (D-018). */
    public val respaldo: Respaldo = Respaldo(context, baseDeDatos)

    public companion object {
        /** Debe crearse una sola vez por proceso (lo hace el contenedor de la app). */
        public fun crear(context: Context): Datos = Datos(context.applicationContext, FinanzasDatabase.crear(context))
    }
}
