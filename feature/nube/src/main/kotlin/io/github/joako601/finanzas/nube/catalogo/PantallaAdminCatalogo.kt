package io.github.joako601.finanzas.nube.catalogo

import io.github.joako601.finanzas.nube.componentes.llegaDelDedo
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.joako601.finanzas.nube.R
import io.github.joako601.finanzas.nube.componentes.CargandoKren
import io.github.joako601.finanzas.nube.componentes.toqueTactil
import io.github.joako601.finanzas.nube.mercado.TextoSecundario
import io.github.joako601.finanzas.nube.mercado.coincideBusqueda
import io.github.joako601.finanzas.nube.mercado.tnum
import kotlinx.coroutines.launch

/** Hoja abierta: modo, producto de partida (para editar) y borrador inicial. */
private data class HojaAbierta(val modo: ModoHoja, val producto: ProductoFinanciero?, val inicial: BorradorProducto)

/**
 * Administración del catálogo (solo ADMIN). Arriba van los productos **por revisar** (sin
 * verificar: no entran al comparador) con un botón para verificarlos en un toque; abajo los
 * verificados. Cada fila abre la edición al tocarla y tiene un menú con Duplicar, cambiar
 * verificado y Eliminar. Tras cada cambio se llama a [onCambio] para recargar el Catálogo.
 */
