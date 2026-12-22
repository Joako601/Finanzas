package io.github.joako601.finanzas.ui.movimientos

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.joako601.finanzas.R
import io.github.joako601.finanzas.core.domain.analisis.GastoCategoria
import io.github.joako601.finanzas.core.domain.dinero.Dinero
import io.github.joako601.finanzas.core.domain.metas.EstadoMetaAhorro
import io.github.joako601.finanzas.core.domain.metas.EstadoRitmoTope
import io.github.joako601.finanzas.ui.componentes.CienPuntos
import io.github.joako601.finanzas.ui.componentes.colorDeFila
import io.github.joako601.finanzas.ui.componentes.enPantalla
import io.github.joako601.finanzas.ui.metas.BarraProgresoMeta
import io.github.joako601.finanzas.ui.metas.BarraTopeConRitmo
import io.github.joako601.finanzas.ui.perfil.AnilloRespaldo
import io.github.joako601.finanzas.ui.tema.TemaFinanzas

/*
 * Miniaturas del recorrido por las pestañas, con los datos de ejemplo de los textos:
 * $8,840 en cuentas − 499 − 620 − 4,800 − 1,081 de tarjeta = $1,840, $131 al día hasta el 31.
 * Donde la pieza real se puede dibujar con datos sueltos, es la real (Cien puntos, barras de metas,
 * anillo de respaldo).
 */

/** [pestana]: 0 Inicio, 1 Análisis, 2 Metas, 3 Mercado, 4 Perfil. */
@Composable
internal fun MiniaturaPestana(pestana: Int, modifier: Modifier) {
    Box(modifier) {
        when (pestana) {
            0 -> MiniInicio()
            1 -> MiniAnalisis()
            2 -> MiniMetas()
            3 -> MiniMercado()
            else -> MiniPerfil()
        }
    }
}

@Composable
private fun Secundario(texto: String, modifier: Modifier = Modifier, color: Color = MaterialTheme.colorScheme.onSurfaceVariant) {
    Text(texto, style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"), color = color, modifier = modifier)
}

/** Saldo del 17 al 31: baja con cada pago y sube con la quincena (día, pesos). */
private val SaldoEjemplo = listOf(17 to 8_840, 20 to 8_341, 23 to 7_260, 26 to 6_640, 30 to 1_840, 31 to 11_340)

@Composable
private fun MiniInicio() {
    val tinta = MaterialTheme.colorScheme.onSurface
    val raya = MaterialTheme.colorScheme.outlineVariant
    val cd = stringResource(R.string.bienvenida_ej_linea_cd)
    Column(Modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = cd }) {
        Secundario(stringResource(R.string.bienvenida_ej_disponible))
        Text(
            Dinero.pesos(1_840).enPantalla(),
            style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.Bold,
        )
        Secundario(stringResource(R.string.bienvenida_ej_al_dia))
        Secundario(
            stringResource(R.string.bienvenida_ej_quincena),
            color = TemaFinanzas.colores.ingreso,
            modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
        )
        // Escalones, no curva: el saldo cambia de golpe el día del pago (como el Horizonte).
        Canvas(Modifier.fillMaxWidth().height(80.dp)) {
            val maximo = SaldoEjemplo.maxOf { it.second }.toFloat()
            val x = { dia: Int -> (dia - 17) / 14f * size.width }
            val y = { pesos: Int -> size.height - 4.dp.toPx() - pesos / maximo * (size.height - 8.dp.toPx()) }
            drawLine(raya, Offset(0f, size.height - 4.dp.toPx()), Offset(size.width, size.height - 4.dp.toPx()), 1.dp.toPx())
            val trazo = Path()
            SaldoEjemplo.forEachIndexed { i, (dia, pesos) ->
                if (i == 0) trazo.moveTo(x(dia), y(pesos)) else trazo.lineTo(x(dia), y(SaldoEjemplo[i - 1].second))
                trazo.lineTo(x(dia), y(pesos))
            }
            drawPath(trazo, tinta, style = Stroke(2.5.dp.toPx(), join = StrokeJoin.Round))
            drawCircle(tinta, 5.dp.toPx(), Offset(x(30), y(1_840)))
        }
        Row(Modifier.fillMaxWidth().padding(top = 2.dp)) {
            Secundario(stringResource(R.string.bienvenida_ej_hoy), modifier = Modifier.weight(1f))
            Secundario(stringResource(R.string.bienvenida_ej_fin))
        }
    }
}

private val CategoriasEjemplo = listOf(
    GastoCategoria(null, "Comida fuera", Dinero.pesos(3_400), 0.34f, 34),
    GastoCategoria(null, "Súper y despensa", Dinero.pesos(2_200), 0.22f, 22),
    GastoCategoria(null, "Transporte", Dinero.pesos(1_800), 0.18f, 18),
    GastoCategoria(null, "Suscripciones", Dinero.pesos(900), 0.09f, 9),
    GastoCategoria(null, "Otros", Dinero.pesos(1_700), 0.17f, 17, esAgrupacionOtras = true),
)

