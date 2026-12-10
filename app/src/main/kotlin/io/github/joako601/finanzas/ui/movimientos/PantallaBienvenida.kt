package io.github.joako601.finanzas.ui.movimientos

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.ui.res.painterResource
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.clearAndSetSemantics
import kotlinx.coroutines.delay
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import io.github.joako601.finanzas.R
import io.github.joako601.finanzas.nube.componentes.CargandoKren
import io.github.joako601.finanzas.core.domain.dinero.Dinero
import io.github.joako601.finanzas.core.domain.disponible.LineaDeTiempo
import io.github.joako601.finanzas.core.domain.libro.ClaseRegistro
import io.github.joako601.finanzas.ui.componentes.BotonPrincipal
import io.github.joako601.finanzas.ui.componentes.BotonSecundario
import io.github.joako601.finanzas.ui.componentes.TarjetaFinanzas
import io.github.joako601.finanzas.ui.componentes.enPantalla
import io.github.joako601.finanzas.nube.componentes.rememberAnimacionesDesactivadas
import io.github.joako601.finanzas.ui.disponible.ResumenDisponible
import io.github.joako601.finanzas.ui.recurrentes.Frecuencia
import io.github.joako601.finanzas.ui.tema.TemaFinanzas

/** Un pago o ingreso fijo que se agrega en un toque: abre la hoja con nombre y frecuencia puestos. */
enum class SugerenciaFijo(@StringRes val nombre: Int, val clase: ClaseRegistro, val frecuencia: Frecuencia) {
    QUINCENA(R.string.sugerencia_quincena, ClaseRegistro.INGRESO, Frecuencia.QUINCENAL),
    RENTA(R.string.sugerencia_renta, ClaseRegistro.GASTO, Frecuencia.MENSUAL),
    CFE(R.string.sugerencia_cfe, ClaseRegistro.GASTO, Frecuencia.BIMESTRAL),
    INTERNET(R.string.sugerencia_internet, ClaseRegistro.GASTO, Frecuencia.MENSUAL),
}

/**
 * Una fila de lo ya configurado: un fijo entra (+) o sale (−); un saldo va sin signo y una
 * deuda de tarjeta, sin signo y [apagado] (regla de montos de la guía).
 */
class RenglonBienvenida(val nombre: String, val monto: Dinero, val clase: ClaseRegistro? = null, val apagado: Boolean = false)

internal const val PASOS_BIENVENIDA = 4

/** Lo que cada paso de la bienvenida abre: las mismas hojas y diálogos de siempre. */
class AccionesBienvenida(
    val saldoEfectivo: (() -> Unit)?,
    val agregarDebito: () -> Unit,
    val agregarFijo: (SugerenciaFijo?) -> Unit,
    val agregarTarjeta: () -> Unit,
    val anterior: () -> Unit,
    val siguiente: () -> Unit,
    val saltar: () -> Unit,
)

