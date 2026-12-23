# Decisiones

Notas cortas, escritas al momento de decidir. Cada una dice qué se decidió, por qué,
qué se descartó y cómo se verifica. Si una decisión cambia, se agrega una nota nueva
que la reemplaza; no se borra la anterior.

## Índice

| # | Decisión | Fecha | Estado |
|---|---|---|---|
| [D-001](#d-001-construir-por-iteraciones-en-lugar-de-cerrar-las-siete-decisiones-primero) | Construir por iteraciones en lugar de cerrar las siete decisiones primero | 2026-11-16 | Vigente |
| [D-002](#d-002-partida-doble) | Partida doble | 2026-11-16 | Vigente |
| [D-003](#d-003-dinero-como-long-de-centavos-en-una-value-class) | Dinero como `Long` de centavos en una `value class` | 2026-11-16 | Vigente |
| [D-004](#d-004-el-dominio-tiene-dos-objetivos-jvm-y-js-para-que-la-regla-de-pureza-sea-real) | El dominio tiene dos objetivos (JVM y JS) para que la regla de pureza sea real | 2026-11-16 | Vigente |
| [D-005](#d-005-sin-permiso-internet-con-guardia-en-el-build) | Sin permiso `INTERNET`, con guardia en el build | 2026-11-16 | Reemplazada en parte por [D-026](#d-026-una-sola-distribución-la-nube) |
| [D-006](#d-006-base-excluida-del-respaldo-en-la-nube-y-de-la-transferencia-entre-teléfonos) | Base excluida del respaldo en la nube Y de la transferencia entre teléfonos | 2026-11-16 | Vigente |
| [D-007](#d-007-inyección-de-dependencias-manual-koin-pospuesto) | Inyección de dependencias manual (Koin pospuesto) | 2026-11-16 | Vigente |
| [D-008](#d-008-sin-navigation-compose-por-ahora) | Sin Navigation Compose por ahora | 2026-11-16 | Vigente |
| [D-009](#d-009-compilesdk-37-targetsdk-36-37-desde-el-paso-7) | compileSdk 37, targetSdk 36 (37 desde el paso 7) | 2026-11-16 | Vigente |
| [D-010](#d-010-verificación-de-dependencias-con-sha-256) | Verificación de dependencias con SHA-256 | 2026-11-16 | Vigente |
| [D-011](#d-011-el-usuario-captura-los-datos-de-su-estado-de-cuenta-la-app-no-los-calcula) | El usuario captura los datos de su estado de cuenta; la app no los calcula | 2026-11-18 | Vigente |
| [D-012](#d-012-actualizar-sin-perder-datos-migraciones-obligatorias-desde-la-versión-1) | Actualizar sin perder datos: migraciones obligatorias desde la versión 1 | 2026-11-18 | Vigente |
| [D-013](#d-013-módulo-de-tarjetas-modelo-y-supuestos-explícitos) | Módulo de tarjetas: modelo y supuestos explícitos | 2026-11-18 | Vigente |
| [D-014](#d-014-identidad-visual-propia-en-lugar-del-color-dinámico) | Identidad visual propia en lugar del color dinámico | 2026-11-19 | Vigente |
| [D-015](#d-015-recordatorios-con-alarmmanager-inexacto-y-plan-recalculado) | Recordatorios con AlarmManager inexacto y plan recalculado | 2026-11-19 | Vigente |
| [D-016](#d-016-pagos-e-ingresos-fijos-como-plantillas-que-se-registran-con-un-toque) | Pagos e ingresos fijos como plantillas que se registran con un toque | 2026-11-19 | Vigente |
| [D-017](#d-017-disponible-real-el-saldo-proyectado-más-bajo-de-los-próximos-30-días) | Disponible real: el saldo proyectado más bajo de los próximos 30 días | 2026-11-19 | Vigente |
| [D-018](#d-018-respaldo-cifrado-con-contraseña-propia-y-exportación-a-csv) | Respaldo cifrado con contraseña propia y exportación a CSV | 2026-11-19 | Vigente |
| [D-019](#d-019-editar-movimientos-y-transferir-entre-cuentas-propias) | Editar movimientos y transferir entre cuentas propias | 2026-11-19 | Vigente |
| [D-020](#d-020-distribución-nube-opcional-y-aislada-de-la-app-privada) | Distribución nube opcional y aislada de la app privada | 2026-11-21 | Reemplazada en parte por [D-026](#d-026-una-sola-distribución-la-nube) |
| [D-021](#d-021-navegación-interna-de-featurenube-con-estado-propio-en-lugar-de-navigation-compose) | Navegación interna de `:feature:nube` con estado propio en lugar de Navigation Compose | 2026-11-21 | Vigente |
| [D-022](#d-022-kren-10-compras-a-meses-sin-intereses-y-cierre-de-la-versión) | Kren 1.0: compras a meses sin intereses y cierre de la versión | 2026-11-25 | Vigente |
| [D-023](#d-023-base-v7-una-sola-migración-para-análisis-tarjetas-pagos-fijos-y-metas) | Base v7: una sola migración para Análisis, tarjetas, pagos fijos y Metas | 2026-11-25 | Vigente |
| [D-024](#d-024-tanda-3-metas-ahorro-y-perfil-sin-cambio-de-esquema) | Tanda 3: Metas, ahorro y Perfil sin cambio de esquema | 2026-11-26 | Vigente |
| [D-025](#d-025-pestaña-mercado-datos-públicos-en-caché-y-cálculos-locales) | Pestaña Mercado: datos públicos en caché y cálculos locales | 2026-11-26 | Vigente |
| [D-026](#d-026-una-sola-distribución-la-nube) | Una sola distribución: la nube | 2026-11-30 | Vigente |
| [D-027](#d-027-captura-automática-desde-los-avisos-del-banco) | Captura automática desde los avisos del banco | 2026-12-02 | Vigente |
| [D-028](#d-028-desbloqueo-con-biometricprompt-y-modo-discreto-en-toda-la-app) | Desbloqueo con BiometricPrompt y modo discreto en toda la app | 2026-12-02 | Vigente |
| [D-029](#d-029-escanear-tickets-recibos-y-estados-de-cuenta-en-el-teléfono) | Escanear tickets, recibos y estados de cuenta en el teléfono | 2026-12-08 | Vigente |
| [D-030](#d-030-movimiento-propio-el-dinero-se-mueve-como-el-logo) | Movimiento propio: el dinero se mueve como el logo | 2026-12-14 | Vigente |
| [D-031](#d-031-gráficas-propias-en-análisis-y-color-por-categoría) | Gráficas propias en Análisis y color por categoría | 2026-12-14 | Vigente |
| [D-032](#d-032-eliminar-un-gasto-o-ingreso-es-rasgar-su-ticket) | Eliminar un gasto o ingreso es rasgar su ticket | 2026-12-15 | Vigente |
| [D-033](#d-033-el-tutorial-es-un-cuaderno-en-tinta) | El tutorial es un cuaderno en tinta | 2026-12-17 | Vigente |
| [D-034](#d-034-widget-atajos-y-avisos-unidos-a-su-pago-fijo) | Widget, atajos y avisos unidos a su pago fijo | 2026-12-22 | Vigente |
| [D-035](#d-035-préstamos-quincena-y-devoluciones-a-la-tarjeta) | Préstamos, quincena y devoluciones a la tarjeta | 2026-12-22 | Vigente |
| [D-036](#d-036-una-sola-medida-para-títulos-filas-e-interruptores) | Una sola medida para títulos, filas e interruptores | 2026-12-23 | Vigente |

Al final están las [dependencias y su razón](#dependencias-y-su-razón).

---

## D-001 Construir por iteraciones en lugar de cerrar las siete decisiones primero

**Fecha:** 2026-11-16

**Decisión:** construir por módulos pequeños desde ya, en paralelo con la fase 0 de
evidencia, y ajustar sobre la marcha.

**Por qué:** mientras no haya otros usuarios, los únicos datos son los del autor; casi
todo se puede corregir barato hasta la primera versión pública.

**Qué se fija desde el inicio**, porque cambiarlo después cuesta mucho: dinero en
centavos, dominio multiplataforma, partida doble, sin permiso `INTERNET` y base
excluida de respaldos.

**Qué espera a tener evidencia:** reglas de ciclo de tarjeta y MSI (estados de cuenta
reales), lector de notificaciones (corpus), cifrado de la base (modelo de amenazas
antes de la primera prueba cerrada en Play).

---

## D-002 Partida doble

**Fecha:** 2026-11-16

**Decisión:** cada movimiento son asientos que suman cero. Las categorías son cuentas
de tipo `GASTO` o `INGRESO`; los saldos iniciales se contrapartida con una cuenta de
`CAPITAL`. La interfaz no muestra nada de esto.

**Por qué:** transferencias entre cuentas propias, pago de tarjeta desde débito,
devoluciones y MSI se resuelven con el mismo mecanismo, sin casos especiales en el
esquema. Pasar después de un modelo simple ("monto con signo y categoría") a partida
doble es la migración más dolorosa posible; al revés casi nunca hace falta.

**Descartado:** tabla única de movimientos con signo. Es más simple hoy, pero una
transferencia se vuelve dos filas enlazadas a mano y el pago de tarjeta, un caso especial.

**Cómo se verifica:** `Movimiento` no se puede construir si no cuadra (prueba
`movimiento_que_no_cuadra_no_se_puede_construir`); prueba de propiedades
`el_libro_siempre_cuadra`; prueba instrumentada `saldos_en_sql_coinciden_con_el_dominio`.

---

## D-003 Dinero como `Long` de centavos en una `value class`

**Fecha:** 2026-11-16

**Decisión:** `Dinero(centavos: Long)`, con rango simétrico (sin `Long.MIN_VALUE`),
suma con detección de desborde y analizador estricto de texto que nunca redondea en
silencio (`1.005` se rechaza).

**Descartado:** `Double` (no representa 0.10 exacto); `BigDecimal` (solo JVM).

**Cómo se verifica:** `DineroTest`, incluida la propiedad `formatear_y_parsear_son_inversos`.

---

## D-004 El dominio tiene dos objetivos (JVM y JS) para que la regla de pureza sea real

**Fecha:** 2026-11-16

**Hallazgo:** con un único objetivo JVM, `commonMain` compila como código JVM y
`java.math.BigDecimal` compila sin error. La premisa del plan original ("KMP con un
objetivo JVM hace fallar cualquier `java.*`") es falsa.

**Decisión:** agregar un objetivo `js()` sin entorno de ejecución, y hacer que `check`
dependa de `compileCommonMainKotlinMetadata`.

**Por qué sin entorno:** declarar `nodejs()` hace que Kotlin descargue Node.js y
paquetes de npm para correr pruebas. Lo bloqueó la regla `FAIL_ON_PROJECT_REPOS` de
settings, y está bien que lo bloquee. Las pruebas corren solo en la JVM.

**Descartado:** un objetivo nativo (`linuxX64`), que descarga el compilador de
Kotlin/Native (cientos de MB) solo para esta guardia.

**Cómo se verifica:** agregar a `commonMain` un archivo con
`java.math.BigDecimal.ONE` y correr `./gradlew :core:domain:check`. Debe fallar con
`Unresolved reference 'java'`. Sin la dependencia de `check`, NO falla (comprobado).

---

## D-005 Sin permiso `INTERNET`, con guardia en el build

**Fecha:** 2026-11-16

**Decisión:** el manifiesto no declara permisos. La tarea `verificarPermisos<Variante>`
(se ejecuta con `check`) lee el manifiesto fusionado y falla ante cualquier permiso
fuera de la lista permitida.

**Lista permitida:** solo `<applicationId>.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`,
que declara androidx.core con nivel `signature`: solo nuestra propia app puede usarlo y
no da acceso a nada del sistema.

**Cómo se verifica:** ver `docs/verificacion.md`, sección de permisos (aapt2 sobre el
APK de release).

---

## D-006 Base excluida del respaldo en la nube Y de la transferencia entre teléfonos

**Fecha:** 2026-11-16

**Decisión:** `allowBackup="false"` más `dataExtractionRules` que excluye todos los
dominios en `cloud-backup` y `device-transfer`, más `fullBackupContent` para Android 11
y anteriores.

**Por qué las tres:** en Android 12+, `allowBackup="false"` no impide la transferencia
directa al cambiar de teléfono. Solo `dataExtractionRules` la impide.

**Consecuencia que hay que aceptar:** hoy, cambiar de teléfono o borrar datos de la app
significa perder los datos. Se resuelve con la exportación CSV y el respaldo cifrado
propio, antes de que alguien más use la app.

---

## D-007 Inyección de dependencias manual (Koin pospuesto)

**Fecha:** 2026-11-16

**Decisión:** un `Contenedor` escrito a mano en la app.

**Por qué:** con tres objetos, un contenedor manual se lee de un vistazo, no agrega
dependencias, y un error de cableado falla al compilar (Koin lo detecta al ejecutar).

**Se revisa cuando:** haya varios módulos `feature:*` o el contenedor pase de unas 15
líneas de cableado.

---

## D-008 Sin Navigation Compose por ahora

**Fecha:** 2026-11-16

**Decisión:** una sola pantalla con hoja inferior y diálogos. La captura en hoja
inferior, sobre la lista, ahorra la transición a otra pantalla.

**Se revisa cuando:** haya una segunda pantalla real (tarjetas, recordatorios).
Entonces se evalúa Navigation 3 frente a Navigation Compose.

---

## D-009 compileSdk 37, targetSdk 36 (37 desde el paso 7)

**Fecha:** 2026-11-16

**Decisión:** compilar contra el API 37, porque Compose UI 1.12 y Lifecycle 2.11 lo
exigen. Declarar `targetSdk` 36.

**Por qué no target 37:** el target activa los comportamientos nuevos de Android 17 en
teléfonos con Android 17, y hoy no hay uno donde probarlos. Lint lo marca como
advertencia (`OldTargetApi`) y se acepta.

**Pendiente de verificar contra la fuente oficial:** el requisito vigente de nivel de
API objetivo de Google Play, antes de la primera prueba cerrada.

**Actualización 2026-11-19 (paso 7):** `targetSdk` 37. Ya hay un teléfono con Android 17
(el S24 FE del autor). Se revisó la página oficial "Behavior changes: apps targeting
Android 17" (developer.android.com/about/versions/17/behavior-changes-17). Lo que podría
tocar a esta app:
- La app no fija orientación ni tamaño, así que no le afecta que ya no se pueda pedir
  que se respeten en pantallas grandes.
- Con teclado físico, los campos de contraseña del respaldo ocultan todos los caracteres.
  Es deseable.
- La app no usa reflexión, así que no le afectan el nuevo `MessageQueue` sin candados ni
  los campos `static final` que ya no se pueden modificar.

El resto no aplica: widgets, red local, SMS, contactos, audio en segundo plano,
Bluetooth, código nativo dinámico, Content Capture y Certificate Transparency (no hay
red). Las alarmas y notificaciones no cambian para el target 37. Lint ya no marca
`OldTargetApi`.

---

## D-010 Verificación de dependencias con SHA-256

**Fecha:** 2026-11-16

**Decisión:** `gradle/verification-metadata.xml` con el SHA-256 de cada artefacto,
y la distribución de Gradle fijada con `distributionSha256Sum` en el wrapper.

**Limitación honesta:** los hashes se generaron confiando en la primera descarga
("confiar en el primer uso"). Garantizan que las descargas futuras sean idénticas a las
de hoy, no que las de hoy fueran legítimas. Las firmas PGP no se verifican porque la
mayoría de los artefactos de Google Maven no están firmados.

**Al agregar o actualizar una dependencia:**
`./gradlew --write-verification-metadata sha256 :app:assembleDebug :app:assembleRelease check :core:data:assembleDebugAndroidTest`
y se revisa la diferencia del XML en el commit. Al regenerar, Gradle borra los
comentarios del archivo: hay que restaurar el que explica `trusted-artifacts`.

---

## D-011 El usuario captura los datos de su estado de cuenta; la app no los calcula

**Fecha:** 2026-11-18

**Decisión:** cada ciclo, el usuario registra en la app los datos impresos en su estado
de cuenta: fecha de corte, fecha límite, pago para no generar intereses y pago mínimo.
La app los toma como verdad para los recordatorios. No se piden PDF.

**Por qué:**
- El dato capturado ES la fuente: no hay que replicar reglas de cada banco (días
  inhábiles, MSI, centavos sobrantes) para acertar al centavo.
- El cálculo de "pago para no generar intereses" con MSI, devoluciones y pagos
  anticipados deja de ser requisito de la primera versión de tarjetas.
- No se manejan PDF con datos personales de nadie.

**Lo que la app todavía tiene que predecir:** el recordatorio "antes del corte" llega
antes de que exista el estado de cuenta de ese ciclo. Se predice la siguiente fecha de
corte y de límite a partir de los ciclos capturados (o del día de corte que el usuario
indique al dar de alta la tarjeta), y la predicción se reemplaza por el dato real cuando
el usuario lo captura.

**Cómo se verifica:** cada captura deja guardada la predicción que había para ese ciclo.
El error de predicción (días de diferencia en corte y en límite) se mide con los datos
reales de cada usuario, dentro de la propia app, en lugar de con un corpus aparte.

**Costo aceptado:** cuatro campos por tarjeta cada mes. Se mitiga con un recordatorio
"tu estado de cuenta ya debió llegar" unos días después del corte predicho.

**Reemplaza:** el punto 2 de la fase 0 (estados de cuenta de voluntarios) deja de ser
necesario para la versión 0.1.

---

## D-012 Actualizar sin perder datos: migraciones obligatorias desde la versión 1

**Fecha:** 2026-11-18

**Contexto:** el autor ya usa la app con datos reales en su teléfono. Cada módulo nuevo
se instala como actualización sobre la anterior.

**Decisión:**
- Todo cambio de esquema de Room sube la versión de la base y trae su migración
  (automática de Room cuando alcance, escrita a mano cuando no), con una prueba que
  crea la base en la versión anterior, inserta datos, migra y los compara.
  `fallbackToDestructiveMigration` queda prohibido: borraría los datos en silencio.
- Cada módulo sube `versionCode` y `versionName`, para saber qué versión está instalada.
- La llave de firma de depuración (`~/.config/.android/debug.keystore`, SHA-256
  `02:97:04:74:BC:C2:DF:67:AA:91:92:90:96:14:BF:3D:85:96:08:ED:16:38:68:51:D1:3D:53:EB:CE:70:06:31`,
  vigente hasta 2056) se respalda. Si se pierde, Android rechaza la actualización por
  firma distinta y la única salida es desinstalar, que borra los datos.

**Cómo se verifica:** las pruebas de migración en `core:data`, y la actualización real
en el teléfono conservando los movimientos capturados.

**Se revisa cuando:** exista la llave de release para la prueba cerrada en Play. Esa
llave reemplaza a la de depuración y su custodia es otro tema (Play App Signing).

---

## D-013 Módulo de tarjetas: modelo y supuestos explícitos

**Fecha:** 2026-11-18

**Decisión:**
- La tarjeta es una cuenta de PASIVO del libro más una fila en `tarjeta` (línea, día de
  corte, día límite). Comprar con tarjeta es un gasto contra el pasivo; pagarla es un
  movimiento de activo a pasivo que NO cuenta como gasto (el gasto ya se registró al
  comprar). La deuda inicial es un saldo inicial negativo contra "Saldos iniciales".
- Cada estado de cuenta capturado guarda la predicción que había para ese ciclo (D-011).
- Lo que falta pagar = pago para no generar intereses − pagos posteriores al corte.
- Recordatorios: fuera de este módulo (permiso de notificaciones, alarmas, reinicio).

**Supuestos (sin fuente; se miden con las capturas reales, ver `CalendarioTarjeta.kt`
y `SituacionTarjeta.kt`):**
- **S1.** Si el mes no tiene el día de corte, el corte cae el último día del mes.
- **S2.** El límite es la primera fecha posterior al corte con el día límite indicado.
- **S3.** No se ajusta por días inhábiles; el banco puede recorrer fechas.
- **S4.** Un pago hecho el mismo día del corte ya quedó en ese estado de cuenta y no
  cuenta para el siguiente.
- **S5.** Un estado capturado hasta 5 días antes o después del corte predicho
  corresponde a ese corte.

**Descartado:** calcular el pago para no generar intereses a partir de las compras
(requiere MSI, devoluciones y reglas de cada banco; D-011 lo vuelve innecesario).

**Cómo se verifica:** `CalendarioTarjetaTest` (casos y propiedades de 2020 a 2035),
`TarjetasTest`, `RepositorioTarjetasRoomTest` y el recorrido en emulador de
`docs/verificacion.md`. Los supuestos S1–S5 se confirman o se corrigen comparando
`corte_predicho`/`limite_predicho` con las fechas reales capturadas.

---

## D-014 Identidad visual propia en lugar del color dinámico

**Fecha:** 2026-11-19

**Contexto:** el autor eligió como referencia dos pantallas con el lenguaje visual de
un banco colombiano (su logo, su amarillo y sus cintas de colores son marca registrada).

**Decisión:**
- Paleta fija en claro y oscuro: fondo gris muy claro con tarjetas blancas; amarillo
  como color de acción con texto negro; montos en verde (ingreso) y rojo (gasto);
  modo oscuro en gris carbón con íconos naranja. Reemplaza el "color dinámico" del
  stack original (colores tomados del fondo de pantalla).
- Se toma el estilo, no la marca: ni logos, ni cintas, ni el diseño de la tarjeta del
  banco. Una app financiera que se parece a un banco confunde sobre quién la hace y
  Google Play la rechaza por suplantación.
- Contraste: el amarillo nunca es texto sobre fondo claro. En claro, los textos de
  acción son casi negros y el amarillo solo es fondo (botón principal, botón flotante,
  selección).
- Íconos de categoría: 24 vectores copiados de Material Symbols (Apache 2.0), sin la
  librería de íconos. Se asignan por nombre de categoría; las categorías nuevas usan
  un ícono genérico hasta que exista edición de categorías.
- Sin fuente propia: la del sistema con más peso en títulos y cifras. Una fuente
  incluida en el APK queda como opción si hace falta.

**Cómo se verifica:** capturas en `docs/evidencia/2026-11-19-*.png` (claro, oscuro y
hoja de captura con teclado).

**Actualización 2026-11-22 (Tinta & Papel · Flujo · Aireada Apple · Seda iOS):**
se reemplaza el acento amarillo/naranja por una identidad monocromática propia sin color
decorativo:
- **Paleta "Tinta & Papel":** fondo `#F5F5F7` / `#000000` (OLED), tarjetas `#FFFFFF` /
  `#1C1C1E`, acento primario `#111111` / `#FFFFFF`, bordes `#E5E5EA` / `#2C2C2E`. El color
  aparece únicamente en datos semánticos: ingreso/éxito `#16803C` / `#30D158`, gasto/error
  `#D92D20` / `#FF453A` y aviso `#B54708` / `#FF9F0A`.
- **Logotipo "Flujo":** ícono adaptable en `#111111` con dos arcos convergentes y punto
  central en `#FFFFFF` (zona segura `66/108` + capa `monochrome`).
- **Layout "Aireada Apple":** tarjetas planas (`0 dp` de elevación + borde `1 dp`), radios
  `20 dp` (tarjetas) y `14 dp` (botones/campos), escala tipográfica con `tnum` en cifras.
- **Motion "Seda iOS":** toque táctil `scale(0.97)` con resorte `(0.90, 500)` y háptica,
  transiciones horizontales `300 ms / 220 ms` en `:feature:nube`, saldo rodante de `360 ms`
  y los 8 Lottie JSON + `MascotaLogin` re-paleteados a monocromático, respetando
  `ANIMATOR_DURATION_SCALE == 0f`. Reemplazado por
  [D-030](#d-030-movimiento-propio-el-dinero-se-mueve-como-el-logo); los Lottie de estados
  vacíos, carga y cuenta siguen.

---

## D-015 Recordatorios con AlarmManager inexacto y plan recalculado

**Fecha:** 2026-11-19

**Decisión:**
- Tres avisos por tarjeta: un día antes del corte (9:00); dos días después del corte si
  falta capturar el estado de cuenta (19:00); tres días y un día antes de la fecha
  límite si falta pagar, con el monto exacto (9:00).
- El plan se recalcula con los datos del momento en cada ejecución: si ya pagaste, el
  aviso de pago desaparece aunque la alarma ya estuviera programada.
- Una sola alarma inexacta (`setAndAllowWhileIdle`) apunta siempre al siguiente aviso.
  Se reprograma al abrir la app, al cambiar los datos, al sonar la alarma, al reiniciar,
  al cambiar la hora o la zona horaria y al actualizar la app.
- Cada entrega se registra con hora programada y hora real (`recordatorio_entregado`):
  evita repetir avisos y es el oráculo de retraso (`herramientas/medir-recordatorios.sh`).
- Privacidad: el aviso es privado; en la pantalla de bloqueo solo se lee "Tienes un
  recordatorio de pago".
- Permisos nuevos: `POST_NOTIFICATIONS` y `RECEIVE_BOOT_COMPLETED`, agregados a la lista
  permitida de la guardia. Ninguno da red.

**Descartado:**
- WorkManager: trae su propia base Room y agrega `ACCESS_NETWORK_STATE`,
  `FOREGROUND_SERVICE` y `WAKE_LOCK` al manifiesto.
- Alarma exacta: `SCHEDULE_EXACT_ALARM` viene negado por defecto desde Android 14 y
  `USE_EXACT_ALARM` es solo para apps de alarma o calendario. Se reconsidera solo si la
  medición muestra retrasos inaceptables.

**Hallazgo:** Android asigna a la alarma inexacta una ventana de hasta **+1 hora**
(`dumpsys alarm`: `window=+1h0m0s`). Un aviso de las 9:00 puede llegar hasta las 10:00.
Para avisos de pago con días de anticipación parece aceptable; el retraso máximo
aceptable se fija con números en la decisión 3 (métricas).

**Supuesto S6:** lo comprado el día del corte entra en ese estado de cuenta.

**Cómo se verifica:** `PlanRecordatoriosTest` (12 pruebas, una de propiedades);
recorrido en emulador de `verificacion.md` §6; dos semanas de medición en el S24 FE.

---

## D-016 Pagos e ingresos fijos como plantillas que se registran con un toque

**Fecha:** 2026-11-19

**Decisión:**
- Un pago fijo (CFE, internet, predial) o un ingreso esperado (quincena, aguinaldo, PTU)
  es una **plantilla** (`recurrente`), no un movimiento. Guarda nombre, pago o ingreso,
  monto aproximado, categoría, periodicidad, fecha de inicio y próxima fecha pendiente.
- Registrar crea el movimiento con el monto, la cuenta y la fecha **reales** (el recibo de
  luz cambia cada bimestre) y avanza la próxima fecha, en una sola transacción.
  "Omitir esta vez" solo avanza la fecha. Eliminar la serie no toca los movimientos.
- Nada se registra solo: el libro solo contiene lo que el usuario confirmó.
- Periodicidades: cada N días (semanal, catorcenal), cada N meses el mismo día
  (mensual, bimestral, anual) y dos días fijos al mes (quincena: 15 y último día).
  La serie se calcula desde la fecha de inicio, así un 31 vuelve a ser 31 después de
  febrero.
- Si la fecha de alta ya pasó, la app toma la primera fecha de la serie desde hoy.
- Aviso un día antes de cada pago fijo a las 9:00, con el mismo programador de D-015.
  Los ingresos esperados no avisan.
- No hace falta saber el estado ni el municipio: el usuario captura la fecha de cada
  recibo. Sus recibos reales sirven para medir los supuestos, no para configurar.
- Nueva categoría "Impuestos y predial". La migración 3→4 la agrega a las bases
  existentes (al final del catálogo, sin duplicar).

**Supuestos:**
- S7. Si el mes no tiene el día, toca el último día del mes (igual que S1).
- S8. No se recorre por fines de semana ni días inhábiles; si la empresa paga el
  viernes antes, el usuario registra la fecha real y la serie sigue igual.

**Descartado por ahora:**
- Editar una serie (hoy: eliminar y volver a crear).
- Aviso para confirmar que llegó un ingreso.
- Sugerencias precargadas (CFE, Telmex, predial de tu municipio).
- Periodicidades fuera de la lista (por ejemplo, cada 3 meses).

**Cómo se verifica:** `RecurrentesTest` (14 pruebas, una de propiedades: la siguiente
fecha siempre es posterior y no se salta ninguna); `RecurrentesViewModelTest` (4, en la
JVM); `MigracionTest` 3→4 y `RepositorioRecurrentesRoomTest`, que compilan pero no se
han ejecutado en dispositivo (la computadora actual no soporta el emulador).

---

## D-017 Disponible real: el saldo proyectado más bajo de los próximos 30 días

**Fecha:** 2026-11-19 (revisada el mismo día tras la revisión de dos subagentes)

**Contexto:** el autor pospuso MSI (paso 4) porque todavía no lo usa; el paso 5 va antes.

**Decisión:**
- **Disponible real** = lo que se puede gastar hoy sin quedar en negativo ningún día de
  los próximos 30, contando los pagos y los ingresos que se esperan. Es el saldo
  proyectado más bajo, y nunca más que lo que hay hoy en efectivo y débito (un ingreso
  futuro no se gasta hoy).
- La primera versión ("cuentas menos lo que vence antes del próximo ingreso") se
  descartó por dos casos reales que encontró la revisión: un reembolso chico cerraba el
  plazo y escondía la renta, y la quincena de hoy sin registrar dejaba el disponible en
  rojo. La definición nueva resuelve los dos sin reglas especiales.
- Por pagar:
  - **Tarjetas:** el último estado de cuenta vencido sin pagar (si no hay uno vigente
    que ya lo incluya), lo que falta del vigente, y el estimado del primer ciclo sin
    capturar. Entre todos nunca suman más que la deuda.
  - **Pagos fijos:** cada fecha dentro de los 30 días, incluidos los vencidos sin
    registrar.
- **Línea de tiempo de 30 días:** pagos de tarjeta, pagos fijos, cortes e ingresos
  esperados, con el saldo que quedaría después de cada uno. El mismo día va primero lo
  que sale. Avisa el primer día en que no alcanzaría (nunca con fecha pasada).
- Es solo cálculo sobre los datos existentes: sin tablas nuevas ni migración.
- **Interfaz:**
  - El disponible es la cifra principal de la tarjeta de saldos. Debajo va su cuenta
    ("$X en cuentas − $Y para pagos"), el día del saldo más bajo y el acceso a los
    próximos 30 días.
  - La hoja divide lo que define el disponible de lo que viene después, y cada pago se
    puede registrar desde ahí.
  - El pago de tarjeta va sin signo y en color secundario, como en la lista de
    movimientos (diseno-finanzas, sección 4).

**Supuestos:**
- S9. Sin estado de cuenta capturado, el pago de la tarjeta se estima con la deuda que no
  cubren los estados vencido y vigente. Exagera con compras a MSI (hasta el paso 4) y se
  queda corto con las compras que todavía no se hacen.
- S10. Los pagos fijos cuentan por su monto aproximado.
- S11. Un ingreso cuya fecha ya pasó sin registrarse no se cuenta: no se sabe si llegó.
- S12. Los ingresos esperados llegan en su fecha. Si se retrasan, el disponible sale más
  alto de lo que conviene hasta registrarlos u omitirlos.

**Descartado por ahora:** proyectar más de 30 días; elegir el plazo a mano; avisos por
notificación cuando el saldo proyectado quede en negativo.

**Límites conocidos, decididos a propósito** (revisión de dos subagentes):
- Un pago fijo semanal olvidado acumula una salida vencida por semana. Es coherente con
  S10, porque cada una sigue pendiente. Si molesta, se agrupan en una fila.
- Un pago fijo cobrado con tarjeta (Netflix) cuenta como salida de débito en su fecha,
  no en la fecha límite de la tarjeta: `Recurrente` no sabe con qué se paga. Se corrige
  si se agrega esa columna.
- Si un ciclo sin capturar ya pasó su fecha límite, su estimado aparece en el siguiente
  límite y no como vencido. El total sí suma la deuda.
- Tocar una fecha futura de un pago fijo no hace nada: solo la pendiente se registra.

**Cómo se verifica:** `LineaDeTiempoTest` (21 pruebas, con los casos de la revisión). La
de propiedades comprueba que una tarjeta nunca pide más que su deuda, que el disponible
no supera lo de hoy ni ningún saldo proyectado, y que es negativo justo cuando hay
faltante. Quitar el tope por deuda la hace fallar. La revisión visual en el S24 FE sigue
pendiente.


## D-018 Respaldo cifrado con contraseña propia y exportación a CSV

**Fecha:** 2026-11-19

**Contexto:** D-006 deja la base fuera del respaldo de Google y de la transferencia entre
teléfonos, así que perder o cambiar el teléfono era perder los datos. Este paso cierra
ese hueco antes de que alguien más use la app. El autor aprobó las cinco
recomendaciones.

**Decisión:**
- **Respaldo cifrado** de toda la base: cuentas, movimientos, tarjetas, estados de
  cuenta, pagos fijos y avisos entregados.
  - La llave sale de una **contraseña del usuario**: PBKDF2-HMAC-SHA256 con 600 000
    vueltas (la cifra de OWASP) y sal aleatoria. El cifrado es AES-256-GCM. No se usa una
    llave del Keystore porque muere con el teléfono, que es justo el caso a cubrir.
  - Contraseña de 8 caracteres o más, escrita dos veces. Si se olvida, ese respaldo no se
    puede abrir: no hay servidor ni recuperación.
  - Formato propio: `"FINANZAS"`, la versión del formato, las vueltas, la sal, el IV y el
    contenido cifrado. El encabezado va autenticado, así que cualquier byte cambiado se
    detecta. Las vueltas se aceptan solo entre 100 000 y 10 millones, para que un archivo
    manipulado no congele la app.
  - Adentro va una base SQLite completa con el esquema actual. Se arma copiando las filas
    dentro de una transacción, porque el archivo de Room solo, en modo WAL, no trae los
    cambios recientes. `VACUUM INTO` lo resolvería, pero llega hasta Android 11 y el mínimo
    de la app es Android 8.
- **Restaurar:**
  - Revisa la integridad (`PRAGMA integrity_check`) y la versión del esquema.
  - Rechaza un respaldo de una versión más nueva de la app.
  - Migra con las migraciones de Room un respaldo de una versión anterior.
  - Reemplaza **todo** en una sola transacción: o queda el respaldo completo o no cambia
    nada. Las pantallas abiertas se actualizan solas.
  - Pide confirmar con un botón rojo, "Reemplazar mis datos".
- **Exportar a CSV:**
  - Es para leer en Excel o Google Sheets, no para recuperar datos.
  - Una fila por movimiento: fecha, tipo, descripción, cuenta, categoría o destino (la tarjeta pagada o la cuenta que recibe) y monto.
  - UTF-8 con BOM, coma como separador y punto decimal.
  - Los textos que empiezan con `= + - @` llevan un apóstrofo delante para que Excel no los
    ejecute como fórmula (inyección de CSV de OWASP). Eso importará cuando las
    descripciones lleguen de notificaciones del banco.
  - La app avisa que el archivo va sin cifrar.
- Los archivos se eligen con el **selector de Android** (Storage Access Framework): el
  usuario guarda en Descargas, Drive o donde quiera. **Sin permisos nuevos**: ni
  almacenamiento ni internet.
- Sin respaldos automáticos: sin internet no hay a dónde mandarlos solos. La app muestra la
  fecha del último respaldo y, si no hay ninguno, avisa que se pierden los datos con el
  teléfono.
- Acceso desde un menú de tres puntos en la barra superior; no toca el camino corto de
  registro.
- Sin dependencias nuevas: todo el cifrado viene en Android.

**Descartado:**
- Argon2id: resiste mejor la fuerza bruta con tarjetas gráficas, pero necesita una
  librería nativa.
- Respaldos automáticos a una carpeta: seguirían en el mismo teléfono.
- Un respaldo automático de lo actual antes de restaurar: más complejidad. Hoy lo cubre el
  aviso de confirmación.
- Mostrar u ocultar la contraseña mientras se escribe: lo cubre escribirla dos veces.

**Límites conocidos:**
- Todo en memoria: un respaldo de decenas de MB necesitaría flujos. Hoy pesa kilobytes.
- Mientras se restaura, el archivo descifrado vive unos segundos en la carpeta privada de la
  app y se borra al terminar, igual de protegido que la base, que tampoco está cifrada
  (SQLCipher se decide con el modelo de amenazas). Si el proceso muere a mitad, queda ahí
  hasta el siguiente arranque de la app, que lo borra.
- Restaurar un respaldo viejo reemplaza también el registro de avisos entregados: puede
  repetirse un aviso de hoy o de ayer que ya se había mostrado. Se acepta; conservar las
  entregas recientes complicaría la restauración por un aviso duplicado.
- La contraseña pasa por un `String` de Compose y no se puede borrar de memoria a mano.

**Cómo se verifica:**
- `ExportacionCsvTest`: 6 pruebas, entre ellas acentos, comillas, saltos de línea y fórmulas.
- `CifradoRespaldoTest`: 9 pruebas en la JVM. Cubre la ida y vuelta con las vueltas reales,
  la contraseña equivocada, un byte cambiado en el encabezado, en el contenido y en la
  etiqueta, un archivo cortado, un archivo que no es respaldo, las vueltas fuera de rango y
  una versión nueva del formato.
- `RespaldoTest`: 7 pruebas en el S24 FE.
  - El **simulacro**: respaldar, cambiar datos, restaurar y comparar fila por fila.
  - Las pantallas abiertas se actualizan.
  - Con contraseña equivocada o una base inválida no cambia nada.
  - Un respaldo de la versión 3 se migra.
  - Un respaldo de una versión más nueva se rechaza.
  - No quedan temporales sin cifrar.
- `RespaldoViewModelTest`: 8 pruebas.

**Revisión de un subagente (2026-11-19)** con las skills code-review-and-quality,
security-and-hardening, test-driven-development, diseno-finanzas, impeccable y
accessibility-engineering. No encontró nada grave. Lo que se corrigió:
- Un respaldo fallido dejaba un archivo vacío en el destino. Ahora se borra y se avisa;
  también si Android cerró la app mientras se elegía la carpeta.
- Los contadores de ids (`sqlite_sequence`) no viajaban en el respaldo. En un teléfono
  nuevo se habrían reusado ids de lo borrado.
- Los temporales descifrados se borran también al arrancar, y la copia se cierra ante
  cualquier error.
- La base de la app y las copias de respaldo comparten la configuración de Room, para que
  una migración manual futura no falte al restaurar.
- Quitar la autenticación del encabezado no lo detectaba ninguna prueba. Ahora hay una que
  arma el mismo sobre con y sin ella; quitar `updateAAD` la hace fallar.
- El CSV tiene prueba para textos que empiezan con tabulador o retorno.
- El aviso de la hoja ya no queda viejo al reabrirla.
- TalkBack anuncia los errores de los campos.


## D-019 Editar movimientos y transferir entre cuentas propias

**Fecha:** 2026-11-19

**Decisión:**
- **Transferencia** = dinero que pasa entre dos cuentas propias de efectivo o débito
  (retirar del cajero, mover a otra cuenta). Baja el origen y sube el destino. No es gasto
  ni ingreso y no cambia el total en cuentas ni el disponible real. Pasar dinero a una
  tarjeta sigue siendo un pago de tarjeta (D-013), no una transferencia.
  - Se abre con "Transferir", junto a "Agregar cuenta". Solo aparece con dos cuentas o
    más; no toca el camino corto de registro.
  - En la lista va sin signo y en color secundario (`diseno-finanzas`, sección 4), con
    "Débito → Efectivo" debajo. En el CSV, la cuenta es el origen y la columna "Categoría
    o destino" el destino.
- **Editar** = tocar un gasto, ingreso o transferencia abre su formulario con los datos.
  - Al guardar se reemplazan fecha, nota y asientos en una transacción.
  - El movimiento conserva su id y su lugar entre los del mismo día (`creado_en` no
    cambia).
  - Si el movimiento ya se borró, falla sin crear asientos sueltos.
  - Al editar no aparece el teclado solo: lo que se corrige puede ser la categoría.
  - "Eliminar" queda dentro del formulario y pide la misma confirmación de siempre.
- Los saldos iniciales y los pagos de tarjeta siguen sin editarse: tocarlos ofrece
  eliminar, como antes. Un pago de tarjeta tiene su propio diálogo y editarlo cambiaría
  la situación del ciclo; se agrega si hace falta.

**Cómo se verifica:**
- `TransferenciaTest`: 5 pruebas, una de propiedades: una transferencia nunca cambia el
  total en cuentas.
- `RepositorioLibroRoomTest`: 3 pruebas nuevas en el S24 FE.
  - Editar conserva el id y el lugar, y no deja asientos del original.
  - Si falla, no cambia nada.
  - No se puede editar un movimiento borrado.
- `MovimientosViewModelTest`: 10 pruebas.

**Tras la revisión del subagente:**
- Al editar, la cuenta o categoría archivada del movimiento sigue disponible y se conserva.
- Una "transferencia" que toca una tarjeta (disposición de efectivo) no se abre en el
  formulario de transferencia; solo se puede eliminar.
- La fila se lee "de Débito a Efectivo" con TalkBack, en lugar de "flecha derecha".
- La hoja de captura y el diálogo de transferencia dicen "Editar" al editar.

---

## D-020 Distribución nube opcional y aislada de la app privada

**Fecha:** 2026-11-21

**Contexto:** el proyecto escolar (Hito 1) pide autenticación con Firebase Auth (correo y
contraseña siguiendo OWASP) y un catálogo conectado a un backend Spring Boot, mientras que
la app personal del autor es offline por diseño (D-005) y ya tiene datos reales en su S24 FE.

**Decisión:**
- Dos `productFlavors` en `:app` bajo la dimensión `distribucion`:
  - `privada` (por omisión): conserva exactamente los paquetes anteriores
    (`io.github.joako601.finanzas`, `.debug` y `.pruebas`) para actualizar sobre la app del
    autor sin perder datos. Sin permiso `INTERNET`, sin código ni dependencias de Firebase, y
    visualmente idéntica a antes.
  - `nube`: usa `applicationIdSuffix = ".nube"` (`….nube`, `….nube.debug`), así convive en el
    mismo teléfono sin tocar la base de la privada. Agrega el acceso "Cuenta y catálogo" en el
    menú superior mediante `ContenidoApp.kt` por flavor, sin acoplar `app/src/main` a Firebase.
- Nuevo módulo `:feature:nube`, consumido únicamente con `nubeImplementation(project(":feature:nube"))`.
  Tiene prohibido depender de `:core:data`, así no puede abrir la base Room del usuario.
- Guardia de dependencias (`gradle/guardia-dependencias.gradle.kts`, enganchada a `check`):
  falla si el classpath de ejecución de `:core:domain`, `:core:data` o cualquier variante
  `privada*` de `:app` incluye librerías de red/nube (`com.google.firebase`,
  `com.google.android.gms`, `okhttp`, `retrofit`, `ktor`, etc.) o `:feature:nube`, y falla si
  `:feature:nube` depende de `:core:data`. Compatible con la caché de configuración.
- Guardia de permisos por flavor: `privada` mantiene exactamente la lista de D-005/D-015.
  `nube` suma solo `android.permission.INTERNET` (declarado únicamente en
  `app/src/nube/AndroidManifest.xml`) y `android.permission.ACCESS_NETWORK_STATE` (que agrega
  `firebase-auth`). `com.google.android.recaptcha` (transitiva de `firebase-auth`) inyectaba
  `com.google.android.providers.gsf.permission.READ_GSERVICES`; se retiró con
  `tools:node="remove"` en `app/src/nube/AndroidManifest.xml` porque no hace falta para
  correo/contraseña y amplía superficie de privacidad.
- Firebase mínimo: solo `firebase-auth` vía `firebase-bom` `35.2.0` (sin Analytics,
  Crashlytics ni Messaging). Se desactiva `FirebaseInitProvider` con `tools:node="remove"` y se
  inicializa a mano con `FirebaseOptions` leídas de `firebase.properties` (en `.gitignore`;
  plantilla en `firebase.properties.ejemplo`). Si falta el archivo, `nube` compila igual y
  muestra un aviso en lugar de cerrarse.
- Política de red (`network_security_config`) solo en `nube`: release exige HTTPS
  (`cleartextTrafficPermitted="false"`); `nubeDebug` permite HTTP únicamente hacia `10.0.2.2`
  y `localhost` para pruebas con el backend local.
- Autenticación siguiendo OWASP: en login, cualquier error de correo/contraseña converge en
  `ResultadoLogin.CredencialesInvalidas` (sin revelar si el correo existe); en recuperación,
  `ERROR_USER_NOT_FOUND` responde `ResultadoRecuperacion.Enviado` por la misma razón.

**Límite honesto:** en Android el permiso `INTERNET` se concede a todo el proceso de la app,
no por módulo. En la distribución `nube`, si alguien agregara un `URL.openConnection()` en
`:core:data`, el sistema operativo no lo bloquearía. La separación evita acoplamiento y
garantiza que la distribución `privada` siga físicamente sin permiso ni librerías de red.

**Cómo se verifica:** `./gradlew check :app:assemblePrivadaRelease :app:assembleNubeDebug`,
`aapt2 dump permissions` sobre ambos APK y la contraprueba en `docs/verificacion.md` §2b.

---

## D-021 Navegación interna de `:feature:nube` con estado propio en lugar de Navigation Compose

**Fecha:** 2026-11-21

**Decisión:** la navegación dentro de `SeccionNube` usa un `enum class RutaNube` (`LOGIN`,
`REGISTRO`, `CATALOGO`) con `when`, `rememberSaveable` y `BackHandler`, en lugar de
Navigation Compose. La recuperación de contraseña es un diálogo (`DialogoRecuperar`) desde
Login, y el cambio entre sin sesión y catálogo reacciona directamente a `EstadoSesion`.

**Por qué:**
- Solo hay tres destinos y un diálogo: un `when` sobre el estado de sesión se lee entero en un
  archivo (`SeccionNube.kt`), evita inconsistencias entre el back stack y el estado de Firebase
  (al cerrar sesión vuelves a Login automáticamente) y es trivial de probar.
- No agrega Navigation Compose ni decenas de artefactos nuevos en `verification-metadata.xml`
  (coherente con D-008).

**Descartado:** Navigation Compose y Navigation 3; se reconsideran cuando la sección tenga
flujos profundos con argumentos o enlaces profundos.

**Cómo se verifica:** pruebas en la JVM de `RepositorioSesionTest` y compilación de las
cuatro carpetas independientes (`login/`, `registro/`, `recuperar/`, `catalogo/`).

---

## D-022 Kren 1.0: compras a meses sin intereses y cierre de la versión

**Fecha:** 2026-11-25

**Decisión (MSI):** una compra a meses es un gasto con tarjeta como cualquier otro más una
columna nullable `movimiento.meses` (3, 6, 9, 12, 18 o 24). Base v6 con `AutoMigration(5, 6)`:
todo lo anterior queda como compra de contado. El respaldo copia tablas y columnas de forma
genérica, así que la columna viaja sin código extra (probado en el simulacro de `RespaldoTest`).
`CompraAMeses` calcula lo facturado como piso de total·n/meses en centavos (la última
mensualidad completa el total exacto) y la línea de tiempo estima el pago de un ciclo sin
estado capturado como la deuda menos lo que ese corte todavía no factura (antes S9 exageraba).
Un estado de cuenta capturado sigue siendo la verdad: ya trae la mensualidad.

**Supuesto S13:** cada corte en o después de la compra factura una mensualidad (una compra el
mismo día del corte entra en ese corte). Si un banco la difiere un mes, la app adelanta una.

**Por qué no una tabla `compra_msi`:** un plazo por movimiento es 1:1 con el movimiento; una
tabla aparte pedía DAO, repositorio y borrado en cascada para guardar un solo entero.

**Resto de la 1.0 (sin cambio de esquema):**
- Bienvenida del Día 1: tres pasos que abren los diálogos existentes; solo con historial vacío
  y una vez (marca en preferencias `privacidad`).
- Búsqueda y filtros en Inicio: filtran en memoria el historial que ya se leyó (ninguna
  consulta nueva). Sin tipo elegido el total es el neto (ingresos − gastos).
- Privacidad y seguridad: modo discreto (`LocalMontosOcultos`), `FLAG_SECURE`, bloqueo con
  `KeyguardManager.createConfirmDeviceCredentialIntent` (sin dependencias ni permisos nuevos;
  30 s de gracia para no pedir el PIN al volver del selector de archivos) y borrar todos los
  datos (`Respaldo.borrarTodo` en una transacción + catálogo inicial; los contadores de ids no
  se reinician).
- Cuentas y tarjetas: archivar y reactivar con el campo `archivada` existente; nunca deja sin
  efectivo ni débito activos y avisa el saldo o la deuda que deja de contar. La "cuenta
  predeterminada" es la misma preferencia de la última cuenta usada.

## D-023 Base v7: una sola migración para Análisis, tarjetas, pagos fijos y Metas

**Fecha:** 2026-11-25

**Decisión:** `AutoMigration(6, 7)` con solo columnas nulas y una tabla vacía, agrupando lo
que piden las tandas 2 y 3 para no migrar dos veces:
- `tarjeta.tasa_anual`: la tasa que el usuario elige al simular un pago queda guardada en
  la tarjeta (antes vivía en memoria y se perdía al cerrar). Nula = referencia de México.
- `recurrente.cuenta_id` (FK RESTRICT, las cuentas se archivan, no se borran): cuenta
  preferida de un pago o cobro fijo; se preselecciona al registrar. Nula = se elige al registrar.
- `cuenta.icono`: ícono local de una categoría propia (Tanda 3); nulo = se deduce del nombre.
- `aporte_meta (meta_id, fecha, centavos)` con CASCADE: historial de aportes y retiros
  **solo desde la v7**. Lo apartado antes ya está sumado en `meta_ahorro.apartado_centavos`
  y no se reconstruye (decisión del autor: no modificar lo existente).

**Supuesto S14 (D-017):** un pago fijo cuya cuenta preferida es una tarjeta (cargo
domiciliado) aparece en la línea de tiempo pero no resta del efectivo en su fecha: se paga
después con la tarjeta. Si el corte aún no se captura, el pago estimado de la tarjeta puede
quedarse corto por ese cargo, igual que en S9.

**Análisis:** periodos Mes (con flechas al mes anterior), 30 días y 3 meses. Las flechas
mueven flujo y categorías; la curva de liquidez siempre termina hoy porque proyecta el futuro.
La comparación usa el periodo anterior del mismo largo (en meses, los mismos primeros días
del mes anterior). Patrimonio neto = efectivo y débito − deuda de tarjetas activas.

**Respaldo:** copia la base completa y la migra al restaurar, así que un respaldo v6 se
restaura en la v7 sin código extra (probado en `MigracionTest.de_6_a_7…`).

## D-024 Tanda 3: Metas, ahorro y Perfil sin cambio de esquema

**Fecha:** 2026-11-26

**Decisión:** todo usa la base v7 de D-023; ninguna migración nueva.
- **Historial de aportes:** `MetasDao` pasa a clase abstracta para tener `moverApartado`
  con `@Transaction` (como `LibroDao`): el apartado y su anotación se guardan juntos o no se
  guarda ninguno. Solo hay historial desde la v7.
- **Retirar y registrar gasto:** el retiro se guarda y la captura de Inicio se abre con el
  monto y el nombre de la meta como nota; el usuario elige cuenta y categoría. No es un
  movimiento automático: el apartado es virtual y el dinero real ya está en una cuenta.
- **Topes:** historial de 3 meses comparado contra el tope de **hoy** (el límite de cada
  mes no se guarda; si importa, sería una tabla nueva). "Fuera de topes" = gastos del mes en
  categorías sin tope. El aviso de la captura aparece desde el 80 % del tope o al pasarlo;
  al editar no cuenta el mismo movimiento dos veces.
- **Categorías propias:** son cuentas GASTO/INGRESO como las del catálogo (partida doble
  intacta). `cuenta.icono` guarda una **clave** ("salud"), no el id del recurso, que cambia
  entre compilaciones. Nombre repetido en el mismo tipo se rechaza, incluso archivado.
- **Tema:** Sistema/Claro/Oscuro en preferencias `apariencia` (sobrevive a "Borrar datos");
  las barras del sistema siguen al tema elegido.
- **Horas de aviso:** mañana y noche elegibles en `finanzas_avisos` (se reinician con
  "Borrar datos"); `PlanRecordatorios.calcular` recibe `HorasAviso` y al cambiarlas se
  reprograma la alarma.

---

## D-025 Pestaña Mercado: datos públicos en caché y cálculos locales

**Fecha:** 2026-11-26

**Contexto:** la distribución nube ya traía divisas y un catálogo de productos detrás del
login, en una pantalla aparte. Se quería una 5.ª pestaña con datos públicos de México que
sirva sin red y que se mezcle con el libro sin mandar datos personales al servidor.

**Decisión:**
- **Sin endpoint agregado ni ETag:** la app compone `/divisas/actual`, `/indicadores/actual`,
  `/calendario/inhabiles` y `/productos`. Una parte que falla conserva la anterior. Caché JSON
  en `noBackupFilesDir/mercado` con el `uid` adentro (otra cuenta la invalida) y escritura
  atómica. Espera de 15 minutos entre llamadas no forzadas.
- **Sin WorkManager:** Mercado se actualiza solo con la app al frente; las alertas de tipo de
  cambio se evalúan en ese momento y avisan una vez al cruzar el umbral.
- **Cerrar sesión a propósito** borra caché y alertas, y la pestaña desaparece. Una sesión
  que se cae por fuera conserva los datos e invita a entrar de nuevo. "Borrar datos locales"
  también elimina las alertas.
- **Días inhábiles:** solo mueven la fecha predicha de una tarjeta, y el usuario elige día
  hábil anterior o siguiente; los avisos de pago salen del estado capturado (D-011).
- **Cálculos en el teléfono:** tarjeta contra CETES, MSI contra CETES y el comparador de
  tarjetas viven en `:core:domain`. `:feature:nube` depende de `:core:domain` (puro) pero
  sigue sin ver `:core:data` (D-020); el uso propio (gasto de 3 meses, deuda y tasa) lo
  calcula `:app` y lo pasa a la pestaña. Nada del libro se envía.
- **Comparador solo con productos verificados:** el backend marca cada producto con
  `verificado` (migración V3, por defecto `false`); la app solo compara esos. Una respuesta o
  caché sin el campo cuenta como no verificado. Con el catálogo de ejemplo el comparador no
  aparece.
- **La pantalla de catálogo de la nube se elimina:** con sesión, la sección nube lleva a la
  app, donde está la pestaña Mercado.

**Consecuencias:** sin red se ve lo último guardado con su antigüedad. Las alertas no avisan
con la app cerrada. El comparador queda oculto hasta que se marque como verificada al
menos una tarjeta de crédito.

---

## D-026 Una sola distribución: la nube

**Fecha:** 2026-11-30

**Reemplaza:** la parte de D-005 que prohíbe `INTERNET` en la app y las dos distribuciones de D-020.

**Contexto:** mantener `privada` y `nube` duplicaba el punto de entrada (`ContenidoApp`,
`fuenteDatosPublicos`), las tareas de build, el CI, el script de instalación y las pruebas,
y obligaba a que cada pantalla aceptara "no hay cuenta" como caso aparte. Mercado, el
catálogo, el asistente y el login ya solo existían en la nube.

**Decisión:**
- `:app` deja de tener *product flavors*. `:feature:nube` entra con `implementation`.
- El paquete sigue siendo `io.github.joako601.finanzas.nube` (y `.nube.debug`), así la app
  que ya está instalada se actualiza sin perder su base. La antigua privada
  (`io.github.joako601.finanzas`) queda instalada aparte y sin actualizaciones.
- Se mantienen las guardias que siguen protegiendo algo: `verificarPermisos*` (con
  `INTERNET` y `ACCESS_NETWORK_STATE` permitidos), y `verificarDependencias` en `:core:*` y
  `:feature:nube`. Así la red sigue viviendo solo en `:feature:nube`, y ese módulo sigue
  sin ver `:core:data` (D-020).
- "Usar sin cuenta" sigue existiendo: la base financiera nunca sale del teléfono.

**Descartado:** conservar la privada como variante oculta, porque es el mismo costo de
mantenimiento sin nadie que la use.

**Consecuencias:** cualquier dependencia puede pedir red en `:app` sin que falle el build;
la revisión y la guardia de `:core:*` lo cubren. Se verifica con
`./gradlew check :app:assembleRelease`.

---

## D-027 Captura automática desde los avisos del banco

**Fecha:** 2026-12-02

**Contexto:** el registrador de la fase 0 juntó 35 avisos reales en 12 días (2026-11-20 a
2026-12-02) sin que el ahorro de batería cortara el servicio. El autor confirmó que todos
sus movimientos llegaron como aviso. Por banco:
- **Nu:** compras, transferencias recibidas y enviadas, todas en el canal
  `NUBANK_NOTIFICATION_CHANNEL_TRANSACTION_UPDATES` con texto fijo. Las promociones van por
  otros canales. Hay resúmenes de grupo sin texto. Una compra se avisó una hora después,
  pero el texto trae la fecha y hora de la compra.
- **Mercado Pago:** la cuenta del autor es argentina (montos `$ 200.000`); promociones y
  depósitos llegan por el mismo canal.
- **BBVA:** no está instalada en el teléfono; sin datos.
- No hubo rechazos ni devoluciones, así que no se conoce su formato.

**Decisión:**
- `LectorAvisos` (`:core:domain`) convierte un aviso en `AvisoBancario`. Nu se lee con los
  formatos verificados y solo en su canal de movimientos; un texto que no cuadra no se
  adivina. Cualquier otra app que el usuario active se lee de forma genérica, **sin
  verificar**: pide un monto en formato mexicano y una palabra de movimiento, y descarta
  promociones, rechazos y códigos.
- `ServicioLecturaBancos` (`NotificationListenerService`) guarda la sugerencia en la tabla
  `aviso_pendiente` (base versión 8, migración automática). Del aviso solo se guardan monto,
  comercio, fecha y si está verificado, nunca el texto. De las apps que no se leen solo se
  recuerda el nombre, y solo si su aviso menciona un monto en pesos, para poder activarlas
  en Perfil → Privacidad → Leer avisos de bancos. Nu aparece siempre.
- Nada entra al libro sin confirmar: Inicio muestra los pendientes; tocar uno abre la hoja
  de registro llena (categoría adivinada por el comercio con el mismo intérprete de la voz)
  y la ✕ lo descarta. La cuenta con que se guarda se recuerda para ese banco.
- Kren no manda una notificación propia por cada sugerencia: el banco ya avisó.

**Descartado:** guardar el movimiento directo (un error en el formato ensuciaría el libro);
una lista fija de paquetes de bancos mexicanos (nombres sin verificar; el usuario elige de
las apps que de verdad le mandan avisos); Mercado Pago como banco verificado (la cuenta
observada no es mexicana).

**Consecuencias:** si Nu cambia su texto, sus avisos dejan de sugerir movimientos, pero no
se registra nada falso. Rechazos y devoluciones quedan pendientes hasta ver su formato.
Pruebas: 12 del lector con los avisos reales (nombres cambiados), 1 del ViewModel y la
migración 7→8.

---

## D-028 Desbloqueo con BiometricPrompt y modo discreto en toda la app

**Fecha:** 2026-12-02

**Contexto:** el bloqueo de la 1.0 usaba `KeyguardManager.createConfirmDeviceCredentialIntent`
para no sumar dependencias ni permisos. Esa pantalla es otra Activity: tapa el splash y
manda al usuario fuera de Kren para confirmar. `androidx.biometric` 1.1.0 ya llegaba como
transitiva de `credentials-play-services-auth`, y sus permisos se quitaban del manifiesto.
El modo discreto solo cubría Inicio y Mercado: Análisis, Metas y el diálogo de archivar una
cuenta mostraban los montos con el ojo cerrado.

**Decisión:**
- `MainActivity` pasa a `FragmentActivity` y pide `BiometricPrompt` con
  `BIOMETRIC_STRONG or DEVICE_CREDENTIAL` (en Android 9 y 10, `BIOMETRIC_WEAK or
  DEVICE_CREDENTIAL`, porque el sistema rechaza la otra combinación). La hoja aparece encima
  del splash. Se declara la misma versión 1.1.0 que ya estaba verificada. En Android 8 sigue
  la pantalla de `KeyguardManager`: ahí la librería muestra su propio diálogo de huella, que
  exige un tema AppCompat que Kren no usa. Si la app se va al fondo antes de pedir la huella,
  no se llama a `authenticate` (la librería la ignoraría sin avisar) y tocar el logo la pide.
- Se aceptan `USE_BIOMETRIC` y `USE_FINGERPRINT` en la guardia de permisos: son permisos
  normales que permiten pedir la hoja del sistema, no leer la huella.
- `LocalMontosOcultos` se provee una vez para todas las pestañas y el ojo está en Inicio,
  Análisis y Metas (`BotonModoDiscreto`). Doble toque sobre el disponible de Inicio también
  lo alterna (solo gesto; TalkBack usa el botón).
- Atrás predictivo activado (`enableOnBackInvokedCallback`): cada `BackHandler` se activa solo
  cuando hay algo que cerrar; salir de la app lo hace el sistema.

**Consecuencias:** un permiso más en el APK que se explica arriba. Con el ojo cerrado aún se
ve el color de error de un monto negativo y el signo "−" del patrimonio neto, igual que en
Inicio desde la 1.0.

## D-029 Escanear tickets, recibos y estados de cuenta en el teléfono

**Fecha:** 2026-12-08

**Contexto:** capturar a mano un ticket, un recibo de luz o el estado de cuenta de la tarjeta
es lo más lento de llevar las cuentas. Los formularios ya se llenan desde código (avisos del
banco, dictado), así que solo falta leer la foto.

**Decisión:**
- ML Kit de Google, en sus versiones que baja Play Services (no van en el APK): escáner de
  documentos (recorta y endereza; no pide permiso de cámara), lectura de texto y lectura del
  QR de las facturas CFDI. Todo corre en el teléfono: la foto y el texto no salen de él.
- Solo en `:app`: la guardia de dependencias prohíbe Play Services en `:core:*`. El dominio
  recibe renglones de texto con su posición y no sabe de ML Kit.
- Primero se juntan textos reales de tickets en el S24 y después se escriben las pruebas del
  lector con ellos (como en D-027), para no calibrar contra formatos inventados.
- La foto del ticket se guarda en `filesDir/tickets/{id}.jpg`, reducida. No hay columna nueva:
  que exista el archivo es lo que dice que hay foto. No entra al respaldo y se borra al
  restaurar uno, porque los ids del respaldo pueden ser de movimientos distintos.

**Consecuencias:** ML Kit manda a Google datos de uso (modelo del teléfono, versión de la app,
tiempos de lectura), no imágenes ni texto. Hay que declararlo en "Seguridad de los datos" de
Play. Si Play Services no está o el modelo aún se descarga, el escaneo avisa que no pudo leer y
la captura a mano sigue igual.

**Estado al 2026-12-22:** el escaneo funciona solo con tickets: `leerComprobante` llena monto,
fecha y comercio en la hoja de captura. No se construyeron la lectura de recibos y estados de
cuenta ni guardar la foto en `filesDir/tickets/`: hoy Kren lee la foto, no guarda copia y borra
el archivo temporal que entrega el escáner.

## D-030 Movimiento propio: el dinero se mueve como el logo

**Fecha:** 2026-12-14

**Contexto:** las animaciones eran las de cualquier app: una sola curva para todo, fundido con
deslizamiento al cambiar de pestaña, `scale(0.97)` en cada toque, el saldo contando desde $0 y
una palomita de 120 dp que tapaba el saldo justo cuando cambiaba.

**Decisión:** el logo (lo que sale, lo que entra y tu saldo en medio) es la gramática de todo el
movimiento. Cuatro reglas:

1. **La dirección significa algo.** Lo que sale se va por la derecha y lo que entra llega por la
   izquierda. Nada más viaja en horizontal: pestañas, pasos y subpantallas se mueven en vertical.
2. **El monto pesa.** Recorrido, velocidad y vibración salen de `Dinero.pesoFrenteA`
   (logarítmico: $30 frente a $27,000 pesa 0.02; $8,000, 0.74).
3. **La tinta se estira.** Toda selección es una mancha (`Tinta`) que se alarga y se recoge. El
   modo discreto tapa los montos con barras de tinta del mismo largo.
4. **Nunca una cifra falsa ni un adorno.** Solo ruedan los dígitos que cambian. Hay una sola
   celebración: al cumplir una meta, su barra se vuelve el logo.

**Detalles que importan al tocar este código:**

- `DineroEnCamino` coordina la hoja de captura, la píldora, la cifra y la fila. El movimiento ya
  está guardado cuando empieza a verse: la animación nunca decide si algo se guardó.
- La hoja de captura es otra ventana. Al guardar se le toma una foto y la capa de la app la
  dibuja bajando mientras el botón se vuelve píldora.
- La línea que divide la tarjeta de Inicio (`Horizonte`) son los próximos 30 días. Sus saldos
  salen de `LineaDeTiempo.saldoPorDia`, los mismos de Análisis.
- Los resortes no revisan *Quitar animaciones*: con la escala del sistema en 0, Compose los
  termina en el primer cuadro. Las esperas (`delay`) sí tienen que revisarlo.

**Alternativas descartadas:** más Lottie (no conocen el monto ni dónde está la cifra) y la
librería de movimiento de Material 3 Expressive (otra vez el ritmo de todas las apps).

**Cómo se verifica:** pruebas en la JVM de lo que se calcula (`PesoTest`, `PasoDeDigitoTest`,
`FilasVivasTest`, `LineaDeTiempoTest`). El ritmo y la vibración solo se comprueban en el teléfono.

## D-031 Gráficas propias en Análisis y color por categoría

**Fecha:** 2026-12-14

**Contexto:** las cuatro tarjetas de Análisis dibujaban lo de cualquier app: una curva suave
para el saldo, una barra partida para el flujo, barras horizontales para categorías y solo
texto para el patrimonio. La curva inventaba subidas graduales que no ocurren (el saldo cambia
de golpe el día de la nómina) y las barras negras y grises no decían qué categoría era cuál.

**Decisión:** se aprobaron en un laboratorio interactivo cuatro dibujos nuevos. Las tarjetas,
su orden, sus textos y sus toques no cambian; solo el dibujo.

1. **Horizonte** (saldo): lo que ya pasó es una masa de tinta, escalón por día; lo que viene
   son rayas, una por día. El cero siempre está y bajo cero todo es rojo. Los pagos e ingresos
   grandes llevan nombre y monto; un círculo hueco marca el día más bajo.
2. **Reloj** (flujo): los días del periodo dan la vuelta. Lo que entra apunta hacia adentro
   (verde) y lo que sale hacia afuera (tinta), con largo en raíz cuadrada para que un café se
   vea junto a la renta. Se gira el dedo sobre el aro; solo el aro atrapa el gesto. En reposo,
   el centro cuenta los días sin gastar desde el primer registro.
3. **Cien puntos** (categorías): cada punto es el 1% del dinero que tenías. Los llenos llevan
   el color de su categoría; los huecos siguen siendo tuyos.
4. **Escalera** (patrimonio): hasta seis cierres de mes y hoy. Verde si subiste, rojo si bajaste.

**Excepción a "cero color decorativo":** en la tarjeta de categorías el color es un dato. Es
fijo por categoría (por su ícono), no por su lugar en la lista, y el círculo del ícono lleva el
mismo color. La paleta (`ColoresCategoria.kt`) evita el rojo de gasto, el verde de ingreso y el
naranja de aviso. No se usa en ninguna otra pantalla.

**Detalles que importan al tocar este código:**

- `CalculadorAnalisis` da `flujoDiario` (la semana en *Hoy*, el mes completo en *Mes*),
  `primerRegistro` y `patrimonioMensual`.
- El patrimonio de cada cierre es el de hoy deshecho hacia atrás. Un saldo inicial (contra
  capital) no se deshace: lo tenías antes de darlo de alta, así que dar de alta una cuenta no
  sube un escalón.
- En el Horizonte los próximos 30 días ocupan al menos el 45% del ancho y cada raya es más
  angosta que su hueco: con 90 días de historia, las rayas juntas se veían como un bloque blanco
  en modo oscuro.
- La escala de la escalera nunca baja de $500 ni del 4% del patrimonio: un cambio mínimo se ve
  como un escalón bajo, no como un salto.

**Alternativas descartadas:** un diagrama tipo Sankey para categorías (difícil de leer en un
teléfono) y dos barras para el patrimonio (no decían si vas avanzando).

## D-032 Eliminar un gasto o ingreso es rasgar su ticket

**Fecha:** 2026-12-15

**Contexto:** confirmar que se borra un gasto o un ingreso usaba el diálogo estándar: cuatro
renglones y dos botones del mismo peso. Servía igual para borrar una foto que para borrar la renta.

**Decisión:** de seis propuestas en un prototipo se eligió *El ticket* (`TicketEliminar`). El
movimiento aparece impreso como recibo (categoría, nota, fecha, cuenta y total con su signo). Se
jala el talón hacia abajo y la línea perforada se rompe, con una vibración por tramo. Si se suelta
antes, el talón regresa. Un toque en el talón (o TalkBack) también lo rasga. "Conservar", tocar
fuera o Atrás cancelan. El papel es blanco también en modo oscuro.

**Alcance:** solo cambia la pregunta. Lo de antes (fila → hoja de edición → Eliminar) y lo de
después (el dinero regresa al saldo desde la fila y sale "Deshacer") no cambian. Saldos
iniciales, transferencias y pagos a tarjeta siguen con `DialogoConfirmarEliminar`, igual que
topes, metas y pagos fijos.

## D-033 El tutorial es un cuaderno en tinta

**Fecha:** 2026-12-17

**Contexto:** la bienvenida del Día 1 eran cuatro pasos con barra de progreso de Material,
título, párrafo y botones. Se veía genérica y no explicaba las pestañas.

**Decisión:** de tres direcciones probadas en un laboratorio (recibo que se arma, horizonte vivo
y cuaderno), se eligió el **cuaderno en tinta**. Son 11 hojas que se pasan hacia arriba: una
pregunta ("¿Cuánto puedo gastar hoy?"), las cuatro hojas que ya configuraban (mismos botones y
mismas hojas de captura), una hoja por pestaña con su dibujo en miniatura y el cierre con la
respuesta. En las hojas de configurar, lo guardado queda escrito en renglones y abajo va el
Disponible real con doble raya de total. Las pestañas se ven como separadores del cuaderno.

- **Letra a mano:** Caveat (licencia OFL, aviso en `assets/licencias/caveat-OFL.txt`), solo
  para nombres y notas. Los montos van con la letra de Kren y `tnum`, en columna.
- **Color por categoría:** la miniatura de Análisis enseña los Cien puntos reales y por eso
  lleva sus colores; amplía la excepción de D-031 solo a esa miniatura.
- **Textos:** cada hoja promete algo con un número. En las miniaturas los números son de
  ejemplo ($1,840 = $8,840 − 499 − 620 − 4,800 − 1,081); en el cierre, el Disponible es el real
  y "al día" se cuenta hasta el próximo ingreso esperado. Si no hay Disponible positivo, el
  cierre no inventa una cifra.

**Alcance:** la regla de cuándo se muestra (`bienvenidaVista` + historial vacío), "Saltar"
siempre a la vista y Atrás una hoja hacia atrás no cambian.

**Alternativas descartadas:** un recibo que se arma (el Disponible como total de un ticket) y
la línea del Horizonte como hilo del recorrido; se vieron lado a lado en el laboratorio y se
eligió el cuaderno.

## D-034 Widget, atajos y avisos unidos a su pago fijo

**Fecha:** 2026-12-22

**Contexto:** para ver el disponible o registrar había que abrir la app. Y al confirmar el aviso del
banco de un pago fijo quedaba un gasto suelto: el pago fijo seguía pendiente y se podía registrar
otra vez.

**Decisión:**

- **Widget** con `RemoteViews` del sistema: Disponible real, registrar y dictar. Se actualiza al
  salir de la app y cada 6 horas. El monto sale tapado si "Iniciar con montos ocultos" o "Bloquear
  al abrir" están activos; en ese caso ni se calcula.
- **Atajos del ícono** "Registrar" y "Dictar", creados por código porque el paquete cambia entre
  debug y release. Aparecen después de abrir la app una vez.
- Widget y atajos mandan solo una acción, sin datos. Con bloqueo, primero va la huella.
- **Aviso y pago fijo:** se sugiere el pago fijo de la misma clase, a 5 días o menos de su fecha y
  con su nombre en el comercio o su monto exacto. Si coincide más de uno, no se sugiere ninguno. El
  usuario confirma; movimiento, aviso y fecha se guardan en la misma transacción.

**Límites:** si el pago fijo se registra antes de confirmar el aviso, hay que descartar el aviso a
mano. Borrar el movimiento no regresa la fecha del pago fijo.

**Alternativas descartadas:** Glance (una dependencia más para un texto y dos botones) y unir el
aviso con el pago fijo sin preguntar (un error ensuciaría el libro, contra D-027).

## D-035 Préstamos, quincena y devoluciones a la tarjeta

**Fecha:** 2026-12-22

**Contexto:** prestar dinero contaba como gasto y cobrarlo como ingreso, así que los dos ensuciaban
Análisis. Análisis no tenía la quincena, que es como se cobra. Y un reembolso a la tarjeta no se
podía registrar: un ingreso solo llegaba a efectivo o débito.

**Decisión:**

- **Una persona es una cuenta** de tipo `PERSONA`: saldo positivo = te debe; negativo = le debes.
  Prestar y cobrar son transferencias entre ella y una cuenta de efectivo o débito. No cambia el
  esquema de la base, porque el tipo se guarda como texto.
- No entra al Disponible ni se ofrece para pagar. Sí cuenta en el patrimonio: prestar no lo baja.
- En el historial y en el CSV, cada registro con una persona dice en qué sentido va: "Saldo por
  cobrar" o "Saldo por pagar" al darla de alta, y "Entregado a…" o "Recibido de…" al mover dinero.
  "Saldo inicial" y "Transferencia" quedan para las cuentas propias. Entregar puede ser prestar o
  pagar, por eso no dice "Préstamo".
- **Quincena** reemplaza a "30 días" en Análisis: del 1 al 15 y del 16 a fin de mes. En curso se
  compara con los mismos primeros días de la anterior; cerrada, con la anterior completa.
- **Devolución:** se abre desde el detalle de la tarjeta, como ingreso en "Reembolsos". En un ingreso
  normal la tarjeta sigue sin ofrecerse, para que nadie mande ahí su sueldo por error.

**Límites:** los préstamos no tienen fecha de pago y solo salen de efectivo o débito, no de una
tarjeta. La quincena es de calendario, no desde el día de cobro. La devolución no reduce las
mensualidades de una compra a meses. Un respaldo con personas no abre en una versión anterior.

**Alternativas descartadas:** una tabla propia de préstamos (migración y saldos duplicados) y una
categoría "Préstamos" (seguiría contando como gasto e ingreso).

## D-036 Una sola medida para títulos, filas e interruptores

**Fecha:** 2026-12-23

**Contexto:** la misma pieza se veía distinta según la pantalla. "Kren" medía 22 sp y "Perfil" 34;
las tarjetas empezaban a 16 dp en Inicio y a 20 en las demás; había cinco versiones de la fila con
interruptor, y en las listas el nombre (14 sp) era más chico que su detalle (15 sp).

**Decisión:** cada pieza tiene una sola medida y un solo composable.

- **Títulos de pantalla:** `BarraKren`, 22 sp, en la línea de 20 dp de las tarjetas. Los 34 sp
  quedan solo para dinero: la cifra principal de Inicio, Análisis y Metas.
- **Interruptores:** `FilaInterruptor`, centrado con toda la fila, 16 dp de aire arriba y abajo, y
  la ayuda en un renglón. El interruptor se dibuja al 84 % (44 × 27 dp), pero se toca la fila
  completa. Las casillas de sí o no de Ahorro pasan a ser interruptores.
- **Filas:** círculo de 40 dp, nombre en 16 sp y separador desde el texto (72 dp).
- **Títulos de sección:** `TituloSeccion`, gris. **Acciones de texto:** `AccionTexto`, alineadas con
  lo que tienen arriba.
- **Selector:** la opción elegida va en tinta. En oscuro, la píldora carbón casi no se distinguía de
  su pista (1.2:1).
- **Hojas:** fondo gris si llevan tarjetas adentro; blanco si son un formulario o una lista.
- **Espacios entre elementos:** 2, 4, 8, 12, 16, 20 y 28 dp.

**Alcance:** no cambian los flujos ni los cálculos. El tutorial (D-033), la píldora que viaja al
registrar (D-030) y la miniatura de Apariencia conservan sus propias medidas.

**Alternativas descartadas:** alinear el interruptor solo con el nombre (en las filas altas quedaba
pegado arriba) y dejarlo del tamaño de Material con la ayuda en dos renglones (filas desiguales).

---

## Dependencias y su razón

| Dependencia | Para qué | Alternativa descartada |
|---|---|---|
| kotlinx-coroutines-core | `Flow` en los puertos del dominio | Callbacks: no componen; ya viene con Room y Compose, no agrega peso |
| kotlinx-datetime | `LocalDate` en código común | `java.time`: no existe fuera de la JVM |
| Room (runtime y compiler) | Base SQLite con consultas validadas al compilar | SQLDelight: también es KMP, pero ya está decidido Room en el stack y Room tiene mejor soporte en Android |
| Compose BOM, material3, ui | Interfaz | Vistas XML: más código y sin color dinámico simple |
| activity-compose | `setContent`, edge-to-edge | Ninguna razonable |
| lifecycle-viewmodel-compose, lifecycle-runtime-compose | ViewModel en Compose; `collectAsStateWithLifecycle` deja de leer la base cuando la app no está visible | `collectAsState`: sigue consumiendo en segundo plano |
| kotest-property (solo pruebas) | Pruebas basadas en propiedades | Generadores escritos a mano |
| kotlinx-coroutines-test (solo pruebas) | `runTest` para funciones suspend | `runBlocking`: sin control del tiempo virtual |
| androidx.test runner y ext-junit (solo pruebas) | Pruebas instrumentadas de Room en el teléfono | Robolectric: otra dependencia grande, y no es SQLite real del teléfono |
| kotlinx-coroutines-test en la app (solo pruebas) | `runTest` y `Dispatchers.setMain` para probar ViewModels en la JVM | Ya estaba en el catálogo para el dominio; no agrega archivos |
| junit 4 (solo pruebas) | Pruebas de la app en la JVM, sin teléfono (por ahora: que cada categoría del catálogo tenga ícono). Ya estaba en el grafo verificado por ext-junit; no agrega archivos | kotlin-test-junit: otro artefacto para lo mismo |
| room-testing (solo pruebas) | `MigrationTestHelper`: crea la base en una versión anterior desde su esquema exportado, migra y valida contra el esquema nuevo (D-012) | Probar la migración con SQL suelto: no compara contra el esquema que Room espera |
| espresso-core 3.7.0 (solo pruebas) | Lo usan por dentro las pruebas de Compose. La versión que traen (3.5.0) llama por reflexión a `InputManager.getInstance`, que ya no existe en Android 17: fallaba antes de probar nada en el S24 FE. Se fija la estable más nueva | Bajar el `targetSdk` o probar en otro teléfono: no arregla nada |
| compose ui-test-junit4 y ui-test-manifest (solo pruebas) | Prueba de accesibilidad de la pantalla principal en el teléfono: revisa el árbol de semántica que lee TalkBack (nombre y 48 dp de todo lo tocable). Arrastra Espresso y Hamcrest, también solo de pruebas. Corre con el tipo de compilación `pruebas` (paquete `.pruebas`) porque las pruebas instrumentadas desinstalan la app al terminar | Robolectric: corre en la JVM pero descarga Android completo por su cuenta, fuera de la verificación de dependencias; Accessibility Scanner: manual |
| firebase-bom 35.2.0 y firebase-auth (solo `:feature:nube`) | Autenticación por correo y contraseña en la cuenta opcional (D-020), sin Analytics, Crashlytics ni Messaging. Fijado con BoM y hashes SHA-256 en `verification-metadata.xml` | Google Services plugin + `google-services.json`: obliga a meter credenciales en la configuración global y complica mantener Firebase solo en `:feature:nube` |
| androidx.credentials 1.5.0, credentials-play-services-auth y googleid 1.1.1 (solo `:feature:nube`) | "Entrar con Google" en el login: el teléfono entrega el ID token y Firebase lo verifica. Vigiladas por la guardia de dependencias para que nunca lleguen a `:core:*` | Google Sign-In clásico (`play-services-auth`): obsoleto y reemplazado por Credential Manager |
| kotlinx-serialization-json 1.13.0 (solo `:feature:nube`) | Leer las respuestas del backend y escribir la caché de Mercado y el cuerpo del catálogo. Las tasas pasan por `DecimalJson`, que lee y escribe el número exacto sin `Double` | El lector JSON propio (`JsonLector`, 272 líneas): era código nuestro para escapes, unicode y números. `org.json` del sistema: sin tipos y con `Double` para los decimales |
| Coil 3.6.3 con OkHttp (solo `:feature:nube`) | Imágenes del catálogo y foto de la cuenta: caché en memoria y disco, ajuste al tamaño en pantalla y cancelación al salir | La descarga propia con `HttpURLConnection` y `BitmapFactory`, que decodificaba la imagen completa y no guardaba nada en disco |
| androidx.biometric 1.1.0 (`:app`) | Bloqueo con huella o PIN en una hoja del sistema encima del splash (D-028). Ya llegaba como transitiva de credentials-play-services-auth | `KeyguardManager.createConfirmDeviceCredentialIntent`: abre otra Activity que tapa el splash y está obsoleta |
| lottie-compose 6.7.1 (`:app`, `:core:ui` y `:feature:nube`) | Animaciones vectoriales geométricas 100% locales desde `res/raw/` (éxito, error, carga y estados vacíos) respetando movimiento reducido, sin pedir permiso `INTERNET` ni arrastrar librerías de red (lo comprueba `verificarDependencias` en `:core:ui`) | Animaciones dibujadas a mano en `Canvas` para cada estado: más código de mantenimiento para secuencias con Trim Paths y curvas cubic-bezier |
| play-services-mlkit-document-scanner 16.0.0, play-services-mlkit-text-recognition 19.0.2 y play-services-mlkit-barcode-scanning 18.3.1 (`:app`) | Escanear tickets, recibos, estados de cuenta y el QR de las facturas, todo en el teléfono (D-029). Los modelos los baja Play Services, así que el APK casi no crece | CameraX con recorte propio: mucha más interfaz y pide permiso de cámara. Mandar la foto a un modelo en la nube: cuesta por lectura y el ticket sale del teléfono |
| material-icons | **No se usa**: los íconos de Material Symbols que hacen falta se copian como vectores XML | — |
