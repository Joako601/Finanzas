package io.github.joako601.finanzas.ui.perfil

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import android.content.ClipData
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.joako601.finanzas.R
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.size
import kotlinx.coroutines.launch

/** Acerca de Kren: cómo se calcula el Disponible real, la privacidad local, la versión y el UID. */
@Composable
internal fun ContenidoAcerca(uid: String? = null) {
    val contexto = LocalContext.current
    val version = remember { contexto.packageManager.getPackageInfo(contexto.packageName, 0).versionName.orEmpty() }
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // El mismo logo del ícono de la app, sobre su fondo.
        Image(
            painter = painterResource(R.drawable.ic_launcher_frente),
            contentDescription = null,
            modifier = Modifier
                .size(88.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(colorResource(R.color.ic_launcher_fondo)),
        )
        Text(
            stringResource(R.string.acerca_version, version),
            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    Grupo(R.string.acerca_disponible_titulo) {
        Text(
            stringResource(R.string.acerca_disponible_formula),
            style = MaterialTheme.typography.titleMedium,
        )
        Text(stringResource(R.string.acerca_disponible_texto), style = MaterialTheme.typography.bodyMedium)
    }
    Grupo(R.string.acerca_privacidad_titulo) {
        Text(stringResource(R.string.acerca_privacidad_texto), style = MaterialTheme.typography.bodyMedium)
    }
    if (!uid.isNullOrBlank()) Grupo(titulo = null) { FilaUid(uid) }
}

/** Identificador de la cuenta para soporte: se puede seleccionar o copiar con un toque. */
@Composable
private fun FilaUid(uid: String) {
    val portapapeles = LocalClipboard.current
    val alcance = rememberCoroutineScope()
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(
                stringResource(R.string.perfil_gafete_uid),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            SelectionContainer {
                Text(
                    uid,
                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        TextButton(
            onClick = { alcance.launch { portapapeles.setClipEntry(ClipEntry(ClipData.newPlainText("UID", uid))) } },
            modifier = Modifier.heightIn(min = 48.dp),
        ) { Text(stringResource(R.string.copiar_uid)) }
    }
}