/**
 * Bienvenida del Día 1 a pantalla completa, en cuatro pasos: dinero de hoy, pagos e ingresos
 * fijos, tarjetas y las cuentas que Kren hace en el monto. Arriba siempre está el Disponible real, que cambia cada vez que se guarda
 * algo en las hojas de cada paso. No guarda nada por sí misma. "Saltar" siempre está a la
 * vista y Atrás regresa un paso (en el primero, salta).
 *
 * @param renglones lo ya configurado en el paso actual.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PantallaBienvenida(
    paso: Int,
    linea: LineaDeTiempo?,
    renglones: List<RenglonBienvenida>,
    sugerencias: List<SugerenciaFijo>,
    acciones: AccionesBienvenida,
) {
    val sinAnimaciones = rememberAnimacionesDesactivadas()
    Dialog(
        // Atrás: un paso hacia atrás; en el primero equivale a "Saltar".
        onDismissRequest = acciones.anterior,
        properties = DialogProperties(
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Box(Modifier.fillMaxSize().systemBarsPadding(), contentAlignment = Alignment.TopCenter) {
                Column(Modifier.widthIn(max = 480.dp).fillMaxWidth()) {
                    Row(
                        Modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp, top = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        // Atrás a la vista, no solo con el gesto; en el primer paso el hueco deja el texto en su lugar.
                        if (paso > 1) {
                            IconButton(onClick = acciones.anterior) {
                                Icon(painterResource(R.drawable.ic_volver), contentDescription = stringResource(R.string.bienvenida_anterior))
                            }
                        } else {
                            Spacer(Modifier.size(48.dp))
                        }
                        Text(
                            stringResource(R.string.bienvenida_paso_de, paso, PASOS_BIENVENIDA),
                            style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = acciones.saltar, modifier = Modifier.heightIn(min = 48.dp)) {
                            Text(stringResource(R.string.bienvenida_saltar))
                        }
                    }

                    val progreso by animateFloatAsState(
                        targetValue = paso / PASOS_BIENVENIDA.toFloat(),
                        animationSpec = if (sinAnimaciones) snap() else tween(300),
                        label = "progresoBienvenida",
                    )
                    LinearProgressIndicator(
                        progress = { progreso },
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        drawStopIndicator = {},
                    )

                    // La vista previa no se desplaza: se ve cambiar mientras se configura.
                    TarjetaFinanzas(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 8.dp)
                            .semantics { liveRegion = LiveRegionMode.Polite },
                    ) {
                        Box(Modifier.padding(20.dp)) {
                            if (linea != null) ResumenDisponible(linea) else CargandoKren()
                        }
                    }

                    val desplazamiento = with(LocalDensity.current) { 24.dp.roundToPx() }
                    AnimatedContent(
                        targetState = paso,
                        transitionSpec = {
                            if (sinAnimaciones) {
                                fadeIn(tween(120)) togetherWith fadeOut(tween(120))
                            } else {
                                val haciaAdelante = targetState > initialState
                                (fadeIn(tween(300)) + slideInHorizontally(tween(300)) { if (haciaAdelante) desplazamiento else -desplazamiento }) togetherWith
                                    fadeOut(tween(220))
                            }
                        },
                        modifier = Modifier.weight(1f),
                        label = "pasoBienvenida",
                    ) { pasoMostrado ->
                        Column(
                            Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 20.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            ContenidoPaso(pasoMostrado, renglones.takeIf { pasoMostrado == paso }.orEmpty(), sugerencias, acciones, animar = !sinAnimaciones)
                        }
                    }

                    BotonPrincipal(
                        texto = stringResource(if (paso < PASOS_BIENVENIDA) R.string.bienvenida_siguiente else R.string.bienvenida_listo),
                        onClick = acciones.siguiente,
                        modifier = Modifier.padding(20.dp),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ContenidoPaso(
    paso: Int,
    renglones: List<RenglonBienvenida>,
    sugerencias: List<SugerenciaFijo>,
    acciones: AccionesBienvenida,
    animar: Boolean,
) {
    val (titulo, texto) = when (paso) {
        1 -> R.string.bienvenida_paso1_titulo to R.string.bienvenida_paso1_texto
        2 -> R.string.bienvenida_paso2_titulo to R.string.bienvenida_paso2_texto
        3 -> R.string.bienvenida_paso3_titulo to R.string.bienvenida_paso3_texto
        else -> R.string.bienvenida_paso4_titulo to R.string.bienvenida_paso4_texto
    }
    Text(stringResource(titulo), style = MaterialTheme.typography.headlineSmall, modifier = Modifier.semantics { heading() })
    // El ejemplo va antes del texto: primero se ve el apartado real y luego se explica.
    if (paso == PASOS_BIENVENIDA) EjemploOperadores(animar)
    Text(stringResource(texto), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

    // Lo ya guardado se ve aquí mismo: así se nota que quedó.
    renglones.forEach { FilaRenglon(it) }

    when (paso) {
        1 -> {
            acciones.saldoEfectivo?.let { BotonSecundario(stringResource(R.string.bienvenida_saldo_efectivo), it) }
            BotonSecundario(stringResource(R.string.bienvenida_agregar_debito), acciones.agregarDebito)
        }
        2 -> {
            if (sugerencias.isNotEmpty()) {
                Text(stringResource(R.string.bienvenida_sugerencias), style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    sugerencias.forEach { sugerencia ->
                        AssistChip(
                            onClick = { acciones.agregarFijo(sugerencia) },
                            label = { Text(stringResource(sugerencia.nombre)) },
                        )
                    }
                }
            }
            BotonSecundario(stringResource(R.string.bienvenida_agregar_fijo), { acciones.agregarFijo(null) })
        }
        3 -> BotonSecundario(stringResource(R.string.agregar_tarjeta), acciones.agregarTarjeta)
        else -> Unit
    }
}

/**
 * El monto como se ve en la hoja de registro, escribiéndose solo "1200÷4" con el ÷ en negro,
 * y el resultado con la misma calculadora. Sin animaciones se queda en la cuenta resuelta.
 * Es solo ilustración: TalkBack lee el texto del paso, que ya lo explica.
 */
@Composable
private fun EjemploOperadores(animar: Boolean) {
    val cuenta = "1200÷4"
    var texto by remember { mutableStateOf(cuenta) }
    if (animar) {
        LaunchedEffect(Unit) {
            while (true) {
                texto = ""
                delay(700)
                cuenta.forEach { letra ->
                    texto += letra
                    delay(if (letra == '÷') 800 else 220)
                }
                delay(2400)
            }
        }
    }
    val colorGasto = TemaFinanzas.colores.gasto
    val resultado = if (Dinero.parsear(texto) != null) null else Dinero.parsear(montoCalculado(texto))
    TarjetaFinanzas(Modifier.fillMaxWidth().clearAndSetSemantics {}) {
        Column(Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                if (texto.isEmpty()) "$0" else "$$texto",
                style = MaterialTheme.typography.displayLarge.copy(fontFeatureSettings = "tnum"),
                color = if (texto.isEmpty()) MaterialTheme.colorScheme.outlineVariant else colorGasto,
            )
            Text(
                resultado?.let { "= " + it.enPantalla() } ?: stringResource(R.string.gasto),
                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                color = colorGasto,
            )
            FilaOperadores(Modifier.padding(top = 8.dp), resaltado = "÷")
        }
    }
}

@Composable
private fun FilaRenglon(renglon: RenglonBienvenida) {
    val (signo, color) = when (renglon.clase) {
        ClaseRegistro.GASTO -> "−" to TemaFinanzas.colores.gasto
        ClaseRegistro.INGRESO -> "+" to TemaFinanzas.colores.ingreso
        null -> "" to if (renglon.apagado) MaterialTheme.colorScheme.onSurfaceVariant else Color.Unspecified
    }
    Row(
        Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(renglon.nombre, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Text(
            signo + renglon.monto.enPantalla(),
            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
            color = color,
        )
    }
}
