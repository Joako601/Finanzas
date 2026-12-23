package io.github.joako601.finanzas.nube

import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource

/** La flecha de regreso de las barras superiores, igual que en las subpantallas de Perfil. */
@Composable
internal fun BotonVolver(onClick: () -> Unit, habilitado: Boolean = true) {
    IconButton(onClick = onClick, enabled = habilitado) {
        Icon(painterResource(R.drawable.ic_volver), contentDescription = stringResource(R.string.nube_volver))
    }
}
