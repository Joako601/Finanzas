package io.github.joako601.finanzas.ui.perfil

import io.github.joako601.finanzas.nube.componentes.llegaDelDedo
import io.github.joako601.finanzas.ui.componentes.TextoDiscreto
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import android.content.ClipData
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.material3.InputChip
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Icon
import androidx.annotation.DrawableRes
import io.github.joako601.finanzas.ui.componentes.HojaFormulario
import io.github.joako601.finanzas.nube.componentes.BotonSecundario
import androidx.compose.material3.OutlinedTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.ui.res.painterResource
import io.github.joako601.finanzas.core.domain.voz.PalabrasSugeridas
import android.content.Intent
import android.util.Log
import androidx.activity.compose.LocalActivity
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.joako601.finanzas.ETIQUETA_LOG
import io.github.joako601.finanzas.FinanzasApp
import io.github.joako601.finanzas.core.domain.aviso.LectorAvisos
import io.github.joako601.finanzas.MainActivity
import io.github.joako601.finanzas.R
import io.github.joako601.finanzas.recordatorios.dispararProgramadorAvisos
import io.github.joako601.finanzas.recordatorios.abrirAjustesDeAvisos
import io.github.joako601.finanzas.ui.tarjetas.recordarAvisos
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.stringArrayResource
import io.github.joako601.finanzas.ui.componentes.TarjetaFinanzas
import io.github.joako601.finanzas.ui.tema.EsquemaClaro
import io.github.joako601.finanzas.ui.tema.EsquemaOscuro
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.material3.FilterChip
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
import io.github.joako601.finanzas.core.domain.dinero.Dinero
import io.github.joako601.finanzas.core.domain.libro.Cuenta
import io.github.joako601.finanzas.core.domain.libro.TipoCuenta
import io.github.joako601.finanzas.nube.componentes.BotonPrincipal
import io.github.joako601.finanzas.ui.componentes.enPantalla
import io.github.joako601.finanzas.ui.movimientos.CuentasViewModel
import io.github.joako601.finanzas.ui.tema.TemaFinanzas
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import io.github.joako601.finanzas.ui.componentes.ErrorAlGuardar
import io.github.joako601.finanzas.ui.componentes.Insignia

