# Glosario

Kren usa las palabras del dinero en México, y el código las usa igual: si aquí dice
"estado de cuenta", la clase se llama `EstadoDeCuenta`. Este glosario sirve para leer el
código y las decisiones sin conocer la banca mexicana.

## Finanzas en México

| Término | Qué significa | En el código |
|---|---|---|
| **Quincena** | El sueldo se paga dos veces al mes, normalmente el 15 y el último día. Es el ritmo con que se planea el gasto. | `Periodicidad` de `Recurrente`, `PeriodoAnalisis.QUINCENA` |
| **Fecha de corte** | Día del mes en que el banco cierra el periodo de la tarjeta de crédito y calcula lo que se debe. | `Tarjeta.diaDeCorte`, `CalendarioTarjeta` |
| **Fecha límite de pago** | Día, unos 20 días después del corte, hasta el que se puede pagar sin intereses. | `Tarjeta.diaLimite` |
| **Estado de cuenta** | Documento mensual del banco con lo que se debe en el corte. Kren no lo calcula: el usuario captura sus cifras (D-011). | `EstadoDeCuenta` |
| **Pago para no generar intereses** | Lo que hay que pagar antes de la fecha límite para no pagar intereses; incluye las mensualidades de MSI del periodo. | `pagoSinIntereses` |
| **Pago mínimo** | Lo menos que exige el banco para no caer en mora. Pagar solo eso genera intereses. | `pagoMinimo` |
| **Saldo a favor** | Cuando se pagó de más a la tarjeta y el banco le debe al usuario. | Saldo positivo de una cuenta `PASIVO` |
| **MSI (meses sin intereses)** | Compra con tarjeta que se paga en 3, 6, 9, 12, 18 o 24 mensualidades iguales sin intereses. | `movimiento.meses`, `CalculadoraMsi` |
| **CLABE** | Clave bancaria estandarizada de 18 dígitos para transferencias (SPEI). | `cuenta.clabe` |
| **Terminación** | Últimos cuatro dígitos de la tarjeta, para reconocerla. | `cuenta.terminacion` |
| **CETES** | Certificados de la Tesorería: la referencia de rendimiento sin riesgo con la que Mercado compara. | `compararDeudaContraReferencia`, `ComparadorTarjetas` |
| **CAT** | Costo Anual Total de un crédito, con comisiones incluidas. | Catálogo de Mercado |
| **Día inhábil** | Día en que los bancos no operan. Si la fecha límite cae en uno, el usuario elige si se mueve al día hábil anterior o al siguiente (D-025). | `calendario/inhabiles` |
| **CFDI** | Factura electrónica mexicana. Trae un QR con el RFC del emisor y el total. | `leerQrCfdi` |
| **RFC** | Registro Federal de Contribuyentes: identificador fiscal. | `FacturaQr.rfcEmisor` |
| **CFE** | Comisión Federal de Electricidad; su recibo es un pago fijo bimestral típico. | Sugerencias de pagos fijos |
| **Aguinaldo** y **PTU** | Pagos de ley al trabajador: aguinaldo en diciembre y reparto de utilidades en mayo. | Categorías de ingreso |

## Conceptos de Kren

| Término | Qué significa | En el código |
|---|---|---|
| **Libro** | Todos los movimientos del usuario. Vive solo en el teléfono. | `RepositorioLibro`, `:core:data` |
| **Partida doble** | Cada movimiento se guarda como asientos que suman cero: lo que sale de una cuenta entra en otra (D-002). | `Movimiento`, `Asiento` |
| **Asiento** | Una línea de un movimiento: una cuenta y un monto con signo. | `asiento` |
| **Cuenta** | Cualquier lugar por donde pasa dinero: efectivo, débito, tarjeta y también cada categoría de gasto o ingreso. | `cuenta.tipo`: `ACTIVO`, `PASIVO`, `GASTO`, `INGRESO`, `CAPITAL`, `PERSONA` |
| **Persona** | Alguien con quien hay un préstamo. Saldo positivo: te debe; negativo: le debes (D-035). | Cuenta de tipo `PERSONA` |
| **Categoría** | Una cuenta de tipo `GASTO` o `INGRESO`. | `Cuenta` |
| **Dinero** | Monto en centavos como `Long`, nunca `Double` (D-003). | `Dinero` |
| **Disponible real** | El saldo más bajo que tendrá el usuario en los próximos 30 días, después de pagos fijos, tarjetas y metas (D-017). | `LineaDeTiempo` |
| **Línea de tiempo** | El saldo proyectado día por día que produce el disponible real. | `LineaDeTiempo` |
| **Pago o cobro fijo** | Plantilla de un movimiento que se repite (renta, quincena, Netflix) y se registra con un toque (D-016). | `Recurrente` |
| **Tope** | Límite mensual de gasto en una categoría, con aviso desde el 80 % (D-024). | `tope_categoria` |
| **Meta** | Ahorro con objetivo y fecha; puede reservar parte del disponible. | `meta_ahorro`, `aporte_meta` |
| **Aviso pendiente** | Movimiento sugerido a partir de la notificación de un banco; espera confirmación (D-027). | `aviso_pendiente`, `AvisoPendiente` |
| **Verificado** | Un aviso cuyo formato se comprobó con avisos reales (hoy, Nu). | `AvisoBancario.verificado` |
| **Modo discreto** | Oculta los montos en pantalla; se alterna con el ojo o con doble toque en Inicio (D-028). | `LocalMontosOcultos` |
| **Mercado** | Pestaña con divisas, indicadores, días inhábiles y un catálogo de productos financieros; necesita sesión (D-025). | `:feature:nube/mercado` |
| **Nube** | Todo lo que usa red: sesión, Mercado, catálogo y asistente. Nunca el libro (D-026). | `:feature:nube` |
| **Contenedor** | Clase que arma las dependencias de la app a mano (D-007). | `Contenedor.kt` |
| **Guardia** | Tarea de Gradle que falla el build si se rompe una regla (permisos, dependencias, código, documentación). | `gradle/guardia-*.gradle.kts` |