@Composable
internal fun PantallaAdminCatalogo(
    productos: List<ProductoFinanciero>,
    repositorio: RepositorioAdminCatalogo,
    margenInferior: Dp,
    onCambio: suspend () -> Unit,
    onCerrar: () -> Unit,
) {
    BackHandler(onBack = onCerrar)
    val recursos = LocalResources.current
    val alcance = rememberCoroutineScope()
    val avisos = remember { SnackbarHostState() }
    var busqueda by rememberSaveable { mutableStateOf("") }
    var hoja by remember { mutableStateOf<HojaAbierta?>(null) }
    var porEliminar by remember { mutableStateOf<ProductoFinanciero?>(null) }
    var ocupado by remember { mutableStateOf<Long?>(null) }

    val visibles = remember(productos, busqueda) {
        productos.filter { coincideBusqueda(it.nombre, busqueda) || coincideBusqueda(it.entidad, busqueda) }
            .sortedBy { it.nombre.lowercase() }
    }
    val (porRevisar, verificados) = remember(visibles) { visibles.partition { !it.verificado } }
    val categorias = remember(productos) { productos.map { it.categoria }.distinct().sorted() }
    val periodicidades = remember(productos) { productos.map { it.periodicidad }.distinct().sorted() }

    // Ejecuta un cambio, recarga el catálogo y avisa. Devuelve el texto de error o null.
    suspend fun aplicar(exito: Int, accion: suspend () -> ResultadoAdmin): Int? {
        val error = mensajeDeError(accion())
        if (error == null) {
            onCambio()
            alcance.launch { avisos.showSnackbar(recursos.getString(exito)) }
        }
        return error
    }

    fun abrir(modo: ModoHoja, producto: ProductoFinanciero?) {
        val inicial = when (modo) {
            ModoHoja.NUEVO -> BorradorProducto()
            ModoHoja.EDITAR -> BorradorProducto.desde(producto!!)
            ModoHoja.DUPLICAR -> BorradorProducto.desde(producto!!).let {
                it.copy(nombre = recursos.getString(R.string.admin_copia_de, it.nombre), verificado = false)
            }
        }
        hoja = HojaAbierta(modo, producto, inicial)
    }

    fun cambiarVerificado(producto: ProductoFinanciero, verificado: Boolean) {
        alcance.launch {
            ocupado = producto.id
            try {
                val error = aplicar(if (verificado) R.string.admin_verificado_ok else R.string.admin_sin_verificar_ok) {
                    repositorio.cambiarVerificado(producto, verificado)
                }
                if (error != null) avisos.showSnackbar(recursos.getString(error))
            } finally {
                ocupado = null
            }
        }
    }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .imePadding(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = margenInferior + 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "encabezado") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onCerrar, modifier = Modifier.size(48.dp)) {
                        Icon(painterResource(R.drawable.ic_volver), contentDescription = stringResource(R.string.admin_volver))
                    }
                    Spacer(Modifier.width(4.dp))
                    Column {
                        Text(
                            stringResource(R.string.admin_titulo),
                            style = MaterialTheme.typography.headlineSmall,
                            modifier = Modifier.semantics { heading() },
                        )
                        Text(
                            stringResource(R.string.admin_resumen, productos.size, productos.count { !it.verificado }),
                            style = MaterialTheme.typography.bodySmall.tnum(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            item(key = "nuevo") {
                val interaccion = remember { MutableInteractionSource() }
                Button(
                    onClick = { abrir(ModoHoja.NUEVO, null) },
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
                    Icon(painterResource(R.drawable.ic_agregar), contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.admin_nuevo), style = MaterialTheme.typography.labelLarge)
                }
            }
            item(key = "buscar") {
                OutlinedTextField(
                    value = busqueda,
                    onValueChange = { if (it.length <= 60) busqueda = it },
                    label = { Text(stringResource(R.string.admin_buscar)) },
                    leadingIcon = { Icon(painterResource(R.drawable.ic_buscar), contentDescription = null) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (porRevisar.isNotEmpty()) {
                item(key = "titulo-revisar") {
                    Encabezado(stringResource(R.string.admin_por_revisar, porRevisar.size), stringResource(R.string.admin_por_revisar_apoyo))
                }
                items(porRevisar, key = { "r${it.id}" }) { p ->
                    FilaAdmin(
                        producto = p,
                        ocupado = ocupado == p.id,
                        onEditar = { abrir(ModoHoja.EDITAR, p) },
                        onDuplicar = { abrir(ModoHoja.DUPLICAR, p) },
                        onVerificado = { cambiarVerificado(p, it) },
                        onEliminar = { porEliminar = p },
                    )
                }
            }
            if (verificados.isNotEmpty()) {
                item(key = "titulo-verificados") {
                    Encabezado(stringResource(R.string.admin_verificados, verificados.size), null)
                }
                items(verificados, key = { "v${it.id}" }) { p ->
                    FilaAdmin(
                        producto = p,
                        ocupado = ocupado == p.id,
                        onEditar = { abrir(ModoHoja.EDITAR, p) },
                        onDuplicar = { abrir(ModoHoja.DUPLICAR, p) },
                        onVerificado = { cambiarVerificado(p, it) },
                        onEliminar = { porEliminar = p },
                    )
                }
            }
            if (visibles.isEmpty()) {
                item(key = "vacio") { TextoSecundario(stringResource(R.string.mercado_sin_resultados)) }
            }
        }
        SnackbarHost(
            avisos,
            Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = margenInferior),
        )
    }

    hoja?.let { abierta ->
        HojaProducto(
            modo = abierta.modo,
            inicial = abierta.inicial,
            categorias = categorias,
            periodicidades = periodicidades,
            onGuardar = { borrador ->
                when (abierta.modo) {
                    ModoHoja.EDITAR -> aplicar(R.string.admin_guardado_ok) { repositorio.actualizar(abierta.producto!!.id, borrador) }
                    ModoHoja.NUEVO, ModoHoja.DUPLICAR -> aplicar(R.string.admin_creado_ok) { repositorio.crear(borrador) }
                }
            },
            onCerrar = { hoja = null },
        )
    }

    porEliminar?.let { producto ->
        DialogoEliminarProducto(
            producto = producto,
            onEliminar = { aplicar(R.string.admin_eliminado_ok) { repositorio.eliminar(producto.id) } },
            onCerrar = { error ->
                porEliminar = null
                if (error != null) alcance.launch { avisos.showSnackbar(recursos.getString(error)) }
            },
        )
    }
}

/**
 * Confirma el borrado lógico. Mientras borra no se puede cerrar; al terminar llama a
 * [onCerrar] con el texto de error, o `null` si salió bien.
 */
@Composable
private fun DialogoEliminarProducto(
    producto: ProductoFinanciero,
    onEliminar: suspend () -> Int?,
    onCerrar: (error: Int?) -> Unit,
) {
    val alcance = rememberCoroutineScope()
    var eliminando by remember { mutableStateOf(false) }
    AlertDialog(
        modifier = Modifier.llegaDelDedo(),
        onDismissRequest = { if (!eliminando) onCerrar(null) },
        title = { Text(stringResource(R.string.admin_eliminar_titulo, producto.nombre)) },
        text = { Text(stringResource(R.string.admin_eliminar_texto)) },
        confirmButton = {
            TextButton(
                enabled = !eliminando,
                onClick = {
                    alcance.launch {
                        eliminando = true
                        val error = try {
                            onEliminar()
                        } finally {
                            eliminando = false
                        }
                        onCerrar(error)
                    }
                },
            ) {
                Text(stringResource(R.string.admin_eliminar), color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            TextButton(enabled = !eliminando, onClick = { onCerrar(null) }) {
                Text(stringResource(R.string.admin_cancelar))
            }
        },
    )
}

@Composable
private fun Encabezado(titulo: String, apoyo: String?) {
    Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(titulo, style = MaterialTheme.typography.titleMedium.tnum(), modifier = Modifier.semantics { heading() })
        if (apoyo != null) TextoSecundario(apoyo)
    }
}

@Composable
private fun FilaAdmin(
    producto: ProductoFinanciero,
    ocupado: Boolean,
    onEditar: () -> Unit,
    onDuplicar: () -> Unit,
    onVerificado: (Boolean) -> Unit,
    onEliminar: () -> Unit,
) {
    var menu by remember { mutableStateOf(false) }
    val costo = remember(producto.costoReferenciaPesos, producto.periodicidad) {
        formatearCostoReferencia(producto.costoReferenciaPesos, producto.periodicidad)
    }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = !ocupado, onClickLabel = stringResource(R.string.admin_editar), onClick = onEditar),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    producto.nombre,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    "${producto.entidad} · $costo",
                    style = MaterialTheme.typography.bodySmall.tnum(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            when {
                ocupado -> CargandoKren(Modifier.padding(horizontal = 12.dp), tamano = 24.dp)
                !producto.verificado -> TextButton(
                    onClick = { onVerificado(true) },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(
                        stringResource(R.string.admin_verificar),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    )
                }
            }
            Box {
                IconButton(onClick = { menu = true }, enabled = !ocupado, modifier = Modifier.size(48.dp)) {
                    Icon(
                        painterResource(R.drawable.ic_mas_opciones),
                        contentDescription = stringResource(R.string.admin_opciones, producto.nombre),
                    )
                }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(text = { Text(stringResource(R.string.admin_editar)) }, onClick = { menu = false; onEditar() })
                    DropdownMenuItem(text = { Text(stringResource(R.string.admin_duplicar)) }, onClick = { menu = false; onDuplicar() })
                    DropdownMenuItem(
                        text = {
                            Text(stringResource(if (producto.verificado) R.string.admin_quitar_verificado else R.string.admin_verificar))
                        },
                        onClick = { menu = false; onVerificado(!producto.verificado) },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.admin_eliminar), color = MaterialTheme.colorScheme.error) },
                        onClick = { menu = false; onEliminar() },
                    )
                }
            }
        }
    }
}

private fun mensajeDeError(resultado: ResultadoAdmin): Int? = when (resultado) {
    ResultadoAdmin.Exito -> null
    ResultadoAdmin.Invalido -> R.string.admin_error_invalido
    ResultadoAdmin.SinPermiso -> R.string.admin_error_sin_permiso
    ResultadoAdmin.NoExiste -> R.string.admin_error_no_existe
    ResultadoAdmin.SinConexion -> R.string.admin_error_sin_conexion
    ResultadoAdmin.SesionExpirada -> R.string.admin_error_sesion
    ResultadoAdmin.ErrorServidor -> R.string.admin_error_servidor
}