/** Privacidad y seguridad: modo discreto, pantalla segura, bloqueo y borrar los datos locales. */
@Composable
internal fun ContenidoPrivacidad(onLecturaBancos: () -> Unit = {}) {
    val contexto = LocalContext.current
    val actividad = LocalActivity.current
    val alcance = rememberCoroutineScope()
    val privacidad = remember { PreferenciasPrivacidad(contexto) }
    // El PIN del teléfono puede ponerse o quitarse en Ajustes: se vuelve a leer al regresar.
    var seguro by remember { mutableStateOf(dispositivoSeguro(contexto)) }
    var iniciarOculto by remember { mutableStateOf(privacidad.iniciarOculto) }
    var recientes by remember { mutableStateOf(privacidad.ocultarEnRecientes) }
    var bloqueo by remember { mutableStateOf(privacidad.bloqueo) }
    var confirmarBorrado by remember { mutableStateOf(false) }
    // Sin PIN el bloqueo no protege nada: no deja la pantalla segura trabada.
    fun aplicarSegura() {
        actividad?.window?.let { ventana -> aplicarPantallaSegura(ventana, recientes || (bloqueo && seguro)) }
    }
    val lectura = remember { (contexto.applicationContext as FinanzasApp).contenedor.preferenciasLectura }
    var accesoLectura by remember { mutableStateOf(lectura.accesoConcedido()) }
    LifecycleResumeEffect(Unit) {
        seguro = dispositivoSeguro(contexto)
        accesoLectura = lectura.accesoConcedido()
        aplicarSegura()
        onPauseOrDispose {}
    }
    var borrando by remember { mutableStateOf(false) }
    var errorAlBorrar by remember { mutableStateOf(false) }

    NivelProteccion(listOf(iniciarOculto, recientes || (bloqueo && seguro), bloqueo && seguro).count { it })
    Grupo(R.string.privacidad_grupo_abrir, filas = true) {
    FilaInterruptor(R.string.privacidad_discreto, R.string.privacidad_discreto_texto, iniciarOculto) {
        iniciarOculto = it
        privacidad.iniciarOculto = it
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    FilaInterruptor(R.string.privacidad_recientes, R.string.privacidad_recientes_texto, recientes) {
        recientes = it
        privacidad.ocultarEnRecientes = it
        aplicarSegura()
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    FilaInterruptor(
        titulo = R.string.privacidad_bloqueo,
        texto = if (seguro) R.string.privacidad_bloqueo_texto else R.string.privacidad_bloqueo_sin_pin,
        activo = bloqueo && seguro,
        habilitado = seguro,
    ) {
        bloqueo = it
        privacidad.bloqueo = it
        // Quien lo activa ya está dentro: no se le pide el PIN hasta que salga de la app.
        if (it) MainActivity.desbloqueada = true
        // Con bloqueo, la miniatura de recientes tampoco debe mostrar nada.
        aplicarSegura()
    }
    }
    Grupo(R.string.privacidad_grupo_registro, filas = true) {
        FilaAjuste(
            icono = R.drawable.ic_banco,
            titulo = stringResource(R.string.lectura_bancos_titulo),
            estado = stringResource(if (accesoLectura) R.string.lectura_bancos_insignia_activa else R.string.lectura_bancos_insignia_inactiva),
            colorEstado = if (accesoLectura) TemaFinanzas.colores.ingreso else MaterialTheme.colorScheme.onSurfaceVariant,
            onClick = onLecturaBancos,
            conDivisor = false,
        )
    }
    Grupo(R.string.privacidad_grupo_borrar) {
    Text(
        stringResource(R.string.privacidad_borrar_texto),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    if (errorAlBorrar) Text(stringResource(R.string.privacidad_borrar_error), color = MaterialTheme.colorScheme.error)
    TextButton(
        onClick = { confirmarBorrado = true },
        enabled = !borrando,
        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
    ) { Text(stringResource(R.string.privacidad_borrar)) }
    }

    if (confirmarBorrado) {
        AlertDialog(
            modifier = Modifier.llegaDelDedo(),
            onDismissRequest = { confirmarBorrado = false },
            title = { Text(stringResource(R.string.privacidad_borrar_pregunta)) },
            text = { Text(stringResource(R.string.privacidad_borrar_ayuda)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmarBorrado = false
                        borrando = true
                        errorAlBorrar = false
                        alcance.launch {
                            try {
                                (contexto.applicationContext as FinanzasApp).contenedor.borrarDatosLocales()
                                // Arranca de cero como recién instalada: tarea nueva, sin ViewModels ni
                                // estado guardado (recreate() conservaría filtros, pestaña y montos ocultos).
                                actividad?.let { a ->
                                    a.startActivity(
                                        Intent(a, MainActivity::class.java)
                                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK),
                                    )
                                }
                            } catch (e: CancellationException) {
                                throw e
                            } catch (e: Exception) {
                                Log.w(ETIQUETA_LOG, "No se borraron los datos locales", e)
                                errorAlBorrar = true
                            } finally {
                                borrando = false
                            }
                        }
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) { Text(stringResource(R.string.privacidad_borrar_confirmar)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmarBorrado = false }) { Text(stringResource(R.string.cancelar)) }
            },
        )
    }
}

/**
 * Cuentas y tarjetas: elegir con cuál se abre la captura, archivar las que ya no se usan y
 * reactivar las archivadas. Archivar nunca borra historial.
 */
@Composable
internal fun ContenidoCuentas(viewModel: CuentasViewModel = viewModel(factory = CuentasViewModel.Fabrica)) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val alRegistrar by viewModel.cuentaAlRegistrar.collectAsStateWithLifecycle()
    val error by viewModel.errorCuentas.collectAsStateWithLifecycle()
    DisposableEffect(Unit) { onDispose(viewModel::consumirErrorCuentas) }
    var porArchivar by remember { mutableStateOf<Cuenta?>(null) }
    // Lo que el usuario entiende: saldo en efectivo y débito, deuda (positiva) en una tarjeta.
    fun montoDe(cuenta: Cuenta): Dinero = (estado.saldos[cuenta.id] ?: Dinero.CERO).let { if (cuenta.tipo == TipoCuenta.PASIVO) -it else it }

    Text(
        stringResource(R.string.cuentas_al_registrar),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    ErrorAlGuardar(error)

    Grupo(R.string.cuentas_activas, filas = true) {
    (estado.cuentasDeDinero.map { it.cuenta } + estado.tarjetas).forEach { cuenta ->
        FilaCuenta(
            cuenta = cuenta,
            monto = montoDe(cuenta),
            seleccionada = alRegistrar == cuenta.id,
            onElegir = { viewModel.elegirCuentaAlRegistrar(cuenta.id) },
            accion = R.string.archivar,
            accionHabilitada = viewModel.puedeArchivar(cuenta),
            onAccion = { porArchivar = cuenta },
        )
    }
    }
    if (estado.cuentasDeDinero.size == 1) {
        Text(
            stringResource(R.string.cuentas_ultima_activa),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }

    if (estado.archivadas.isNotEmpty()) {
        Grupo(R.string.cuentas_archivadas, filas = true) {
            estado.archivadas.forEach { (cuenta) ->
                FilaCuenta(
                    cuenta = cuenta,
                    monto = montoDe(cuenta),
                    seleccionada = null,
                    onElegir = {},
                    accion = R.string.cuentas_reactivar,
                    onAccion = { viewModel.cambiarArchivada(cuenta, archivada = false) },
                )
            }
        }
    }

    porArchivar?.let { cuenta ->
        val monto = montoDe(cuenta)
        AlertDialog(
            modifier = Modifier.llegaDelDedo(),
            onDismissRequest = { porArchivar = null },
            title = { Text(stringResource(R.string.archivar_pregunta, cuenta.nombre)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(if (cuenta.tipo == TipoCuenta.PASIVO) R.string.archivar_tarjeta_ayuda else R.string.archivar_cuenta_ayuda))
                    // Un saldo o una deuda que deja de contar cambia el disponible: se dice con su monto.
                    if (!monto.esCero) {
                        TextoDiscreto(
                            stringResource(
                                if (cuenta.tipo == TipoCuenta.PASIVO) R.string.cuentas_aviso_deuda else R.string.cuentas_aviso_saldo,
                                monto.enPantalla(),
                            ),
                            color = TemaFinanzas.colores.aviso,
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.cambiarArchivada(cuenta, archivada = true)
                    porArchivar = null
                }) { Text(stringResource(R.string.archivar)) }
            },
            dismissButton = { TextButton(onClick = { porArchivar = null }) { Text(stringResource(R.string.cancelar)) } },
        )
    }
}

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
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            IconoEnCirculo(iconoDeCategoria(categoria), tamano = 36.dp)
            Text(categoria.nombre, style = MaterialTheme.typography.bodyLarge)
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

/** Tema de la app: el del sistema, claro u oscuro. Se aplica al instante. */
@Composable
internal fun ContenidoApariencia() {
    val contexto = LocalContext.current
    val preferencias = remember { PreferenciasApp(contexto) }
    val tema by PreferenciasApp.tema.collectAsStateWithLifecycle()
    Column {
        TituloGrupo(R.string.apariencia_tema)
        Row(
            Modifier
                .height(IntrinsicSize.Min)
                .selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ModoTema.entries.forEach { modo -> OpcionTema(modo, elegido = modo == tema) { preferencias.tema = modo } }
        }
    }
    Text(
        stringResource(R.string.apariencia_ayuda),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/** Activar los avisos y elegir a qué hora llegan; al cambiar la hora se reprograma la alarma. */
@Composable
internal fun ContenidoAvisos() {
    val contexto = LocalContext.current
    val avisos = recordarAvisos()
    val preferencias = remember { PreferenciasApp(contexto) }
    var horaDia by remember { mutableIntStateOf(preferencias.horaDia) }
    var horaNoche by remember { mutableIntStateOf(preferencias.horaNoche) }

    Grupo(titulo = null) {
    Text(
        stringResource(if (avisos.activos) R.string.avisos_estado_activos else R.string.avisos_estado_inactivos),
        style = MaterialTheme.typography.bodyMedium,
    )
    if (avisos.activos) {
        TextButton(onClick = { abrirAjustesDeAvisos(contexto) }, modifier = Modifier.heightIn(min = 48.dp)) {
            Text(stringResource(R.string.perfil_abrir_ajustes_avisos))
        }
    } else {
        BotonPrincipal(
            texto = stringResource(if (avisos.abreAjustes) R.string.activar_avisos_abrir_ajustes else R.string.activar_avisos_boton),
            onClick = avisos.activar,
        )
    }
    }
    Grupo(R.string.avisos_hora_dia) {
        Text(stringResource(R.string.avisos_hora_dia_ayuda), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        SelectorHora(HORAS_DIA, horaDia) {
            horaDia = it
            preferencias.horaDia = it
            dispararProgramadorAvisos(contexto)
        }
    }
    Grupo(R.string.avisos_hora_noche) {
        Text(stringResource(R.string.avisos_hora_noche_ayuda), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        SelectorHora(HORAS_NOCHE, horaNoche) {
            horaNoche = it
            preferencias.horaNoche = it
            dispararProgramadorAvisos(contexto)
        }
    }

}

/**
 * Apartado de Privacidad: leer los avisos de los bancos. Estado del acceso (se concede en los
 * ajustes de Android), qué guarda Kren y qué apps se leen. Nu siempre; las demás que han
 * avisado se pueden activar, sin verificar.
 */
@Composable
internal fun ContenidoLecturaBancos() {
    val contexto = LocalContext.current
    val lectura = remember { (contexto.applicationContext as FinanzasApp).contenedor.preferenciasLectura }
    var concedido by remember { mutableStateOf(lectura.accesoConcedido()) }
    LifecycleResumeEffect(Unit) {
        concedido = lectura.accesoConcedido()
        onPauseOrDispose { }
    }
    val apps by lectura.apps.collectAsStateWithLifecycle()

    Grupo(titulo = null) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconoEnCirculo(R.drawable.ic_banco, tamano = 48.dp)
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.lectura_bancos_encabezado), style = MaterialTheme.typography.titleMedium)
            Text(
                stringResource(if (concedido) R.string.lectura_bancos_activa else R.string.lectura_bancos_sin_acceso),
                style = MaterialTheme.typography.bodySmall,
                color = if (concedido) TemaFinanzas.colores.ingreso else TemaFinanzas.colores.aviso,
            )
        }
    }
    Text(
        stringResource(R.string.lectura_bancos_explicacion),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    if (concedido) {
        BotonSecundario(texto = stringResource(R.string.lectura_bancos_quitar_acceso), onClick = { contexto.startActivity(lectura.intentAcceso()) })
    } else {
        BotonPrincipal(texto = stringResource(R.string.lectura_bancos_dar_acceso), onClick = { contexto.startActivity(lectura.intentAcceso()) })
    }
    }
    Grupo(R.string.lectura_bancos_que_guarda) {
        PuntoLectura(R.drawable.ic_candado, R.string.lectura_bancos_punto_datos)
        PuntoLectura(R.drawable.ic_ojo_tachado, R.string.lectura_bancos_punto_texto)
        PuntoLectura(R.drawable.ic_escribir, R.string.lectura_bancos_punto_confirmar)
    }
    Grupo(R.string.lectura_bancos_apps) {
    Text(
        stringResource(R.string.lectura_bancos_apps_ayuda),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    apps.forEach { app ->
        if (app.paquete == LectorAvisos.PAQUETE_NU) {
            // Nu siempre se lee: en lugar de interruptor, la insignia de verificado.
            Row(Modifier.fillMaxWidth().heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(app.nombre, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                Insignia(stringResource(R.string.lectura_bancos_verificado), TemaFinanzas.colores.ingreso)
            }
        } else {
            FilaInterruptor(
                titulo = app.nombre,
                texto = stringResource(R.string.lectura_bancos_sin_verificar),
                activo = app.leida,
                onCambiar = { lectura.cambiarLectura(app.paquete, it) },
            )
        }
    }
    if (apps.size == 1) {
        Text(
            stringResource(R.string.lectura_bancos_sin_apps),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    }
}

@Composable
private fun PuntoLectura(@DrawableRes icono: Int, @StringRes texto: Int) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(painterResource(icono), contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(12.dp))
        Text(stringResource(texto), style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun SelectorHora(opciones: List<Int>, elegida: Int, onElegir: (Int) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        opciones.forEach { hora ->
            FilterChip(
                selected = hora == elegida,
                onClick = { onElegir(hora) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                ),
                label = { Text(stringResource(R.string.avisos_hora, hora), style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum")) },
            )
        }
    }
}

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

/** Cuántas de las tres protecciones están puestas: una barra de tres tramos en tinta. */
@Composable
private fun NivelProteccion(activas: Int) {
    TarjetaFinanzas(Modifier.fillMaxWidth()) {
        Column(
            Modifier
                .padding(20.dp)
                .semantics(mergeDescendants = true) { },
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconoEnCirculo(
                    R.drawable.ic_candado,
                    tamano = 44.dp,
                    fondo = MaterialTheme.colorScheme.primary,
                    tinte = MaterialTheme.colorScheme.onPrimary,
                )
                Spacer(Modifier.width(14.dp))
                Column {
                    Text(stringArrayResource(R.array.privacidad_niveles)[activas], style = MaterialTheme.typography.titleMedium)
                    Text(
                        stringResource(R.string.privacidad_nivel_cuenta, activas),
                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                repeat(3) { tramo ->
                    Box(
                        Modifier
                            .weight(1f)
                            .height(6.dp)
                            .clip(CircleShape)
                            .background(if (tramo < activas) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant),
                    )
                }
            }
        }
    }
}

/** Una opción de tema con su miniatura: así se ve Kren en claro, en oscuro o partida (Sistema). */
@Composable
private fun RowScope.OpcionTema(modo: ModoTema, elegido: Boolean, onElegir: () -> Unit) {
    val muestra = if (modo == ModoTema.OSCURO) EsquemaOscuro else EsquemaClaro
    val fondo = if (modo == ModoTema.SISTEMA) {
        val claro = EsquemaClaro.background
        val oscuro = EsquemaOscuro.background
        Brush.linearGradient(0f to claro, 0.5f to claro, 0.5f to oscuro, 1f to oscuro)
    } else {
        SolidColor(muestra.background)
    }
    val forma = MaterialTheme.shapes.large
    val formaMuestra = RoundedCornerShape(14.dp)
    Column(
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .clip(forma)
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
            .border(
                width = if (elegido) 2.dp else 1.dp,
                color = if (elegido) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                shape = forma,
            )
            .selectable(selected = elegido, role = Role.RadioButton, onClick = onElegir)
            .padding(horizontal = 8.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(
            Modifier
                .size(width = 64.dp, height = 104.dp)
                .clip(formaMuestra)
                .background(fondo)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, formaMuestra)
                .padding(horizontal = 7.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Box(Modifier.fillMaxWidth(0.6f).height(8.dp).clip(CircleShape).background(muestra.onBackground))
            Box(Modifier.fillMaxWidth().height(30.dp).clip(RoundedCornerShape(7.dp)).background(muestra.surfaceContainerLowest))
            repeat(2) {
                Box(Modifier.fillMaxWidth().height(14.dp).clip(RoundedCornerShape(5.dp)).background(muestra.surfaceContainerLowest))
            }
        }
        Text(
            stringResource(
                when (modo) {
                    ModoTema.SISTEMA -> R.string.apariencia_sistema
                    ModoTema.CLARO -> R.string.apariencia_claro
                    ModoTema.OSCURO -> R.string.apariencia_oscuro
                },
            ),
            style = MaterialTheme.typography.labelLarge,
        )
        RadioButton(selected = elegido, onClick = null)
    }
}

@Composable
private fun FilaInterruptor(
    @StringRes titulo: Int,
    @StringRes texto: Int,
    activo: Boolean,
    habilitado: Boolean = true,
    onCambiar: (Boolean) -> Unit,
) = FilaInterruptor(stringResource(titulo), stringResource(texto), activo, habilitado, onCambiar)

/** Toda la fila es el interruptor (≥ 56 dp), como en Ajustes de Android. */
@Composable
private fun FilaInterruptor(
    titulo: String,
    texto: String,
    activo: Boolean,
    habilitado: Boolean = true,
    onCambiar: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .toggleable(value = activo, enabled = habilitado, role = Role.Switch, onValueChange = onCambiar)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(titulo, style = MaterialTheme.typography.bodyLarge)
            Text(
                texto,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.width(12.dp))
        Switch(checked = activo, onCheckedChange = null, enabled = habilitado)
    }
}

/**
 * Una cuenta con su saldo. Con [seleccionada] no nula, tocarla la elige para registrar
 * (radio); la acción de la derecha archiva o reactiva.
 */
@Composable
private fun FilaCuenta(
    cuenta: Cuenta,
    monto: Dinero,
    seleccionada: Boolean?,
    onElegir: () -> Unit,
    @StringRes accion: Int,
    onAccion: () -> Unit,
    accionHabilitada: Boolean = true,
) {
    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) {
        Row(
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 56.dp)
                .then(
                    if (seleccionada != null) Modifier.selectable(selected = seleccionada, role = Role.RadioButton, onClick = onElegir) else Modifier,
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (seleccionada != null) RadioButton(selected = seleccionada, onClick = null)
            Column(Modifier.padding(start = if (seleccionada != null) 8.dp else 0.dp)) {
                Text(cuenta.nombre, style = MaterialTheme.typography.bodyLarge)
                TextoDiscreto(
                    monto.enPantalla(),
                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        TextButton(onClick = onAccion, enabled = accionHabilitada) { Text(stringResource(accion)) }
    }
}
