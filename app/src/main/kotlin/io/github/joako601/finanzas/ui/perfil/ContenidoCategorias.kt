package io.github.joako601.finanzas.ui.perfil

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.material3.InputChip
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Icon
import io.github.joako601.finanzas.ui.componentes.HojaFormulario
import androidx.compose.material3.OutlinedTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.ui.res.painterResource
import io.github.joako601.finanzas.core.domain.voz.PalabrasSugeridas
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.joako601.finanzas.R
import io.github.joako601.finanzas.ui.componentes.iconosPorNombre
import io.github.joako601.finanzas.ui.componentes.iconosElegibles
import io.github.joako601.finanzas.ui.componentes.iconoDeCategoria
import io.github.joako601.finanzas.ui.componentes.IconoEnCirculo
import io.github.joako601.finanzas.ui.componentes.Campo
import io.github.joako601.finanzas.core.domain.libro.ErrorCategoria
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import io.github.joako601.finanzas.core.domain.libro.Cuenta
import io.github.joako601.finanzas.core.domain.libro.TipoCuenta
import io.github.joako601.finanzas.ui.componentes.ErrorAlGuardar

/**
 * Categorías de gasto e ingreso: crear, renombrar, elegir ícono, archivar y reactivar.
 * Archivar no borra: los movimientos conservan su categoría y vuelve al reactivarla.
 */
@Composable
internal fun ContenidoCategorias(viewModel: CategoriasViewModel = viewModel(factory = CategoriasViewModel.Fabrica)) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val editor by viewModel.editor.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()
    DisposableEffect(Unit) { onDispose(viewModel::consumirError) }
    ErrorAlGuardar(error)

    listOf(
        Triple(R.string.categorias_gastos, TipoCuenta.GASTO, estado.deGasto),
        Triple(R.string.categorias_ingresos, TipoCuenta.INGRESO, estado.deIngreso),
    ).forEach { (titulo, tipo, lista) ->
        Grupo(titulo, filas = true) {
        lista.forEach { categoria ->
            FilaCategoria(
                categoria = categoria,
                onEditar = { viewModel.abrirEditar(categoria) },
                accion = R.string.archivar,
                onAccion = { viewModel.cambiarArchivada(categoria, archivada = true) },
            )
        }
        TextButton(onClick = { viewModel.abrirNueva(tipo) }, modifier = Modifier.heightIn(min = 48.dp)) {
            Text(stringResource(if (tipo == TipoCuenta.GASTO) R.string.categorias_nueva_gasto else R.string.categorias_nueva_ingreso))
        }
        }
    }

    if (estado.archivadas.isNotEmpty()) {
        Grupo(R.string.categorias_archivadas, filas = true) {
            estado.archivadas.forEach { categoria ->
                FilaCategoria(
                    categoria = categoria,
                    onEditar = null,
                    accion = R.string.cuentas_reactivar,
                    onAccion = { viewModel.cambiarArchivada(categoria, archivada = false) },
                )
            }
        }
    }

    editor?.let { actual ->
        DialogoCategoria(
            editor = actual,
            onCambio = viewModel::editar,
            onAgregarPalabra = viewModel::agregarPalabra,
            onQuitarPalabra = viewModel::quitarPalabra,
            onGuardar = viewModel::guardar,
            onCerrar = viewModel::cerrarEditor,
        )
    }
}

@Composable
private fun FilaCategoria(categoria: Cuenta, onEditar: (() -> Unit)?, @StringRes accion: Int, onAccion: () -> Unit) {
    val etiquetaEditar = stringResource(R.string.categorias_editar)
    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) {
        Row(
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 56.dp)
                .then(if (onEditar != null) Modifier.clickable(onClickLabel = etiquetaEditar, onClick = onEditar) else Modifier),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            IconoEnCirculo(iconoDeCategoria(categoria), tamano = 40.dp)
            Text(categoria.nombre, style = MaterialTheme.typography.titleMedium)
        }
        TextButton(onClick = onAccion) { Text(stringResource(accion)) }
    }
}

