package io.github.joako601.finanzas.nube.red

import io.github.joako601.finanzas.nube.sesion.EstadoSesion
import io.github.joako601.finanzas.nube.sesion.RepositorioSesionFalso
import io.github.joako601.finanzas.nube.sesion.UsuarioSesion
import kotlinx.coroutines.CoroutineDispatcher

/** Backend con sesión iniciada cuya respuesta decide [responder] a partir del método HTTP. */
internal fun clienteDePrueba(despachador: CoroutineDispatcher, responder: (metodo: String) -> ResultadoTransporte) =
    ClienteHttpBackend(
        baseUrl = "http://localhost:8090",
        repositorioSesion = RepositorioSesionFalso(
            estadoInicial = EstadoSesion.Autenticado(UsuarioSesion("u1", "ana@ejemplo.com")),
        ),
        permitirHttpLocal = true,
        transporte = object : TransporteHttp {
            override fun ejecutarGet(urlCompleta: String, tokenBearer: String) = responder("GET")

            override fun ejecutar(metodo: String, urlCompleta: String, tokenBearer: String, cuerpoJson: String?) =
                responder(metodo)
        },
        despachadorIo = despachador,
    )
