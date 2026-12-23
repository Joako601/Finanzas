# Cambios

Aquí se anotan todos los cambios importantes de Kren.

El formato sigue [Keep a Changelog 1.1.0](https://keepachangelog.com/es-ES/1.1.0/) y
las versiones siguen [Versionado Semántico 2.0.0](https://semver.org/lang/es/). El
`versionCode` de Android aparece en cada versión para relacionarla con
[docs/verificacion.md](docs/verificacion.md).

## [Sin publicar]

### Agregado

- Registrar un gasto o ingreso hablando: "gasté 150 en comida" o "120 de uber con la
  tarjeta" llena monto, tipo, categoría y cuenta. Nunca guarda solo y marca lo que falta.
  También entiende la nota, "ayer" y los meses sin intereses. El audio se procesa en el teléfono.
- Palabras para el dictado en cada categoría (Perfil → Categorías): la app sugiere unas
  ("uber" → Transporte) y se pueden quitar o agregar propias.
- Foto del ticket en la hoja de captura: llena monto, fecha y comercio, y sugiere la categoría.
  La foto se lee en el teléfono (D-029).
- Movimientos sugeridos a partir de los avisos del banco, para confirmar con un toque desde
  Inicio. Nu está verificado; otras apps se leen de forma genérica (D-027).
- Pestaña Mercado, con sesión: tipos de cambio con alertas, CETES, días inhábiles y catálogo de
  tarjetas comparado con tu propio uso, calculado en el teléfono (D-025). El catálogo tiene
  búsqueda por voz ("tarjetas de crédito sin anualidad") y un asistente para preguntarle.
- Banco, CLABE y terminación en las cuentas; operaciones (+ − × ÷) en el campo del monto;
  "Deshacer" al eliminar un movimiento y "Repetir hoy" al editarlo.
- Análisis: periodo "Hoy" y "+ Agregar cuenta" al registrar un pago desde ahí.
- Tutorial del primer día como un cuaderno de 11 hojas: explica cada pestaña, ayuda a dar de alta
  cuentas, pagos fijos y tarjetas, y cierra con tu Disponible real (D-033). En pagos fijos,
  "Quincena", "Renta", "CFE" e "Internet" abren la hoja ya con nombre y frecuencia.
- Meses sin intereses juntos: bajo las tarjetas de Inicio, cuánto pagas al mes entre todas y, al
  tocarlo, cada compra con el mes en que termina.
- Un aviso del banco que parece un pago o cobro fijo lo dice ("Es tu pago de Internet"). Al
  confirmarlo, el pago fijo pasa a su siguiente fecha y no se registra dos veces (D-034).
- Widget con el Disponible real y botones para registrar y dictar, y los mismos dos atajos al dejar
  presionado el ícono. El monto sale tapado si la app abre con montos ocultos o con bloqueo (D-034).
- "Me deben / Debo" en Inicio: lo que prestas y lo que te prestan, por persona, con "Le di" y "Me dio".
  No cuenta como gasto ni ingreso, y sí en tu patrimonio (D-035).
- "Registrar devolución" en el detalle de una tarjeta: baja su deuda (D-035).
- Análisis por quincena, con flechas a las anteriores. Reemplaza al periodo de 30 días (D-035).

### Documentación

- README corto, con un banner nuevo. La lista completa de funciones y las capturas pasan a
  `docs/funciones.md`; las tecnologías y las carpetas, a la arquitectura, que ahora también dice qué
  pasa cuando algo falla.
- `LICENSE` dice qué archivos son de terceros y con qué licencia. Sigue siendo "todos los derechos
  reservados".
- Capturas de Metas y Análisis repetidas: Análisis ya muestra la quincena.
- Arquitectura reescrita para el código actual: contexto, módulos, capas, flujos de captura
  (aviso del banco, dictado, escaneo), Mercado, respaldo y desbloqueo, esquema v9 y pruebas,
  todo en diagramas Mermaid.
- Nuevos: índice de la documentación, privacidad y modelo de amenazas, glosario, un README por
  módulo, índice de decisiones con su estado, logo y banner en SVG, y capturas en claro y
  oscuro con datos inventados.
- `./gradlew check` corre `verificarDocs`: falla con enlaces o anclas rotos, decisiones que
  no existen o una versión de esquema que no cuadra con la base.

### Cambiado

- Las pantallas usan las mismas medidas: títulos del mismo tamaño en todas, tarjetas y textos en las
  mismas líneas, un solo interruptor con ayuda de un renglón y la opción elegida del selector en
  tinta (D-036).
- El repositorio y el código usan el nombre Kren. El paquete y los datos no cambian.
- Por dentro: módulo `:core:ui` con lo visual que comparten la app y la nube, pantallas sin imports
  en círculo (lo vigila `check`) y los datos de demostración fuera del APK de release.
- Hay una sola versión de la app, con cuenta opcional; la distribución `privada` ya no se
  publica (D-026).
- No se puede gastar, transferir ni pagar más de lo que hay en la cuenta o en la línea de la
  tarjeta. El saldo se revisa al momento de guardar.
- Gráficas propias en Análisis: saldo, flujo, categorías con un color fijo cada una y patrimonio
  (D-031).
- Un gasto o ingreso se elimina rasgando su ticket; con un toque también se puede (D-032).
- Movimiento propio en toda la app: el dinero que sale se va por la derecha y el que entra llega
  por la izquierda (D-030).
- Perfil: tarjeta de la cuenta, estado del respaldo, los avisos y los bancos, y ajustes agrupados.
- El modo discreto oculta los montos en todas las pestañas, con el ojo también en Análisis y
  Metas. En Inicio, doble toque sobre el disponible lo activa o lo quita.
- El bloqueo pide la huella o el PIN en una hoja encima del logo, sin salir de Kren; el punto
  verde respira mientras espera.
- Atrás predictivo de Android 14 en adelante.
- Pago y alta de tarjeta, estado de cuenta, pagos fijos, transferencias y categorías se
  capturan en una hoja inferior con Guardar fijo sobre el teclado; los diálogos quedan solo para
  confirmar algo que borra o archiva.
- Las 5 pestañas tienen el mismo encabezado y ancho máximo; Mercado usa el selector deslizante
  de la app y botones con el mismo contorno. Un botón principal deshabilitado se ve gris claro
  con texto oscuro. El UID de la cuenta pasa de Perfil a Acerca de, con botón para copiarlo.
- Inicio: el botón "Registrar" es ahora un círculo con + que abre la hoja en un toque. Si el
  teléfono puede dictar sin red, encima hay un micrófono que la abre escuchando.
- Permiso `RECORD_AUDIO`, pedido solo al tocar el micrófono.

### Corregido

- Préstamos: el historial decía "Saldo inicial" y "Transferencia" sin aclarar quién debía a quién.
  Ahora dice "Saldo por cobrar", "Saldo por pagar", "Entregado a Ana" o "Recibido de Ana", también en
  el CSV. La búsqueda encuentra a las personas por su nombre y la confirmación de eliminar las nombra.
- En el CSV, corregir el saldo de una cuenta sale como "Ajuste de saldo", igual que en la app.
- Recordatorios: si falla guardar que un aviso se entregó, el siguiente ya tiene su alarma. Antes
  se detenían hasta abrir la app, cambiar un dato o reiniciar el teléfono.
- Girar el teléfono ya no cancela una restauración, "Borrar datos" ni la lectura de un ticket, ni
  borra lo escrito en el catálogo o la conversación con el asistente.
- Restaurar un respaldo olvida la última cuenta usada, la cuenta de cada banco y los ajustes de
  días inhábiles: podían apuntar a una cuenta distinta.
- Dos gastos guardados seguidos ya no pueden usar el mismo dinero.
- Ningún formulario se cierra ni se edita mientras guarda: si falla, el aviso siempre se ve.
- "Borrar datos" también limpia la lectura de bancos, las palabras del dictado, los datos de Mercado
  y las imágenes descargadas, y cierra la sesión. Cerrar sesión también quita las imágenes.
- "Usar sin cuenta" se recuerda: la app ya no pide el correo cada vez que se abre.
- Metas: el resumen de los topes cuenta los mismos días que el "por día" de cada tope, con hoy incluido.
- La barra inferior ya no deja ver los botones que quedan detrás.
- La foto temporal de un ticket se borra al terminar de leerla.
- El porcentaje global de los topes ya no dice 100 % cuando todavía queda dinero.

## [1.0.0] - 2026-11-26

Primera versión estable. `versionCode` 12, base de datos v7. Instalada encima de la
versión anterior en un Samsung Galaxy S24 FE (Android 17) sin perder datos.

### Agregado

- Compras a meses sin intereses (3, 6, 9, 12, 18 y 24 meses), con la mensualidad
  repartida en cada corte (D-022).
- Bienvenida del primer día: tres pasos que abren las pantallas para empezar. Aparece una
  sola vez y solo si el historial está vacío.
- Búsqueda y filtros en Inicio por tipo, cuenta y categoría.
- Análisis: flujo del mes, gasto por categoría, curva de liquidez y patrimonio neto,
  comparados con el periodo anterior (D-023).
- Metas de ahorro con historial de aportes y retiros, y topes de gasto por categoría con
  aviso desde el 80 % (D-024).
- Categorías propias con ícono.
- Perfil: privacidad y seguridad (modo discreto, bloqueo con el PIN del teléfono,
  pantallas protegidas y borrar todos los datos), cuentas y tarjetas archivadas, tema
  claro, oscuro o del sistema, horas de los avisos y Acerca de.
- Tasa anual guardada en cada tarjeta y cuenta preferida en los pagos fijos.
- Distribución `nube`: inicio de sesión en dos pasos con correo o Google, registro y
  recuperación de contraseña. Se instala aparte y no toca la base local (D-020, D-021).
- Identidad Kren: ícono, pantalla de inicio animada y navegación inferior.

### Cambiado

- El disponible real descuenta las mensualidades a meses que todavía no se facturan, en
  lugar de tratar toda la compra como deuda de un solo ciclo.
- Las tarjetas archivadas ya no proyectan pagos en la línea de tiempo.
- Crear una meta con dinero apartado lo anota en el historial en la misma transacción.

### Corregido

- Los avisos de pagos fijos del día anterior que no se entregaron se vuelven a programar.
- El pago mínimo ya no puede ser mayor que el pago para no generar intereses.
- El respaldo rechaza archivos sin la cuenta de capital o con tipos de cuenta inválidos.
- Los nombres de cuentas, categorías y metas se limitan a 60 caracteres.

### Seguridad

- Cliente REST de la distribución `nube`: ante un `401`, un solo refresco coordinado del
  token de Firebase en lugar de reintentos en paralelo.
- La guardia de dependencias permite Credential Manager y `googleid` solo en `nube`.

## Versiones internas (0.x)

Antes de la 1.0, cada módulo se instaló como actualización en el teléfono del autor. Esas
versiones no tienen etiqueta en git.

| versionCode | Fecha | Contenido |
|---|---|---|
| 11 | 2026-11-20 | Carrusel de tarjetas con círculos de posición |
| 9–10 | 2026-11-20 | Saldo a favor en la tarjeta |
| 8 | 2026-11-19 | Editar movimientos, transferencias entre cuentas propias, `targetSdk` 37 (D-019) |
| 7 | 2026-11-19 | Respaldo cifrado, restauración con simulacro y exportación a CSV (D-018) |
| 6 | 2026-11-19 | Disponible real y línea de tiempo de 30 días (D-017) |
| 5 | 2026-11-19 | Pagos y cobros fijos (D-016) |
| 4 | 2026-11-19 | Recordatorios de corte y de pago (D-015) |
| 3 | 2026-11-19 | Identidad visual propia en claro y oscuro (D-014) |
| 2 | 2026-11-18 | Tarjetas de crédito y estados de cuenta (D-013) |
| 1 | 2026-11-18 | Ingresos y egresos manuales en partida doble |

[Sin publicar]: https://github.com/Joako601/Kren/compare/v1.0.0...HEAD
[1.0.0]: https://github.com/Joako601/Kren/releases/tag/v1.0.0
