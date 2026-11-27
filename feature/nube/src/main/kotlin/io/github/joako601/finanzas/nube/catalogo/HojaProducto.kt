package io.github.joako601.finanzas.nube.catalogo

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import io.github.joako601.finanzas.nube.R
import io.github.joako601.finanzas.nube.componentes.toqueTactil
import kotlinx.coroutines.launch

/** Para qué se abre la hoja. Duplicar parte de otro producto pero guarda uno nuevo. */
internal enum class ModoHoja { NUEVO, EDITAR, DUPLICAR }

/**
 * Formulario de producto con vista previa en vivo: arriba se ve la tarjeta tal como la
 * verá cualquier usuario en el Catálogo. Los errores por campo aparecen después del
 * primer intento de guardar, no mientras se escribe. "Guardar" queda fijo sobre el teclado.
 *
 * [onGuardar] devuelve `null` si salió bien (la hoja se cierra) o el texto del error.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun HojaProducto(
    modo: ModoHoja,
    inicial: BorradorProducto,
    categorias: List<String>,
    periodicidades: List<String>,
    onGuardar: suspend (BorradorProducto) -> Int?,
    onCerrar: () -> Unit,
) {
    var borrador by remember { mutableStateOf(inicial) }
    var intentado by rememberSaveable { mutableStateOf(false) }
    var guardando by remember { mutableStateOf(false) }
    var errorGeneral by remember { mutableStateOf<Int?>(null) }
    val errores = if (intentado) borrador.validar() else emptyMap()
    val alcance = rememberCoroutineScope()
    val estadoHoja = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(onDismissRequest = { if (!guardando) onCerrar() }, sheetState = estadoHoja) {
        Column(Modifier.imePadding()) {
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    stringResource(
                        when (modo) {
                            ModoHoja.NUEVO -> R.string.admin_hoja_nuevo
                            ModoHoja.EDITAR -> R.string.admin_hoja_editar
                            ModoHoja.DUPLICAR -> R.string.admin_hoja_duplicar
                        },
                    ),
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.semantics { heading() },
                )

                Text(
                    stringResource(R.string.admin_vista_previa),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                TarjetaProductoFinanciero(borrador.aProducto())
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Campo(R.string.admin_campo_nombre, borrador.nombre, CampoProducto.NOMBRE, errores) {
                    borrador = borrador.copy(nombre = it)
                }
                Campo(R.string.admin_campo_entidad, borrador.entidad, CampoProducto.ENTIDAD, errores) {
                    borrador = borrador.copy(entidad = it)
                }
                Campo(R.string.admin_campo_categoria, borrador.categoria, CampoProducto.CATEGORIA, errores) {
                    borrador = borrador.copy(categoria = it)
                }
                Sugerencias(categorias, borrador.categoria) { borrador = borrador.copy(categoria = it) }

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Campo(
                        R.string.admin_campo_costo, borrador.costo, CampoProducto.COSTO, errores,
                        teclado = KeyboardType.Number, modifier = Modifier.weight(1f),
                    ) { borrador = borrador.copy(costo = it) }
                    Campo(
                        R.string.admin_campo_tasa, borrador.tasa, CampoProducto.TASA, errores,
                        teclado = KeyboardType.Decimal, modifier = Modifier.weight(1f),
                    ) { borrador = borrador.copy(tasa = it) }
                }
                Campo(R.string.admin_campo_periodicidad, borrador.periodicidad, CampoProducto.PERIODICIDAD, errores) {
                    borrador = borrador.copy(periodicidad = it)
                }
                Sugerencias(periodicidades, borrador.periodicidad) { borrador = borrador.copy(periodicidad = it) }

                Campo(
                    R.string.admin_campo_detalle, borrador.detalle, CampoProducto.DETALLE, errores,
                    unaLinea = false,
                ) { borrador = borrador.copy(detalle = it) }
                Campo(R.string.admin_campo_fuente, borrador.fuente, CampoProducto.FUENTE, errores) {
                    borrador = borrador.copy(fuente = it)
                }
                Campo(
                    R.string.admin_campo_imagen, borrador.imageUrl, CampoProducto.IMAGEN, errores,
                    teclado = KeyboardType.Uri, apoyo = R.string.admin_campo_imagen_apoyo,
                ) { borrador = borrador.copy(imageUrl = it) }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.admin_campo_verificado), style = MaterialTheme.typography.titleMedium)
                        Text(
                            stringResource(R.string.admin_campo_verificado_apoyo),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Switch(checked = borrador.verificado, onCheckedChange = { borrador = borrador.copy(verificado = it) })
                }
                Spacer(Modifier.size(4.dp))
            }

            // Fijo abajo: el error general y Guardar siempre a la vista, también con el teclado abierto.
            Column(
                modifier = Modifier
                    .padding(horizontal = 20.dp)
                    .padding(top = 12.dp, bottom = 16.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val mensaje = errorGeneral ?: R.string.admin_revisa_campos.takeIf { errores.isNotEmpty() }
                if (mensaje != null) {
                    Text(
                        stringResource(mensaje),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    )
                }
                val interaccion = remember { MutableInteractionSource() }
                Button(
                    onClick = {
                        intentado = true
                        errorGeneral = null
                        if (borrador.validar().isEmpty()) {
                            alcance.launch {
                                guardando = true
                                val error = try {
                                    onGuardar(borrador)
                                } finally {
                                    guardando = false
                                }
                                if (error == null) {
                                    estadoHoja.hide()
                                    onCerrar()
                                } else {
                                    errorGeneral = error
                                }
                            }
                        }
                    },
                    enabled = !guardando,
                    interactionSource = interaccion,
                    shape = MaterialTheme.shapes.small,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .toqueTactil(interaccion),
                ) {
                    if (guardando) {
                        CircularProgressIndicator(Modifier.size(18.dp), color = LocalContentColor.current, strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(
                        stringResource(if (guardando) R.string.admin_guardando else R.string.admin_guardar),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }
}

@Composable
private fun Campo(
    etiqueta: Int,
    valor: String,
    campo: CampoProducto,
    errores: Map<CampoProducto, Int>,
    modifier: Modifier = Modifier,
    teclado: KeyboardType = KeyboardType.Text,
    unaLinea: Boolean = true,
    apoyo: Int? = null,
    onCambio: (String) -> Unit,
) {
    val error = errores[campo]
    val maximo = BorradorProducto.maximo(campo)
    OutlinedTextField(
        value = valor,
        onValueChange = { if (it.length <= maximo) onCambio(it) },
        label = { Text(stringResource(etiqueta)) },
        isError = error != null,
        supportingText = when {
            error != null -> { { Text(stringResource(error)) } }
            apoyo != null -> { { Text(stringResource(apoyo)) } }
            !unaLinea -> { { Text("${valor.length} / $maximo") } }
            else -> null
        },
        singleLine = unaLinea,
        minLines = if (unaLinea) 1 else 2,
        keyboardOptions = KeyboardOptions(
            keyboardType = teclado,
            capitalization = if (teclado == KeyboardType.Text) KeyboardCapitalization.Sentences else KeyboardCapitalization.None,
            imeAction = if (unaLinea) ImeAction.Next else ImeAction.Default,
        ),
        shape = MaterialTheme.shapes.small,
        modifier = modifier.fillMaxWidth(),
    )
}

/** Valores que ya existen en el catálogo, para no escribir "Tarjeta de credito" y "Tarjeta de crédito". */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Sugerencias(opciones: List<String>, actual: String, onElegir: (String) -> Unit) {
    if (opciones.isEmpty()) return
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        opciones.forEach { opcion ->
            FilterChip(
                selected = opcion.equals(actual.trim(), ignoreCase = true),
                onClick = { onElegir(opcion) },
                label = { Text(opcion) },
            )
        }
    }
}
