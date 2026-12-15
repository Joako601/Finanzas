package io.github.joako601.finanzas.nube.sesion

import com.google.android.gms.tasks.Task
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Implementación real de [RepositorioSesion] respaldada por [FirebaseAuth].
 *
 * Traduce todas las excepciones de Firebase a resultados tipados respetando las reglas
 * OWASP de no enumeración en login y recuperación, y nunca registra correos ni contraseñas.
 */
internal class RepositorioSesionFirebase(
    private val auth: FirebaseAuth,
) : RepositorioSesion {

    private val _estado = MutableStateFlow(auth.currentUser.aEstadoSesion())
    override val estado: StateFlow<EstadoSesion> = _estado.asStateFlow()

    private val escucha = FirebaseAuth.AuthStateListener { instancia ->
        _estado.value = instancia.currentUser.aEstadoSesion()
    }

    init {
        auth.addAuthStateListener(escucha)
    }

    override suspend fun iniciarSesion(correo: String, contrasena: String): ResultadoLogin =
        traducirErrores(::mapearErrorLogin) {
            auth.signInWithEmailAndPassword(correo.trim(), contrasena).esperar()
            ResultadoLogin.Exito
        }

    override suspend fun iniciarSesionConGoogle(idToken: String): ResultadoLogin =
        traducirErrores(::mapearErrorLogin) {
            auth.signInWithCredential(GoogleAuthProvider.getCredential(idToken, null)).esperar()
            ResultadoLogin.Exito
        }

    override suspend fun iniciarSesionConGitHub(actividad: android.app.Activity): ResultadoLogin =
        traducirErrores(::mapearErrorLogin) {
            val proveedor = com.google.firebase.auth.OAuthProvider.newBuilder("github.com").build()
            auth.startActivityForSignInWithProvider(actividad, proveedor).esperar()
            ResultadoLogin.Exito
        }

    override suspend fun registrar(correo: String, contrasena: String): ResultadoRegistro {
        val tarea = auth.createUserWithEmailAndPassword(correo.trim(), contrasena)
        return traducirErrores(::mapearErrorRegistro) {
            try {
                tarea.esperar()
            } catch (e: CancellationException) {
                // Cancelar la espera no cancela la tarea: si la cuenta se crea después, igual se cierra su sesión.
                // Solo si tuvo éxito: si falló, la sesión abierta (si hay) es de otra cuenta y no se toca.
                tarea.addOnSuccessListener { auth.signOut() }
                throw e
            }
            // Firebase inicia sesión automáticamente al crear la cuenta; cerramos sesión para
            // que el flujo vuelva al Login sin dejar una sesión abierta de forma silenciosa.
            auth.signOut()
            ResultadoRegistro.Exito
        }
    }

    override suspend fun enviarRecuperacion(correo: String): ResultadoRecuperacion =
        traducirErrores(::mapearErrorRecuperacion) {
            auth.sendPasswordResetEmail(correo.trim()).esperar()
            ResultadoRecuperacion.Enviado
        }

    override suspend fun cerrarSesion() {
        auth.signOut()
    }

    override suspend fun obtenerTokenId(forzarRefresco: Boolean): ResultadoTokenId = try {
        val usuario = auth.currentUser ?: return ResultadoTokenId.SinSesion
        val token = usuario.getIdToken(forzarRefresco).esperar().token?.takeIf { it.isNotBlank() }
        if (token != null) ResultadoTokenId.Exito(token) else ResultadoTokenId.SinSesion
    } catch (e: CancellationException) {
        throw e
    } catch (e: FirebaseNetworkException) {
        ResultadoTokenId.SinConexion
    } catch (_: Exception) {
        ResultadoTokenId.SinSesion
    }
}

private fun FirebaseUser?.aEstadoSesion(): EstadoSesion =
    if (this == null) {
        EstadoSesion.SinSesion
    } else {
        EstadoSesion.Autenticado(
            UsuarioSesion(
                uid = uid,
                correo = email.orEmpty(),
                nombre = displayName?.takeIf { it.isNotBlank() },
                fotoUrl = photoUrl?.toString(),
                creadaEnMs = metadata?.creationTimestamp,
            ),
        )
    }