/** Cien puntos de verdad: se puede pasar el dedo. El color por categoría va aquí también (D-033). */
@Composable
private fun MiniAnalisis() {
    var seleccion by remember { mutableStateOf<Int?>(null) }
    Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(20.dp), verticalAlignment = Alignment.CenterVertically) {
        CienPuntos(CategoriasEjemplo, seleccion, { seleccion = it }, Modifier.width(128.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            CategoriasEjemplo.forEachIndexed { i, categoria ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.size(8.dp).background(colorDeFila(categoria).fondo, CircleShape))
                    Text(categoria.nombre, style = MaterialTheme.typography.bodyMedium, maxLines = 1, modifier = Modifier.weight(1f))
                    Text(
                        categoria.porcentajeRedondeado.toString(),
                        style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                        fontWeight = if (seleccion == i) FontWeight.Bold else FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

@Composable
private fun RenglonMeta(nombre: Int, monto: Int) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(nombre), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
        Text(stringResource(monto), style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"), color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun MiniMetas() {
    Column(Modifier.fillMaxWidth().padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            RenglonMeta(R.string.bienvenida_ej_viaje, R.string.bienvenida_ej_viaje_monto)
            BarraProgresoMeta(0.3f, EstadoMetaAhorro.EN_CURSO, 30)
            Secundario(stringResource(R.string.bienvenida_ej_viaje_nota))
        }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            RenglonMeta(R.string.bienvenida_ej_tope, R.string.bienvenida_ej_tope_monto)
            BarraTopeConRitmo(
                fraccionConsumida = 0.7f,
                fraccionMes = 0.55f,
                ritmo = EstadoRitmoTope.RITMO_ALTO,
                porcentajeEntero = 70,
                diaDelMes = 17,
                diasDelMes = 31,
            )
            Secundario(stringResource(R.string.bienvenida_ej_tope_nota), color = TemaFinanzas.colores.aviso)
        }
    }
}

@Composable
private fun MiniMercado() {
    val aviso = TemaFinanzas.colores.aviso
    val nombres = stringArrayResource(R.array.bienvenida_ej_dias)
    val numeros = listOf("29", "30", "31", "1", "2")
    Column(Modifier.fillMaxWidth().padding(top = 6.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // El 1 no abre el banco (aviso) y el 2 es sábado.
        Row(Modifier.clearAndSetSemantics { }, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            numeros.forEachIndexed { i, numero ->
                val inhabil = i == 3
                val cerrado = i >= 3
                val forma = RoundedCornerShape(14.dp)
                Column(
                    Modifier
                        .weight(1f)
                        .heightIn(min = 64.dp)
                        .background(if (cerrado) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface, forma)
                        .border(1.dp, if (inhabil) aviso else MaterialTheme.colorScheme.outlineVariant, forma),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Secundario(nombres[i], color = if (inhabil) aviso else MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        numero,
                        style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.Bold,
                        color = when {
                            inhabil -> aviso
                            cerrado -> MaterialTheme.colorScheme.onSurfaceVariant
                            else -> MaterialTheme.colorScheme.onSurface
                        },
                    )
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(painterResource(R.drawable.ic_avisos), contentDescription = null, tint = aviso, modifier = Modifier.size(20.dp))
            Text(stringResource(R.string.bienvenida_ej_inhabil), style = MaterialTheme.typography.bodyMedium)
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Row(Modifier.fillMaxWidth()) {
            Indicador(stringResource(R.string.bienvenida_ej_dolar), "$17.92", Modifier.weight(1f))
            Indicador(stringResource(R.string.bienvenida_ej_cetes), "7.25 %")
        }
    }
}

@Composable
private fun Indicador(nombre: String, valor: String, modifier: Modifier = Modifier) {
    Row(modifier.semantics(mergeDescendants = true) { }, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(nombre, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(valor, style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"), fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun MiniPerfil() {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // El gafete en tinta del Perfil, con un nombre de ejemplo.
        Surface(color = MaterialTheme.colorScheme.primary, shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
            Row(Modifier.padding(horizontal = 18.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Box(Modifier.size(44.dp).border(1.5.dp, MaterialTheme.colorScheme.onPrimary, CircleShape), contentAlignment = Alignment.Center) {
                    Text("MR", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimary)
                }
                Column {
                    Text(stringResource(R.string.bienvenida_ej_nombre), fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onPrimary)
                    Secundario(stringResource(R.string.bienvenida_ej_alta), color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.75f))
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            AnilloRespaldo(dias = 0, modifier = Modifier.size(36.dp))
            Column {
                Text(stringResource(R.string.bienvenida_ej_respaldo), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                Secundario(stringResource(R.string.bienvenida_ej_respaldo_al_dia), color = TemaFinanzas.colores.ingreso)
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.bienvenida_ej_discreto), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            Secundario(stringResource(R.string.bienvenida_ej_saldo), modifier = Modifier.padding(end = 8.dp))
            // Así se ve un monto tapado: una barra de tinta.
            Box(Modifier.size(width = 74.dp, height = 14.dp).background(MaterialTheme.colorScheme.onSurface, CircleShape))
        }
    }
}
