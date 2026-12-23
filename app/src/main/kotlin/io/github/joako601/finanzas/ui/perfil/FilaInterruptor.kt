package io.github.joako601.finanzas.ui.perfil

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.joako601.finanzas.core.ui.FilaInterruptor

@Composable
internal fun FilaInterruptor(
    @StringRes titulo: Int,
    @StringRes texto: Int,
    activo: Boolean,
    habilitado: Boolean = true,
    onCambiar: (Boolean) -> Unit,
) = FilaInterruptor(stringResource(titulo), stringResource(texto), activo, habilitado, onCambiar)
