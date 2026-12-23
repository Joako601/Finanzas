package io.github.joako601.finanzas.nube

import io.github.joako601.finanzas.nube.catalogo.RepositorioCatalogo
import io.github.joako601.finanzas.nube.catalogo.RepositorioCatalogoFalso
import io.github.joako601.finanzas.nube.divisas.RepositorioDivisas
import io.github.joako601.finanzas.nube.divisas.RepositorioDivisasFalso
import io.github.joako601.finanzas.nube.mercado.FuenteMercado
import io.github.joako601.finanzas.nube.mercado.FuenteMercadoFalsa
import io.github.joako601.finanzas.nube.sesion.RepositorioSesion
import io.github.joako601.finanzas.nube.sesion.RepositorioSesionFalso

/** Datos inventados para recorrer la app sin Firebase ni backend. Solo existe en debug. */
internal object Demo {
    /** Uno solo, para no perder la sesión ni las cuentas creadas al girar la pantalla. */
    val sesion: RepositorioSesion? by lazy {
        RepositorioSesionFalso(cuentasIniciales = mapOf("demo@tecdesoftware.edu.mx" to "Demo1234!"))
    }

    fun catalogo(): RepositorioCatalogo? = RepositorioCatalogoFalso()

    fun divisas(): RepositorioDivisas? = RepositorioDivisasFalso()

    fun mercado(divisas: RepositorioDivisas, catalogo: RepositorioCatalogo): FuenteMercado? = FuenteMercadoFalsa(divisas, catalogo)
}
