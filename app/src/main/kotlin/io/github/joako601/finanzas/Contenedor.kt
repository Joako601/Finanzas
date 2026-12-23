package io.github.joako601.finanzas

import io.github.joako601.finanzas.core.domain.libro.TipoCuenta
import kotlinx.coroutines.flow.first
import io.github.joako601.finanzas.core.domain.dinero.Dinero
import kotlinx.coroutines.flow.flowOn
import io.github.joako601.finanzas.ui.perfil.PreferenciasApp
import io.github.joako601.finanzas.ui.hoy
import io.github.joako601.finanzas.ui.diasDesde
import io.github.joako601.finanzas.ui.disponible.calcularLinea
import io.github.joako601.finanzas.ui.disponible.CalculoLinea
import android.content.Context
import android.util.Log
import io.github.joako601.finanzas.core.data.Datos
import io.github.joako601.finanzas.core.domain.aviso.RepositorioAvisos
import io.github.joako601.finanzas.lectura.PreferenciasLectura
import io.github.joako601.finanzas.core.data.respaldo.Respaldo
import io.github.joako601.finanzas.core.domain.libro.Movimiento
import io.github.joako601.finanzas.core.domain.libro.RepositorioLibro
import io.github.joako601.finanzas.core.domain.libro.ServicioLibro
import io.github.joako601.finanzas.core.domain.metas.RepositorioMetas
import io.github.joako601.finanzas.core.domain.metas.ServicioMetas
import io.github.joako601.finanzas.core.domain.recordatorios.RepositorioRecordatorios
import io.github.joako601.finanzas.core.domain.recurrentes.RepositorioRecurrentes
import io.github.joako601.finanzas.core.domain.recurrentes.ServicioRecurrentes
import io.github.joako601.finanzas.core.domain.tarjetas.RepositorioTarjetas
import io.github.joako601.finanzas.core.domain.tarjetas.CalendarioBancario
import io.github.joako601.finanzas.core.domain.tarjetas.ServicioTarjetas
import io.github.joako601.finanzas.core.domain.tarjetas.lineaDe
import io.github.joako601.finanzas.mercado.AjustesInhabiles
import io.github.joako601.finanzas.mercado.DatosPublicos
import io.github.joako601.finanzas.recordatorios.Avisos
import io.github.joako601.finanzas.recordatorios.Programador
import io.github.joako601.finanzas.ui.cuentas.PreferenciaUltimaCuenta
import io.github.joako601.finanzas.ui.cuentas.UltimaCuentaUsada
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import android.app.NotificationManager
import androidx.core.content.edit
import io.github.joako601.finanzas.nube.ContenedorNube
import io.github.joako601.finanzas.ui.escaneo.borrarFotosDelEscaner
import kotlinx.coroutines.async

/** Etiqueta de logcat: `adb logcat -s Finanzas`. */
internal const val ETIQUETA_LOG = "Finanzas"

/**
 * Contenedor de dependencias escrito a mano: el equivalente a un `@Configuration` de
 * Spring con sus `@Bean`, pero sin librería. Cada objeto se crea una sola vez.
 *
 * Por qué todavía no Koin: con pocos objetos, un contenedor manual se lee de un
 * vistazo, no agrega dependencias y un error de cableado falla al compilar (Koin lo
 * detecta en tiempo de ejecución). Se revisa cuando haya varios módulos de funciones (D-007).
 */
class Contenedor(context: Context) {
    private val app: Context = context.applicationContext
    private val datos: Datos = Datos.crear(context)

    private val manejadorErrores = CoroutineExceptionHandler { _, e -> Log.w(ETIQUETA_LOG, "Error en segundo plano", e) }

