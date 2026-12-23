# `:core:domain`

Las reglas del dinero de Kren, en Kotlin puro. Es Kotlin Multiplatform con dos objetivos,
JVM y JS: el de JS no existe para usarse, sino para que el compilador rechace cualquier
import de Android o de la JVM (D-004). Si algo no compila para JS, no pertenece aquí.

## Qué hay

| Paquete | Contenido |
|---|---|
| `dinero` | `Dinero` (centavos en `Long`, nunca `Double`, D-003) y el cálculo de montos |
| `libro` | `Cuenta`, `Movimiento`, `Asiento`, `Registro` (valida una captura en partida doble), `ServicioLibro` (revisa los fondos y guarda en la misma transacción) y el puerto `RepositorioLibro` |
| `tarjetas` | `Tarjeta`, `EstadoDeCuenta`, `CalendarioTarjeta` (corte y fecha límite), `CalendarioBancario` (días inhábiles), `CalculadoraMsi`, situación del ciclo |
| `disponible` | `LineaDeTiempo`: el saldo proyectado de 30 días y el disponible real (D-017) |
| `recurrentes` | Pagos y cobros fijos y su `Periodicidad` (D-016) |
| `recordatorios` | `PlanRecordatorios`: qué avisar y cuándo, recalculado cada vez (D-015) |
| `metas` | Metas de ahorro y topes por categoría |
| `analisis` | Flujo del mes, gasto por categoría, liquidez y patrimonio |
| `aviso` | `LectorAvisos`: convierte la notificación de un banco en una sugerencia (D-027) |
| `escaneo` | `leerComprobante`: monto, fecha y comercio de un ticket; `leerQrCfdi`: total y RFC del QR de una factura (D-029) |
| `voz` | `interpretarMovimiento`: "gasté 150 en comida" a una captura |
| `mercado` | Comparaciones contra CETES, comparador de tarjetas y alertas de tipo de cambio (D-025) |
| `exportacion` | CSV del libro |

Los puertos son las interfaces `Repositorio*`; `:core:data` las implementa con Room.

## Reglas

- Solo depende de `kotlinx-datetime` y `kotlinx-coroutines-core`. La guardia de dependencias rechaza
  las librerías de red y `:feature:nube`; que no entre otra más se cuida en la revisión.
- Nada de estado global ni de reloj implícito: la fecha de hoy entra como parámetro.
- Los errores esperados son tipos sellados (`ResultadoRegistro`), no excepciones.

## Pruebas

```bash
./gradlew :core:domain:jvmTest   # kotlin.test y Kotest, en la JVM
```

Corren solo en la JVM: el objetivo JS no tiene dónde ejecutarlas (D-004). Usan casos reales cuando
existen (avisos de Nu con nombres cambiados, el estado de cuenta del autor) en lugar de formatos
inventados.
