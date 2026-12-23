package io.github.joako601.finanzas.nube.registro

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.tooling.preview.Preview
import io.github.joako601.finanzas.nube.sesion.RepositorioSesionFalso

@Preview(showBackground = true)
@Composable
private fun PreviewPantallaRegistro() {
    MaterialTheme {
        PantallaRegistro(
            repositorioSesion = RepositorioSesionFalso(),
            onIrALogin = {},
        )
    }
}