    /** Corrutinas que viven lo que vive el proceso (no una pantalla). */
    val alcance: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default + manejadorErrores)

    /**
     * Un solo cálculo para todas las pantallas que lo observan. Si falla (disco lleno) se reintenta:
     * sin esto el flujo compartido moría y todas se quedaban con el último valor sin avisar.
     */
    private fun <T> Flow<T>.compartido(nombre: String): Flow<T> = this
        .retryWhen { e, _ ->
            Log.w(ETIQUETA_LOG, "Falló $nombre; se reintenta", e)
            delay(1_000)
            true
        }
        .shareIn(alcance, SharingStarted.WhileSubscribed(5_000), replay = 1)

    /**
     * El historial completo se lee UNA vez y lo comparten todas las pantallas y el
     * programador: antes, cada ViewModel abría su propia consulta en cada cambio.
     */
    val repositorioLibro: RepositorioLibro = object : RepositorioLibro by datos.repositorioLibro {
        private val movimientos = datos.repositorioLibro.observarMovimientos().compartido("la lectura de movimientos")

        override fun observarMovimientos(): Flow<List<Movimiento>> = movimientos
    }
    val repositorioTarjetas: RepositorioTarjetas = datos.repositorioTarjetas
    val servicioLibro: ServicioLibro = ServicioLibro(repositorioLibro, repositorioTarjetas::lineaDe)
    val servicioTarjetas: ServicioTarjetas = ServicioTarjetas(repositorioLibro, repositorioTarjetas)

    val repositorioRecurrentes: RepositorioRecurrentes = datos.repositorioRecurrentes
    val servicioRecurrentes: ServicioRecurrentes = ServicioRecurrentes(servicioLibro, repositorioRecurrentes)

    val repositorioMetas: RepositorioMetas = datos.repositorioMetas
    val servicioMetas: ServicioMetas = ServicioMetas(repositorioMetas)

    val respaldo: Respaldo = datos.respaldo

    val repositorioRecordatorios: RepositorioRecordatorios = datos.repositorioRecordatorios
    val avisos: Avisos = Avisos(context.applicationContext)

    /** Movimientos sugeridos por avisos bancarios y qué apps se leen. */
    val repositorioAvisos: RepositorioAvisos = datos.repositorioAvisos
    val preferenciasLectura: PreferenciasLectura = PreferenciasLectura(context.applicationContext)

    /** Una sola instancia: Inicio la usa al registrar y Cuentas la cambia al crear o archivar. */
    val ultimaCuentaUsada: UltimaCuentaUsada = PreferenciaUltimaCuenta(context.applicationContext)

    /** Días inhábiles y CETES desde Mercado; vacíos sin sesión ni datos. */
    val datosPublicos: StateFlow<DatosPublicos> = fuenteDatosPublicos(context.applicationContext, alcance)
    val ajustesInhabiles: AjustesInhabiles = AjustesInhabiles(context.applicationContext)
    val calendarioBancario: StateFlow<CalendarioBancario> =
        combine(datosPublicos, ajustesInhabiles.ajustes) { d, a -> d.calendario(a) }
            .stateIn(alcance, SharingStarted.Eagerly, CalendarioBancario.NINGUNO)

    private val lineaAlDia: Flow<CalculoLinea> =
        calcularLinea(repositorioLibro, repositorioTarjetas, repositorioRecurrentes, repositorioMetas, diasDesde(::hoy), calendarioBancario)
            .flowOn(Dispatchers.Default)

    /** El disponible real y su línea de tiempo: Inicio, Análisis y Ahorro muestran siempre el mismo. */
    val calculoLinea: Flow<CalculoLinea> = lineaAlDia.compartido("el cálculo del disponible")

    /** Para el widget: [calculoLinea] sin pantallas que lo observen repetiría su último valor, quizá de ayer. `null` sin cuentas. */
    suspend fun disponibleAlDia(): Dinero? =
        lineaAlDia.first().takeIf { c -> c.cuentas.any { it.tipo == TipoCuenta.ACTIVO } }?.linea?.disponible

    val programador: Programador = Programador(
        repositorioLibro,
        repositorioTarjetas,
        repositorioRecurrentes,
        repositorioRecordatorios,
        avisos,
        horas = { PreferenciasApp(app).horasAviso() },
        calendario = { calendarioBancario.value },
    )

    init {
        avisos.crearCanal()
        // Limpieza en frío de temporales huérfanos de respaldo fuera del hilo principal.
        alcance.launch(Dispatchers.IO) {
            try {
                respaldo.limpiarTemporales()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(ETIQUETA_LOG, "No se limpiaron los temporales del respaldo", e)
                // La limpieza se reintentará al crear o restaurar un respaldo.
            }
        }
        // Cada vez que cambian tarjetas, estados de cuenta, movimientos, pagos fijos o días inhábiles, se reprograma.
        // collectLatest + espera de 1 s: una ráfaga de cambios produce una sola ejecución.
        alcance.launch {
            combine(
                repositorioTarjetas.observarTarjetas(),
                repositorioTarjetas.observarEstadosDeCuenta(),
                repositorioLibro.observarMovimientos(),
                repositorioRecurrentes.observarRecurrentes(),
                calendarioBancario,
            ) { _, _, _, _, _ -> }.collectLatest {
                delay(1_000)
                try {
                    programador.ejecutar()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w(ETIQUETA_LOG, "Falló el programador de avisos", e)
                    // Un fallo transitorio no debe matar el observador de recordatorios.
                }
            }
        }
    }

    /**
     * Deja la app como recién instalada: la base, las preferencias de
     * [ArchivosPreferencias.AL_BORRAR], la sesión, lo de Mercado, las imágenes, las fotos de
     * tickets y las notificaciones. La sesión se cierra porque, abierta, Mercado volvería a bajar
     * sus datos al reiniciar. Corre en
     * [alcance] y fuera del hilo principal: si la pantalla se cierra o gira a la mitad, termina igual.
     */
    suspend fun borrarDatosLocales(): Unit = alcance.async {
        respaldo.borrarTodo()
        ArchivosPreferencias.AL_BORRAR.forEach { app.getSharedPreferences(it, Context.MODE_PRIVATE).edit(commit = true) { clear() } }
        ContenedorNube.obtener(app).borrarDatosLocales()
        withContext(Dispatchers.IO) { borrarFotosDelEscaner(app.cacheDir) }
        ajustesInhabiles.recargar()
        preferenciasLectura.recargar()
        app.getSystemService(NotificationManager::class.java).cancelAll()
        // Sin datos no queda nada por avisar: cancela la alarma pendiente.
        programador.ejecutar()
    }.await()

    /**
     * Restaura el respaldo y olvida los ids de cuenta guardados fuera de la base: son de los
     * datos reemplazados y ahora apuntarían a otra cuenta. Corre en [alcance], como
     * [borrarDatosLocales], y con su propia copia de la contraseña porque quien llama borra la suya.
     */
    suspend fun restaurarRespaldo(sobre: ByteArray, contrasena: CharArray) {
        val clave = contrasena.copyOf()
        alcance.async {
            try {
                respaldo.restaurar(sobre, clave)
            } finally {
                clave.fill('\u0000')
            }
            ultimaCuentaUsada.guardar(null)
            preferenciasLectura.olvidarCuentas()
            ajustesInhabiles.olvidar()
        }.await()
    }
}
