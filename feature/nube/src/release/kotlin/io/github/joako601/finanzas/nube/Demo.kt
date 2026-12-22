package io.github.joako601.finanzas.nube

import io.github.joako601.finanzas.nube.catalogo.RepositorioCatalogo
import io.github.joako601.finanzas.nube.divisas.RepositorioDivisas
import io.github.joako601.finanzas.nube.mercado.FuenteMercado
import io.github.joako601.finanzas.nube.sesion.RepositorioSesion

/** En release no hay datos inventados: los de debug no llegan al APK. */
internal object Demo {
    val sesion: RepositorioSesion? = null

    fun catalogo(): RepositorioCatalogo? = null

    fun divisas(): RepositorioDivisas? = null

    @Suppress("UNUSED_PARAMETER")
    fun mercado(divisas: RepositorioDivisas, catalogo: RepositorioCatalogo): FuenteMercado? = null
}