@Composable
private fun DialogoCategoria(
    editor: EditorCategoria,
    onCambio: (EditorCategoria.() -> EditorCategoria) -> Unit,
    onAgregarPalabra: (String) -> Unit,
    onQuitarPalabra: (String) -> Unit,
    onGuardar: () -> Unit,
    onCerrar: () -> Unit,
) {
    HojaFormulario(
        titulo = stringResource(
            when {
                editor.editando != null -> R.string.categorias_editar
                editor.tipo == TipoCuenta.GASTO -> R.string.categorias_nueva_gasto
                else -> R.string.categorias_nueva_ingreso
            },
        ),
        textoAccion = stringResource(if (editor.editando != null) R.string.guardar else R.string.crear),
        onAccion = onGuardar,
        onCerrar = onCerrar,
        trabajando = editor.guardando,
    ) {
        Campo(
            valor = editor.nombre,
            onCambio = { texto -> onCambio { copy(nombre = texto.take(Cuenta.LARGO_MAXIMO_NOMBRE)) } },
            etiqueta = stringResource(R.string.categorias_nombre),
            error = when (editor.error) {
                ErrorCategoria.NOMBRE_VACIO -> stringResource(R.string.error_nombre_vacio)
                ErrorCategoria.NOMBRE_REPETIDO -> stringResource(R.string.categorias_error_repetida)
                null -> null
            },
            teclado = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
        )
        Text(stringResource(R.string.categorias_icono), style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            iconosElegibles.forEach { (clave, icono) ->
                val elegido = (editor.icono ?: claveDeIconoPorNombre(editor.editando?.nombre)) == clave
                val nombre = nombreDeIcono(clave)
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .then(if (elegido) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, CircleShape) else Modifier)
                        .selectable(selected = elegido, role = Role.RadioButton) { onCambio { copy(icono = clave) } }
                        .semantics { contentDescription = nombre },
                    contentAlignment = Alignment.Center,
                ) { IconoEnCirculo(icono, tamano = 36.dp) }
            }
        }
        PalabrasDeCategoria(editor, onCambio, onAgregarPalabra, onQuitarPalabra)
        ErrorAlGuardar(editor.errorAlGuardar)
    }
}

/**
 * Palabras con las que el dictado elige esta categoría ("uber" → Transporte). Las del
 * catálogo vienen con sugerencias; el usuario quita las que no quiera y agrega las suyas.
 */
@Composable
private fun PalabrasDeCategoria(
    editor: EditorCategoria,
    onCambio: (EditorCategoria.() -> EditorCategoria) -> Unit,
    onAgregar: (String) -> Unit,
    onQuitar: (String) -> Unit,
) {
    Text(stringResource(R.string.categorias_palabras_titulo), style = MaterialTheme.typography.labelLarge)
    Text(
        stringResource(if (editor.palabras.isEmpty()) R.string.categorias_palabras_ninguna else R.string.categorias_palabras_ayuda),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        editor.palabras.forEach { palabra ->
            val quitar = stringResource(R.string.categorias_palabra_quitar, palabra)
            InputChip(
                selected = false,
                onClick = { onQuitar(palabra) },
                label = { Text(palabra) },
                trailingIcon = { Icon(painterResource(R.drawable.ic_cerrar), contentDescription = null, Modifier.size(18.dp)) },
                modifier = Modifier.semantics { contentDescription = quitar },
            )
        }
    }
    OutlinedTextField(
        value = editor.palabraNueva,
        onValueChange = { texto -> onCambio { copy(palabraNueva = texto.take(30)) } },
        label = { Text(stringResource(R.string.categorias_palabra_nueva)) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { onAgregar(editor.palabraNueva) }),
        trailingIcon = {
            TextButton(onClick = { onAgregar(editor.palabraNueva) }, enabled = editor.palabraNueva.isNotBlank()) {
                Text(stringResource(R.string.categorias_palabra_agregar))
            }
        },
    )
    val sugeridas = PalabrasSugeridas.para(editor.editando?.nombre ?: editor.nombre) - editor.palabras.toSet()
    if (sugeridas.isNotEmpty()) {
        Text(stringResource(R.string.categorias_palabras_sugeridas), style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            sugeridas.forEach { palabra ->
                SuggestionChip(
                    onClick = { onAgregar(palabra) },
                    label = { Text(palabra) },
                    icon = { Icon(painterResource(R.drawable.ic_agregar), contentDescription = null, Modifier.size(18.dp)) },
                )
            }
        }
    }
}

/** TalkBack lee el nombre de la categoría del catálogo que usa ese ícono ("Salud"). */
private fun nombreDeIcono(clave: String): String {
    val recurso = iconosElegibles[clave]
    return iconosPorNombre.entries.firstOrNull { it.value == recurso }?.key ?: clave
}

/** Una categoría del catálogo sin ícono elegido muestra marcado el que ya tiene por nombre. */
private fun claveDeIconoPorNombre(nombre: String?): String? {
    val recurso = iconosPorNombre[nombre] ?: return null
    return iconosElegibles.entries.firstOrNull { it.value == recurso }?.key
}
