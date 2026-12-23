# Funciones

Qué hace cada parte de Kren hoy, incluido lo que todavía no se publica en una versión (ver
[CHANGELOG](../CHANGELOG.md)). Las palabras del dominio, como corte, MSI o disponible real, están en el
[glosario](glosario.md).

## Tu dinero

| Área | Qué hace |
|---|---|
| **Disponible real** | El saldo más bajo que tendrás en los próximos 30 días, después de pagos fijos, tarjetas y metas. Incluye una línea de tiempo día por día (D-017). |
| **Movimientos** | Gastos, ingresos y transferencias entre cuentas propias, en partida doble. Búsqueda y filtros por tipo, cuenta y categoría. No deja gastar más de lo que hay en la cuenta o en la línea de la tarjeta. |
| **Pagos y cobros fijos** | Quincenales, mensuales o cada *n* días. Se registran con un toque y avisan un día antes (D-016). |
| **Préstamos** | "Me deben / Debo", por persona. No cuentan como gasto ni ingreso, y sí en tu patrimonio (D-035). |
| **Análisis** | Flujo, gasto por categoría, curva de saldo y patrimonio neto, por hoy, quincena, mes o tres meses, comparados con el periodo anterior (D-031, D-035). |
| **Metas y topes** | Metas de ahorro con historial de aportes y topes de gasto por categoría, con aviso desde el 80 % (D-024). |

## Tarjetas de crédito

| Área | Qué hace |
|---|---|
| **Ciclo** | Fechas de corte y de pago, captura del estado de cuenta (pago para no generar intereses y pago mínimo), saldo a favor y predicción del siguiente ciclo con su margen de error (D-013). |
| **Meses sin intereses** | Compras a 3, 6, 9, 12, 18 o 24 meses, con la mensualidad repartida en cada corte. En Inicio, cuánto pagas al mes entre todas y cuándo termina cada una (D-022). |
| **Devoluciones** | Se registran desde el detalle de la tarjeta y bajan su deuda (D-035). |
| **Recordatorios** | Antes del corte, para capturar el estado de cuenta y antes de la fecha límite, con el monto. Las alarmas se vuelven a programar al reiniciar el teléfono (D-015). |

## Registrar sin teclear

Las tres formas llenan la misma hoja, y nada se guarda sin confirmar.

| Forma | Qué hace |
|---|---|
| **Aviso del banco** | Sugiere el movimiento a partir de la notificación. El formato de Nu está verificado; otras apps se leen de forma genérica. Si parece un pago fijo, lo dice y avanza su fecha al confirmar (D-027, D-034). |
| **Dictado** | "Gasté 150 en comida" llena monto, tipo, categoría y cuenta. El audio se procesa en el teléfono. |
| **Foto del ticket** | Llena monto, fecha y comercio, y sugiere la categoría. Kren no guarda copia de la foto (D-029). |
| **Widget y atajos** | El disponible real en la pantalla de inicio, con botones para registrar y dictar. El monto sale tapado si la app abre con bloqueo o con montos ocultos (D-034). |

## Privacidad y respaldo

| Área | Qué hace |
|---|---|
| **Privacidad** | Modo discreto que oculta los montos, desbloqueo con huella o PIN, pantallas protegidas contra capturas y opción de borrar todos los datos (D-028). Qué sale del teléfono está en [privacidad.md](privacidad.md). |
| **Respaldo** | Archivo cifrado con tu contraseña (PBKDF2 y AES-GCM), restauración en una sola transacción y exportación a CSV (D-018). |

## Mercado

Necesita una cuenta, con correo o Google, y conexión con el backend.

| Área | Qué hace |
|---|---|
| **Datos públicos** | Tipos de cambio con alertas, CETES y días inhábiles bancarios (D-025). |
| **Catálogo** | Productos financieros, con búsqueda por texto o por voz. Las tarjetas se comparan con tu propio uso, que se calcula en el teléfono y no se envía. |
| **Asistente** | Responde preguntas sobre el catálogo. El texto de la pregunta va al backend, que consulta a Gemini. |

## Capturas

<p align="center">
  <picture><source media="(prefers-color-scheme: dark)" srcset="capturas/oscuro-inicio.png"><img src="capturas/claro-inicio.png" alt="Inicio: disponible real, cuentas, tarjeta y pagos fijos" width="195"></picture>
  <picture><source media="(prefers-color-scheme: dark)" srcset="capturas/oscuro-captura.png"><img src="capturas/claro-captura.png" alt="Hoja para registrar un gasto de 236 pesos" width="195"></picture>
  <picture><source media="(prefers-color-scheme: dark)" srcset="capturas/oscuro-movimientos.png"><img src="capturas/claro-movimientos.png" alt="Movimientos del mes agrupados por día" width="195"></picture>
  <picture><source media="(prefers-color-scheme: dark)" srcset="capturas/oscuro-tarjeta.png"><img src="capturas/claro-tarjeta.png" alt="Tarjeta Nu: ciclo, uso de la línea y compras a meses" width="195"></picture>
<br>
  <picture><source media="(prefers-color-scheme: dark)" srcset="capturas/oscuro-analisis.png"><img src="capturas/claro-analisis.png" alt="Análisis del mes: saldo de los días pasados y proyección de los próximos 30" width="195"></picture>
  <picture><source media="(prefers-color-scheme: dark)" srcset="capturas/oscuro-metas.png"><img src="capturas/claro-metas.png" alt="Metas, topes: gastado en el mes y cuánto queda por categoría" width="195"></picture>
  <picture><source media="(prefers-color-scheme: dark)" srcset="capturas/oscuro-metas-ahorro.png"><img src="capturas/claro-metas-ahorro.png" alt="Metas, ahorro: avance de cada meta y aporte sugerido por quincena" width="195"></picture>
</p>

<p align="center"><sub>Datos inventados. Se muestran en claro u oscuro según el tema de GitHub.</sub></p>