/** Espera un [Task] de Play Services sin agregar la dependencia `kotlinx-coroutines-play-services`. */
private suspend fun <T> Task<T>.esperar(): T = suspendCancellableCoroutine { continuacion ->
    addOnCompleteListener { tarea ->
        when {
            tarea.isCanceled -> continuacion.cancel()
            tarea.isSuccessful -> continuacion.resume(tarea.result)
            else -> continuacion.resumeWithException(
                tarea.exception ?: IllegalStateException("La tarea de Firebase falló sin excepción"),
            )
        }
    }
}

/** Corre [accion] y traduce cualquier excepción de Firebase con [mapear]; la cancelación se propaga. */
private inline fun <R> traducirErrores(
    mapear: (codigoError: String?, esRed: Boolean, demasiadosIntentos: Boolean) -> R,
    accion: () -> R,
): R = try {
    accion()
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    mapear(
        (e as? FirebaseAuthException)?.errorCode,
        e is FirebaseNetworkException,
        e is FirebaseTooManyRequestsException,
    )
}

/** Red y demasiados intentos se tratan igual en todos los flujos; null si el error es de otro tipo. */
private fun <R> errorComun(
    codigoError: String?,
    esRed: Boolean,
    demasiadosIntentos: Boolean,
    sinConexion: R,
    demasiados: R,
): R? = when {
    esRed -> sinConexion
    demasiadosIntentos || codigoError == "ERROR_TOO_MANY_REQUESTS" -> demasiados
    else -> null
}

/**
 * Mapeo puro de errores de login (extraído para pruebas en la JVM sin Firebase).
 * Todos los errores de usuario/contraseña convergen en [ResultadoLogin.CredencialesInvalidas].
 */
internal fun mapearErrorLogin(
    codigoError: String?,
    esRed: Boolean,
    demasiadosIntentos: Boolean,
): ResultadoLogin =
    errorComun(codigoError, esRed, demasiadosIntentos, ResultadoLogin.SinConexion, ResultadoLogin.DemasiadosIntentos)
        ?: when (codigoError) {
            in CODIGOS_CREDENCIALES_INVALIDAS -> ResultadoLogin.CredencialesInvalidas
            else -> ResultadoLogin.ErrorInesperado
        }

internal fun mapearErrorRegistro(
    codigoError: String?,
    esRed: Boolean,
    demasiadosIntentos: Boolean = false,
): ResultadoRegistro =
    errorComun(codigoError, esRed, demasiadosIntentos, ResultadoRegistro.SinConexion, ResultadoRegistro.DemasiadosIntentos)
        ?: when (codigoError) {
            "ERROR_EMAIL_ALREADY_IN_USE" -> ResultadoRegistro.CorreoEnUso
            "ERROR_WEAK_PASSWORD" -> ResultadoRegistro.ContrasenaDebil
            "ERROR_INVALID_EMAIL" -> ResultadoRegistro.CorreoInvalido
            else -> ResultadoRegistro.ErrorInesperado
        }

/**
 * Mapeo puro de errores de recuperación. `ERROR_USER_NOT_FOUND` se reporta como
 * [ResultadoRecuperacion.Enviado] para no permitir descubrir qué correos están registrados.
 */
internal fun mapearErrorRecuperacion(
    codigoError: String?,
    esRed: Boolean,
    demasiadosIntentos: Boolean,
): ResultadoRecuperacion =
    errorComun(
        codigoError, esRed, demasiadosIntentos,
        ResultadoRecuperacion.SinConexion, ResultadoRecuperacion.DemasiadosIntentos,
    ) ?: when (codigoError) {
        "ERROR_USER_NOT_FOUND" -> ResultadoRecuperacion.Enviado
        "ERROR_INVALID_EMAIL" -> ResultadoRecuperacion.CorreoInvalido
        else -> ResultadoRecuperacion.ErrorInesperado
    }

private val CODIGOS_CREDENCIALES_INVALIDAS = setOf(
    "ERROR_INVALID_CREDENTIAL",
    "ERROR_WRONG_PASSWORD",
    "ERROR_USER_NOT_FOUND",
    "ERROR_INVALID_EMAIL",
    "ERROR_USER_DISABLED",
)
