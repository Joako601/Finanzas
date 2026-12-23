# Verificación

Cómo comprobar, sin confiar en nadie, lo que el proyecto afirma. Cada sección dice qué
se afirma, el comando y el resultado esperado.

Requisitos: JDK 17 o más nuevo, Android SDK con build-tools 36.0.0 y plataforma 37, y
`local.properties` con `sdk.dir`.

## 1. El dominio es puro y sus pruebas pasan

```bash
./gradlew :core:domain:check
```

Esperado: `BUILD SUCCESSFUL` y la advertencia `JS Environment Not Selected` (ver D-004).
Resultados en `core/domain/build/test-results/jvmTest/`.

Contraprueba de la guardia de pureza: crear
`core/domain/src/commonMain/kotlin/Prueba.kt` con `internal fun p(): Any = java.math.BigDecimal.ONE`,
correr el mismo comando y ver `Unresolved reference 'java'`. Borrar el archivo.

## 2. Permisos

```bash
./gradlew :app:assembleDebug check
~/Android/Sdk/build-tools/36.0.0/aapt2 dump permissions app/build/outputs/apk/debug/app-debug.apk
```

Esperado, exactamente (paquete `io.github.joako601.finanzas.nube.debug`, sin `READ_GSERVICES`;
`RECORD_AUDIO` es del dictado, procesado en el teléfono):

```
package: io.github.joako601.finanzas.nube.debug
uses-permission: name='android.permission.INTERNET'
uses-permission: name='android.permission.POST_NOTIFICATIONS'
uses-permission: name='android.permission.RECEIVE_BOOT_COMPLETED'
uses-permission: name='android.permission.ACCESS_NETWORK_STATE'
uses-permission: name='android.permission.RECORD_AUDIO'
permission: io.github.joako601.finanzas.nube.debug.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION
uses-permission: name='io.github.joako601.finanzas.nube.debug.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION'
```

Las tareas `verificarPermisos<Variante>` comprueban esto automáticamente en `check` y dejan el
reporte en `app/build/reportes/permisos/<variante>.txt`.

Pendiente para la fase de auditoría: Exodus Privacy y MobSF sobre el APK firmado.

## 2b. Aislamiento de dependencias entre `core:*` y `:feature:nube` (D-020)

```bash
./gradlew verificarDependencias
```

Contraprueba: agregar `implementation(libs.firebase.auth)` temporalmente a `core/data/build.gradle.kts`
y correr `./gradlew :core:data:verificarDependencias`. Debe fallar listando los artefactos de
Firebase y Play Services en `debugRuntimeClasspath` y `releaseRuntimeClasspath`. Revertir el cambio.

## 3. Room funciona contra el SQLite real del teléfono

Con el teléfono conectado y la depuración USB autorizada:

```bash
./gradlew :core:data:connectedDebugAndroidTest
```

Esperado: 13 pruebas sin fallas, incluida `MigracionTest` (base de la versión 1 con
datos, migrada a la 2). Reporte en `core/data/build/reports/androidTests/connected/`.

Sin teléfono, sirve el emulador. Si el AVD es de tipo Play Store y aparece como
`unauthorized`, la llave pública de adb debe estar junto al AVD:
`cp ~/.android/adbkey.pub ~/.config/.android/` y reiniciar el emulador.

## 3b. Actualizar la app conserva los datos (D-012)

1. Compilar la versión anterior en un worktree (`git worktree add <dir> <commit>`) e
   instalarla.
2. Capturar datos en ella (un gasto y una cuenta con saldo).
3. Instalar la versión nueva encima con `scripts/instalar-celular.sh`.
4. Abrir: los movimientos y saldos deben ser los mismos, y la app no debe cerrarse.

## 4. Las dependencias no cambiaron

La verificación corre sola en cada build gracias a `gradle/verification-metadata.xml`.
Si un artefacto descargado no coincide con su SHA-256, el build falla con
`Dependency verification failed`.

## 5. Captura en dos o tres toques (manual, por ahora)

1. Abrir la app.
2. Tocar **Registrar**: el teclado numérico aparece en el campo de monto.
3. Escribir `85.50`.
4. Tocar una categoría (por ejemplo, **Comida fuera**).
5. Tocar **Guardar**.

Esperado: la hoja se cierra, el movimiento aparece bajo **Hoy** con `−$85.50` y el
saldo de Efectivo baja en $85.50. Son tres toques más escribir el monto.

La medición formal (cinco personas, con tiempo medido) llega con la decisión 3.

## 6. Los recordatorios llegan, no se repiten y respetan los pagos (D-015)

En el emulador (no hace falta esperar días: se mueve el reloj):

```bash
export ANDROID_SERIAL=emulator-5554
adb shell settings put global auto_time 0
adb shell cmd alarm set-time <milisegundos un minuto antes del aviso>
adb shell dumpsys alarm | grep -A2 io.github.joako601.finanzas.nube.debug   # hora y ventana
adb shell dumpsys notification --noredact | grep -A40 io.github.joako601.finanzas.nube.debug
herramientas/medir-recordatorios.sh                                     # programado vs entregado
adb reboot   # al volver, la alarma debe estar programada sin abrir la app
adb shell settings put global auto_time 1
```

En el teléfono real: `herramientas/medir-recordatorios.sh` una vez por semana durante
dos semanas. Pendiente: pruebas con `dumpsys deviceidle force-idle` y
`am set-standby-bucket` (reposo profundo y app poco usada).

## Registro de resultados

| Fecha | Qué | Dónde | Resultado | Quién |
|---|---|---|---|---|
| 2026-11-18 | Recorrido manual de 8 pasos: captura de gasto con teclado automático, saldo, cuenta nueva, ingreso, fecha anterior, rotación, borrado, mensajes de error | Samsung Galaxy S24 FE, APK debug instalado desde archivo | Todo funciona | Autor |
| 2026-11-18 | 13 pruebas instrumentadas de Room, incluida la migración 1→2 | Emulador API 37 (Medium Phone, Play Store) | 13/13 pasan | Claude |
| 2026-11-18 | Actualización real de versionCode 1 a 2 con datos (gasto de $85.50 y cuenta con $5,000) | Emulador API 37 | Datos y saldos intactos; sección de tarjetas visible; sin cierres | Claude |
| 2026-11-18 | Recorrido de tarjetas: alta con deuda $2,500 → captura de estado (corte 15 nov, límite 5 dic, $2,500) → pago de $1,000 desde débito → compra de $300 con tarjeta | Emulador API 37 | Deuda $1,800, falta pagar $1,500, faltan 17 días, total en cuentas sin cambio por la compra a crédito. Captura: `docs/evidencia/2026-11-18-tarjetas-emulador.png` | Claude |
| 2026-11-19 | Estilo visual nuevo (claro y oscuro) y actualización de versionCode 2 a 3 con datos | Emulador API 37 | Datos intactos; capturas en `docs/evidencia/2026-11-19-*.png` | Claude |
| 2026-11-19 | Recordatorios: permiso desde la tarjeta "Activa los avisos"; alarma del 2 dic 9:00 con ventana +1 h; reloj movido a las 8:59:30 → aviso "Paga $1,500.00 de Nu credito antes del 5 dic" entregado a las 9:00:22 (22 s); pago del saldo → la alarma del 4 dic desaparece y no llega aviso; reinicio → alarma reprogramada sin abrir la app | Emulador API 37 | Todo correcto. Captura: `docs/evidencia/2026-11-19-aviso-de-pago.png` | Claude |
| 2026-11-19 | 15 pruebas instrumentadas, incluidas migraciones 1→2, 1→3 y 2→3 con tarjetas | Emulador API 37 | 15/15 pasan | Claude |
| 2026-11-19 | Pagos y cobros fijos: 75 pruebas del dominio (14 nuevas), 5 de la app en la JVM (4 del ViewModel), lint, compilación debug y release, guardia de permisos y verificación de dependencias | Computadora de desarrollo (sin dispositivo) | Todo pasa. **Pendiente en dispositivo:** migración 3→4 y pruebas de Room (compilan, sin ejecutar), recorrido de la sección nueva y capturas en claro, oscuro y texto al 130% | Claude |
| 2026-11-19 | 24 pruebas instrumentadas de Room, incluidas 7 de migración (1→2, 1→3, 2→3, 3→4 con datos, 3→4 sin duplicar categoría, 1→4 en cadena) | Samsung Galaxy S24 FE (Android 17), por depuración inalámbrica | Primera corrida: 2 fallas. Una era un bug real (la 3→4 duplicaba la categoría si ya existía; corregido en `bbf1897`) y otra una prueba desactualizada. Segunda corrida: 24/24 | Claude |
| 2026-11-19 | Actualización real de versionCode 4 a 5 con los datos del autor (base 3→4). Respaldo previo en `evidencia/privado/` | Samsung Galaxy S24 FE | Base en versión 4; 10 movimientos, 20 asientos, tarjeta y 2 estados idénticos; saldo de cada cuenta igual; suma de asientos 0; "Impuestos y predial" agregada una vez. La app abre sin cerrarse y muestra la sección nueva (captura con datos reales solo en `evidencia/privado/`) | Claude |
| 2026-11-19 | Disponible real y línea de tiempo: 88 pruebas del dominio (13 nuevas), 5 de la app, lint, compilación debug y release, guardia de permisos, verificación de dependencias | Computadora de desarrollo | Todo pasa. Pendiente: revisión visual en claro, oscuro y texto al 130% en el S24 FE | Claude |
| 2026-11-19 | Paso 5 revisado por dos subagentes en dos pasadas (lógica y diseño). Primera: 3 errores de cálculo y 4 problemas altos de diseño; segunda: 1 error nuevo (día más bajo en el pasado). Todo corregido. 99 pruebas del dominio y 5 de la app (104 en total), lint, compilación debug y release | Computadora de desarrollo | Todo pasa. Pendiente en el S24 FE: claro, oscuro, texto al 130 %, TalkBack (lectura de "−", "$", "·"), margen inferior de la hoja y si Android pone punto en "vie." o "dic." | Claude |
| 2026-11-19 | Paso 5 en el S24 FE (versionCode 6): el autor lo revisó en su teléfono y le gustó. TalkBack pospuesto por el autor | Samsung Galaxy S24 FE | Aprobado por el autor. Sin capturas guardadas por Claude (el teléfono estaba bloqueado) | Autor |
| 2026-11-19 | Respaldo cifrado y CSV (D-018): 105 pruebas del dominio (6 nuevas), 9 de cifrado en la JVM, 13 de la app (8 nuevas), lint, compilación debug y release | Computadora de desarrollo | Todo pasa | Claude |
| 2026-11-19 | 31 pruebas instrumentadas de Room, 7 nuevas del respaldo, entre ellas el **simulacro de restauración** (respaldar → cambiar → restaurar → comparar fila por fila) y la restauración de un respaldo de la versión 3 | Samsung Galaxy S24 FE, paquete de prueba aparte (no toca la app del autor) | Primera corrida: 5 fallas por un nombre de categoría equivocado en la prueba y 1 por medir con tiempo virtual. Corregidas las pruebas, sin cambiar el código: 31/31. Recorrido y capturas: ver la fila siguiente | Claude |
| 2026-11-19 | v7 instalada como actualización (respaldo previo en `evidencia/privado/`). **Simulacro real hecho por el autor**: crear respaldo → gasto de prueba → restaurar. Luego Claude comparó la base del teléfono con la copia por adb de antes de instalar | Samsung Galaxy S24 FE | Base **idéntica** línea por línea (el gasto de prueba desapareció); sin temporales en `databases/`; sin cierres. Capturas en claro, oscuro y texto al 130 %: los botones con borde salían grises (estilo por omisión de Material 3) y se corrigieron a borde y texto `onSurface`, reinstalado y verificado. Capturas: `docs/evidencia/2026-11-19-respaldo-*.png`. TalkBack pendiente | Autor y Claude |
| 2026-11-19 | Paso 7: transferencias, editar movimientos y `targetSdk` 37 (D-019, D-009). 110 pruebas del dominio (5 nuevas), 9 de cifrado, 19 de la app (6 nuevas), lint sin advertencias, compilación debug y release | Computadora de desarrollo | Todo pasa | Claude |
| 2026-11-19 | 34 pruebas instrumentadas de Room, 3 nuevas de editar | Samsung Galaxy S24 FE, paquete de prueba aparte | 34/34. **Pendiente:** instalar la v8 y recorrer transferir, editar y eliminar desde la edición; revisar con TalkBack el botón Registrar | Claude |
| 2026-11-19 | Revisión de los pasos 6 y 7 por un subagente con skills (calidad, seguridad, TDD, diseño, accesibilidad), sin acceso al teléfono | Computadora de desarrollo | Sin hallazgos graves; 1 medio (respaldo fallido deja archivo vacío) y 10 menores. Corregidos todos menos uno, que se documentó como límite (avisos repetidos tras restaurar uno viejo). Pruebas de mutación: quitar `updateAAD` y quitar `\t\r` del CSV ahora hacen fallar las pruebas | Subagente y Claude |
| 2026-11-19 | Tras las correcciones: 112 pruebas del dominio, 10 de cifrado, 27 de la app en la JVM; lint sin advertencias | Computadora de desarrollo | Todo pasa | Claude |
| 2026-11-19 | 36 pruebas instrumentadas de Room, 2 nuevas del respaldo (no se reusan ids en un teléfono nuevo; se borran temporales huérfanos al arrancar) | Samsung Galaxy S24 FE, paquete de prueba aparte | 36/36 | Claude |
| 2026-11-19 | Prueba de accesibilidad de la pantalla principal (`AccesibilidadTest`, 4 casos) con el tipo de compilación `pruebas` | Samsung Galaxy S24 FE | Primera corrida: falló al arrancar por Espresso 3.5.0 (no corre en Android 17); se fijó 3.7.0. Segunda: no encontró la pantalla porque el teléfono estaba bloqueado. Tercera, desbloqueado: **encontró un error real**: el botón Registrar no tenía nombre en el árbol de accesibilidad (TalkBack diría solo "Botón"). Corregido en `64ac8f5`. Mi primera versión de la prueba medía el tamaño dibujado (40 dp) y marcaba en falso 6 botones; se cambió a leer `AccessibilityNodeInfo`, donde miden 48 dp. Final: 4/4. Sin el arreglo, 2 fallan. La app del autor no se tocó (sigue en versionCode 7) | Claude |
| 2026-11-19 | v8 instalada como actualización (respaldo previo en `evidencia/privado/`). Capturas de la pantalla principal en oscuro, claro y texto al 130 %, y del diálogo de transferencia | Samsung Galaxy S24 FE | Base **idéntica** antes y después; versionCode 8, targetSdk 37; abre sin cierres. "Transferir" junto a "Agregar cuenta"; nada cortado al 130 % ("Estado de cuenta" pasa a dos líneas). Capturas con datos del autor solo en `evidencia/privado/`. Se vieron dos detalles previos, anotados abajo | Claude |
| 2026-11-20 | v9: saldo a favor en la tarjeta y faltante que cuadra con el disponible. 117 pruebas del dominio (5 nuevas, una con el caso real del S24 FE), pruebas de la app y lint (solo avisos de versiones nuevas de AGP, Compose BOM y Lifecycle). Instalada como actualización con respaldo previo | Computadora y Samsung Galaxy S24 FE | Base idéntica antes y después; abre sin cierres. **Pendiente:** captura de la tarjeta Nu y del disponible (el teléfono estaba bloqueado) | Claude |
| 2026-11-20 | Registrador 0.2.0 reinstalado (el autor lo había desinstalado), con interruptor y botón de ajustes rápidos. Acceso a notificaciones concedido por adb | Samsung Galaxy S24 FE | Conectado. Sus ajustes se reiniciaron: Mercado Pago quedó marcado otra vez | Claude |
| 2026-11-20 | v10: las tarjetas se deslizan de lado con círculos de posición (`HorizontalPager` de Compose, sin dependencias nuevas). `CarruselTarjetasTest` (2 casos: deslizar cambia "Tarjeta 1 de 2" a "2 de 2" y de regreso; con una sola tarjeta no hay círculos) más `AccesibilidadTest` | Samsung Galaxy S24 FE, paquete de prueba aparte | 6/6 con letra al 0.9 y al 130 %. Al 130 % la prueba de 48 dp falló en falso: la fila de la transferencia quedaba cortada por la orilla de la pantalla y Android reporta solo la parte visible (26 dp). Ahora no mide lo cortado y exige al menos 5 elementos medibles | Claude |
| 2026-11-20 | v10 instalada como actualización (respaldos previos en `evidencia/privado/`). Capturas de ambas tarjetas en oscuro y en claro al 130 % | Samsung Galaxy S24 FE | Base **idéntica** antes y después (dos instalaciones); versionCode 10. El alto no salta al deslizar (el carrusel toma el de la tarjeta más alta). **Hallazgo en la captura:** en claro el círculo no elegido casi no se veía (`outlineVariant` sobre el fondo, ≈1.1:1). Corregido: gris medio (`onSurfaceVariant`, ≈4.8:1 en claro) y la tarjeta elegida se marca además con un círculo alargado, no solo con color. Las capturas también cierran el pendiente de la v9: la tarjeta Nu dice "Saldo a favor $950.00" y el disponible "El domingo 29 nov te faltarían $3,128.50" | Claude |
| 2026-11-20 | v11: todas las tarjetas del carrusel miden lo mismo aunque su texto no. Antes de dibujar se mide cada parte amarilla y cada parte de abajo al ancho real de una página (`SubcomposeLayout`) y todas toman el alto de la más alta; el disponible queda abajo del amarillo y los botones abajo de la tarjeta. Prueba nueva `las_tarjetas_miden_lo_mismo_aunque_su_texto_no` | Samsung Galaxy S24 FE, paquete de prueba aparte | **Rojo** sin igualar: amarillo de 142 dp contra 124 dp. Verde con el cambio: 7/7 al 0.9 y al 130 %. Las copias usadas para medir aparecen en el árbol de pruebas de Compose pero **no** en el árbol que recibe TalkBack (un solo nodo "Nu"); la comprobación se hace sobre ese árbol y una mutación que dibuja el nombre dos veces la hace fallar. El lector del árbol de accesibilidad quedó compartido en `ArbolAccesibilidad.kt` | Claude |
| 2026-11-20 | v11 instalada como actualización (respaldo previo en `evidencia/privado/`). Capturas de ambas tarjetas en oscuro y en claro al 130 % | Samsung Galaxy S24 FE | Base **idéntica** antes y después; versionCode 11. En las capturas coinciden el borde del amarillo, los botones y el borde inferior de ambas tarjetas, y ya no queda hueco bajo la más corta | Claude |
| 2026-11-21 | Hito 1 fase 1 (D-020, D-021): flavors `privada` y `nube`, módulo `:feature:nube` con Firebase Auth (BoM `35.2.0`), hashes SHA-256, `network_security_config`, guardia de dependencias, contrato `RepositorioSesion` + 5 pruebas JVM y placeholders de 4 pantallas. Contraprueba: agregar `firebase-auth` a `:core:data` hizo fallar `:core:data:verificarDependencias` | Computadora de desarrollo (sin dispositivo) | `./gradlew check :app:assemblePrivadaRelease :app:assembleNubeDebug` en verde con caché de configuración. `aapt2 dump permissions`: `privadaRelease` sin `INTERNET` (`io.github.joako601.finanzas`), `nubeDebug` solo con `INTERNET` y `ACCESS_NETWORK_STATE` (`io.github.joako601.finanzas.nube.debug`, `READ_GSERVICES` retirado). Pendiente: probar visualmente en dispositivo al completar las pantallas reales | Agente |
| 2026-11-24 | Auditoría de todo el repositorio (4 subagentes, `ponytail-audit`) y corrección de 19 de 20 hallazgos en 29 commits (`577626e..HEAD`). El 11 (política de contraseñas y restricción de la API key) se configura en la consola de Firebase. Verificación de cada commit por 3 subagentes: encontraron 1 error en un arreglo (`signOut` si fallaba el registro) y 4 detalles, todos corregidos | Computadora de desarrollo | `check`, `assemblePrivadaRelease`, `assembleNubeDebug` y compilación de todas las pruebas instrumentadas en verde. Pruebas nuevas comprobadas por mutación (fallan si se quita el arreglo) | Claude |
| 2026-11-24 | 86 pruebas instrumentadas de Room (2 nuevas: respaldo con una fila que el dominio rechaza; renombrar y ajustar saldo con un gasto entrando) y 28 de la interfaz de la app (`privadaPruebas`) | Samsung Galaxy S24 FE, paquete de prueba aparte | 86/86 y 28/28. Confirma que leer Flows de Room al validar el respaldo no se bloquea en el teléfono | Claude |
| 2026-11-24 | Build debug con las correcciones instalada como actualización (versionCode 11, sin cambios de esquema) | Samsung Galaxy S24 FE | Instalada; `finanzas.db` presente después. **Sin respaldo previo ni comparación antes/después**, a diferencia de las instalaciones anteriores. Pendiente: recorrido manual ("Hoy" a medianoche, menú → Bóveda, CSV con ajuste negativo) | Claude |
| 2026-11-24 | Kren (`69b186b`: nombre, logo, animación de entrada, catálogo remoto y divisas, traído del worktree de Antigravity) junto con las correcciones de la auditoría, instalado como actualización. La instalación anterior del mismo día (desde `main` sin Kren) había reemplazado la versión Kren del teléfono | Samsung Galaxy S24 FE | Respaldo previo en `evidencia/privado/respaldo-kren-20261124-112140`. Base **idéntica** antes y después: las 9 tablas con las mismas filas y la misma huella sha256 del contenido; `integrity_check` ok. La app abre como "Kren" con los datos (`evidencia/privado/2026-11-24-kren-principal-oscuro.png`) | Claude |
| 2026-11-25 | Kren 1.0 (D-022): MSI con base v6, bienvenida del Día 1, búsqueda y filtros en Inicio, Privacidad y seguridad, Cuentas y tarjetas, Acerca de. `./gradlew check :app:assemblePrivadaRelease :app:assembleNubeDebug`: 159 pruebas del dominio (9 nuevas de MSI), 55 de la app en la JVM por distribución (3 nuevas), lint, guardias de permisos y dependencias; las pruebas instrumentadas nuevas (migración 5→6, MSI en el simulacro de respaldo, `borrarTodo`) compilan. Auditoría por un subagente independiente: 1 bloqueante (diálogos y hojas quedaban encima del bloqueo) y 3 medios; corregidos el bloqueante, archivar la última cuenta desde el diálogo de edición y el alcance del modo discreto (solo Inicio, incluido el detalle de la tarjeta) | Computadora de desarrollo (sin dispositivo) | Todo pasa. **Pendiente en el S24 FE:** correr `MigracionTest`/`RespaldoTest` (aún no se ejecutan), instalar la v12 con `scripts/instalar-celular.sh`, probar el bloqueo y `FLAG_SECURE`, y capturas en claro, oscuro y al 130 % | Claude y subagente |
| 2026-11-25 | v12 (Kren 1.0.0, variante nube) instalada como actualización con `scripts/instalar-celular.sh` (respaldo previo en `evidencia/privado/`) | Samsung Galaxy S24 FE | Base migrada a la versión 6: las 42 filas de `movimiento` quedan con `meses` vacío; movimientos (sin la columna nueva) y asientos **idénticos** a los de antes; las demás tablas no cambian de huella; sin cierres en logcat. Pendiente: `MigracionTest`/`RespaldoTest` en el teléfono, probar el bloqueo y FLAG_SECURE, capturas | Claude |
| 2026-11-25 | Pruebas instrumentadas tras Kren 1.0: Room (`:core:data:connectedDebugAndroidTest`) y app (`:app:connectedPrivadaPruebasAndroidTest`) | Samsung Galaxy S24 FE (Android 17), paquetes de prueba aparte | Room: primera corrida 44/45; la falla era la prueba (`rechaza_respaldo_con_movimiento_descuadrado…` contaba 3 movimientos y `llenar()` ahora agrega la compra MSI). Corregida la prueba, sin tocar código: **45/45**, incluidas la migración 5→6, el simulacro de respaldo con MSI y `borrarTodo`. App: AccesibilidadTest 4/4 (48 dp con la lupa y el ojo nuevos) y CarruselTarjetasTest 3/3 | Claude |
| 2026-11-25 | Animaciones pedidas por el autor: conteo desde $0 al cargar, "corre y cae en puntos" al ocultar (`textoConPuntos`, 4 pruebas nuevas en la JVM), fundido en frases y filas, y desbloqueo con el logo del splash detenido (se quitó la pantalla "Kren está bloqueada"). `check` y APK en verde (59 pruebas de la app); instalada como actualización con respaldo previo; AccesibilidadTest 4/4 y CarruselTarjetasTest 3/3 | Computadora y Samsung Galaxy S24 FE | Base **idéntica** antes y después; sin cierres. La primera corrida de las pruebas de pantalla falló 5/7 porque el teléfono estaba bloqueado (`isKeyguardShowing=true`); desbloqueado, 7/7. Pendiente: que el autor revise las animaciones y el desbloqueo en el teléfono | Claude |
| 2026-11-25 | Tanda 1 (Inicio, sin cambio de esquema): filtro por categoría, total del día en cada encabezado (misma regla que la búsqueda), pagos fijos compactos (vencidos y próximos 7 días, hasta 3, con "Ver todos"), "Ver movimientos" en la edición de cuenta y categorías de la captura ordenadas por uso en 90 días. `./gradlew check`: 63 pruebas de la app por distribución (4 nuevas), lint y guardias en verde | Computadora y Samsung Galaxy S24 FE | Todo pasa. Instalada como actualización con respaldo previo (`respaldo-nube-tanda1-20261125-160741`): base **idéntica**, sin cierres. AccesibilidadTest 4/4 y CarruselTarjetasTest 3/3 en el teléfono | Claude |
| 2026-11-25 | Ajustes de Tanda 1 (total del día dentro de la tarjeta solo con 2+ movimientos; "Ver todos" como fila completa) y Tanda 2 (D-023): base v7 con `AutoMigration(6, 7)`, tasa anual por tarjeta, cuenta preferida en pagos fijos (S14: cargo domiciliado a tarjeta no resta del disponible), corregir estados de cuenta anteriores, Análisis con Mes/30 días/3 meses, comparación, neto, tasa de ahorro, método de pago, patrimonio y movimientos por categoría. `./gradlew check` en verde: 67 pruebas de la app (2 de tarjetas y pagos fijos, 2 del calculador), dominio con la prueba de S14; `MigracionTest.de_6_a_7…` compila | Computadora y Samsung Galaxy S24 FE | Instalada con respaldo previo (`respaldo-nube-tanda2-v7-20261125-165344`). El script marcó "la base cambió" porque la migración agrega columnas; comparadas las columnas originales: `cuenta`, `tarjeta` y `recurrente` **idénticas**, columnas nuevas todas nulas, `aporte_meta` vacía, `user_version` 7, `integrity_check` ok. En el teléfono: `:core:data` 46/46 (MigracionTest 10/10 con 6→7, RespaldoTest 12/12). Pruebas de pantalla: 5 de 7 fallaron con el teléfono bloqueado y la pantalla apagada (keyguard activo), igual que la corrida anterior; repetidas con el teléfono desbloqueado: AccesibilidadTest 4/4 y CarruselTarjetasTest 3/3 | Claude |
| 2026-11-26 | Tanda 3 (D-024, sin cambio de esquema): historial de aportes y retiros (`moverApartado` en una transacción), "Retirar y registrar gasto", topes con historial de 3 meses, gasto fuera de topes, editar un movimiento desde el detalle del tope y aviso en la captura desde el 80 %; Perfil con Categorías (crear, renombrar, ícono por clave, archivar y reactivar), Apariencia (Sistema/Claro/Oscuro) y Recordatorios con hora de mañana y noche. `./gradlew check` en verde: dominio 164 (categorías 2, horas 1, topes 1), app 69 (historial y retiro con gasto 2, aviso de tope 1); prueba Room nueva de `moverApartado` compila | Computadora y Samsung Galaxy S24 FE | Todo pasa. Instalada con respaldo previo (`respaldo-nube-tanda3-20261126-094135`): base **idéntica**, sin cierres. En el teléfono: `:core:data` 47/47 (RepositorioMetasRoomTest 3/3 con `moverApartado`, MigracionTest 10/10, RespaldoTest 12/12). Pantalla: la primera corrida falló con el teléfono bloqueado; desbloqueado, AccesibilidadTest 4/4 y CarruselTarjetasTest 3/3 | Claude |
| 2026-11-26 | Análisis muestra el ícono elegido de una categoría propia (antes buscaba solo por nombre y caía en el genérico). Prueba nueva en `CalculadorAnalisisTest`; 70 pruebas de la app y lint en verde. Instalada con respaldo previo (`respaldo-nube-icono-analisis-20261126-095323`) | Computadora y Samsung Galaxy S24 FE | Base **idéntica**, sin cierres | Claude |
| 2026-11-26 | Pestaña Mercado (fase 3, rama `feature/mercado`): 5.ª pestaña solo en nube con sesión o datos guardados; conversor offline con prueba nueva `ConversorLocalTest`; `check` y ensamblado de ambas distribuciones en verde. **Pendiente:** capturas en claro, oscuro y texto al 130 %, y revisar a 360 dp que las 5 etiquetas no se corten | Computadora (sin dispositivo) | — | Claude |
| 2026-11-26 | Mercado en el libro (fase 4, rama `feature/mercado`): puente `fuenteDatosPublicos` por distribución; tarjeta, detalle, avisos y línea de tiempo usan días inhábiles con la elección del usuario; detalle compara deuda contra CETES 28; captura estima MSI con CETES. 3 pruebas nuevas en `TarjetasViewModelTest`; `check` y ensamblado de ambas distribuciones en verde. **Pendiente:** capturas en claro, oscuro y texto al 130 % con datos de Mercado | Computadora (sin dispositivo) | — | Claude |
| 2026-12-01 | Una sola distribución y refactor (rama `refactor/solo-nube`, D-026): sin flavors, JSON con kotlinx-serialization, imágenes con Coil, ViewModels divididos y correcciones de la revisión. `check` + `assembleRelease` con 438 pruebas JVM/JS en verde. Instalado encima con `instalar-celular.sh`: base idéntica (respaldo `respaldo-refactor-solo-nube-20261201-093924`), abre sin errores en logcat; `connectedPruebasAndroidTest` 8/8. **Pendiente:** revisión visual de captura, Análisis, Metas, Categorías y Mercado | Samsung Galaxy S24 FE | 8/8 | Claude |

Hallazgos abiertos de la revisión de la v8 en el S24 FE (2026-11-19):
- ~~El disponible decía −$3,128.50 y el texto "Hoy te faltan $1,128.50"~~: el texto
  ahora agrega "El sáb 29 nov te faltarían $3,128.50" (v9, `LineaDeTiempo.faltanteMayor`).
- ~~Una tarjeta con saldo a favor mostraba "Debes −$950.00" y pedía pagar $1,000.00~~:
  ahora dice "Saldo a favor $950.00" y el estado de cuenta queda cubierto (v9).

Hallazgos abiertos del recorrido en emulador:
- ~~El botón flotante **Registrar** no expone su texto a accesibilidad (`NAF="true"` en
  uiautomator).~~ Era real: confirmado y corregido el 2026-11-19 con `AccesibilidadTest`.
  Falta escuchar con TalkBack cómo suenan "−", "$" y "·".
- ~~Con el teclado abierto, **Guardar** de la hoja de captura queda debajo del teclado y
  hay que deslizar.~~ Resuelto el 2026-11-19: Guardar queda fijo sobre el teclado
  (`docs/evidencia/2026-11-19-guardar-sobre-teclado.png`).

Limitaciones de la prueba manual en el S24 FE: la hizo el autor, que conoce la app (no cuenta para
el oráculo de usabilidad de cinco personas), y no hay capturas de pantalla guardadas.
Las pruebas instrumentadas de Room (sección 3) siguen pendientes de ejecutarse en el
teléfono.

### 2026-11-26 · mercado-f5 (alertas de tipo de cambio, commit 5123cbd)

Instalada `1.0.0-nube-debug` en el S24 FE. Respaldo previo en
`evidencia/privado/respaldo-nube-mercado-f5-20261126-125931` (10 tablas); base idéntica tras
instalar. Sin pruebas instrumentadas. Captura de la sección de alertas pendiente: `screencap`
sale negro (app con bloqueo o pantalla segura).

### 2026-11-26 · mercado-f6 (comparador de tarjetas, D-025, commit 6ca38f0)

Instalada `1.0.0-nube-debug` en el S24 FE. Respaldo previo en
`evidencia/privado/respaldo-nube-mercado-f6-20261126-213537` (10 tablas); base idéntica tras
instalar. Sin pruebas instrumentadas ni capturas. Con el catálogo de ejemplo el comparador no
aparece (solo compara tarjetas verificadas).
| 2026-12-02 | Captura automática desde los avisos del banco (D-027): base versión 8 con `aviso_pendiente`, servicio de lectura, tarjeta en Inicio y sección en Perfil → Avisos | S24 FE | `check` en verde; 12 pruebas del lector y 28 del ViewModel en la JVM; `:core:data` 49/49 en el teléfono (migración 7→8 incluida); instalada encima con respaldo, integridad ok y las 10 tablas con las mismas filas; sin crash. Pendiente: el autor concede el acceso y prueba con una compra real de Nu | Claude |
| 2026-12-02 | Modo discreto en todas las pestañas, doble toque en el disponible, desbloqueo con `BiometricPrompt` sobre el splash (Android 8 sigue con `KeyguardManager`) y Atrás predictivo (D-028) | S24 FE | `check` + `assembleRelease` + `assembleDebug` en verde (2 pruebas nuevas de autenticadores). Revisión por subagente: 2 bloqueantes (candado sin salida si la app se iba al fondo antes de pedir la huella; cierre en Android 8 por el tema) y montos visibles en hojas de Metas, corregidos. En el teléfono: BASE IDÉNTICA, sin cierres al abrir, `USE_BIOMETRIC`/`USE_FINGERPRINT` concedidos, `:core:data` 50/50 y pantalla 8/8. **Pendiente a mano:** ver la hoja encima del logo, la respiración, el doble toque y el Atrás predictivo | Claude, subagente e instalador |
| 2026-12-02 | Tanda 4.2: selector Seda movido a `:feature:nube` y usado en Mercado, Alertas y fijos; encabezado `TopAppBar` y 480 dp en las 5 pestañas; botón deshabilitado `surfaceVariant`/`onSurface` (15.5:1 claro, 12.8:1 oscuro); UID a Acerca de; 8 formularios a `HojaFormulario`; bienvenida a pantalla completa con Disponible real y chips de fijos (1 prueba nueva) | Computadora de desarrollo (sin dispositivo) | `check` y `compilePruebasAndroidTestKotlin` en verde; `RecurrentesViewModelTest` 8/8. Revisión de un subagente: sin bloqueantes, 5 menores corregidos. **Pendiente en el S24 FE:** capturas claro/oscuro/130 %, TalkBack y color de íconos de la status bar en la bienvenida | Claude y subagente |
| 2026-12-02 | Tanda 4.2 instalada como actualización (`1.0.0-debug`, `.nube.debug`) | Samsung Galaxy S24 FE | Respaldo `evidencia/privado/respaldo-tanda42-20261202-121836`; base **idéntica**; 0 cierres. AccesibilidadTest 5/5, CarruselTarjetasTest 3/3 y 58/58 de base (migración, repositorios, respaldo). Capturas no posibles: `FLAG_SECURE` activo por la preferencia de privacidad. Pendiente: revisión visual del autor | Claude (instalador) |
| 2026-12-14 | Movimiento propio en toda la app (D-030): 13 momentos | Computadora de desarrollo (sin dispositivo) | `check` en verde y compilan las pruebas del teléfono. Revisión por subagente: 8 errores graves o medios corregidos (la píldora no llegaba a su fila; un gasto con tarjeta se animaba como salida del saldo; divisor suelto, borrado doble tardío y tachado falso, entre otros). **Pendiente:** ver ritmo, vibración y cuadros en el S24 FE, y repetir las capturas de `docs/capturas/` | Claude |
| 2026-12-14 | Gráficas propias en Análisis (D-031): Horizonte, Reloj, Cien puntos con color por categoría y Escalera; `flujoDiario` y `patrimonioMensual` en el dominio | Computadora de desarrollo (sin dispositivo) | `check` + `assembleRelease` en verde; 2 pruebas nuevas de `CalculadorAnalisis` (mes completo en el reloj, saldo inicial contado hacia atrás). Instalada en el S24 FE encima (respaldo `evidencia/privado/respaldo-analisis-d031-20261214-213355`, base idéntica); sin cierres ni excepciones al recorrer Hoy, Mes y 30 días. Capturas negras por `FLAG_SECURE`. Corregido un `1%%` literal en la descripción de TalkBack. **Pendiente a mano:** ver las gráficas en claro/oscuro/130 %, girar el aro sin mover la pantalla, deslizar sobre los puntos y la escalera, modo discreto y *Quitar animaciones* | Claude e instalador |
| 2026-12-15 | Perfil con el estilo del lienzo de diseño: gafete de la cuenta en tinta, franja "Estado de Kren" (respaldo, avisos, bancos), ajustes en bloques con título, título grande en las subpantallas, nivel de protección en Privacidad, tarjetas con miniatura en Apariencia y anillo de días en Respaldo. Atrás desde Bancos regresa a donde se abrió | S24 FE | `check` + `assembleRelease` en verde. Revisión por subagente: 2 errores de guardia/lint corregidos (import y string sin uso). Instalada encima (respaldo `evidencia/privado/respaldo-perfil-estilo-20261215-122403`, 11 tablas, base idéntica); sin cierres al recorrer las siete subpantallas. Capturas negras por `FLAG_SECURE` ("Ocultar en apps recientes"). El autor lo revisó en el teléfono y lo aprobó. **Pendiente:** capturas claro/oscuro/130 % | Claude, subagente e instalador |
| 2026-12-17 | Tutorial del Día 1 como cuaderno en tinta (D-033): 11 hojas, separadores de pestañas, miniaturas con Cien puntos, barras de metas y anillo de respaldo reales, letra Caveat solo en nombres y notas | S24 FE | `check` + `assembleRelease` en verde. Instalada encima (`1.0.0-debug`, respaldo `evidencia/privado/respaldo-tutorial-cuaderno-20261217-101501`, 11 tablas, base idéntica); 0 cierres y 0 excepciones en logcat al abrir y reabrir. El tutorial no se vio: solo aparece con historial vacío y `bienvenidaVista` en falso. **Pendiente a mano:** recorrer las 11 hojas en claro/oscuro/130 %, agregar efectivo, fijos y tarjeta y ver el renglón escribirse, Saltar y Atrás | Claude e instalador |
| 2026-12-22 | Girar no pierde trabajo: restaurar, "Borrar datos", escáner, administración del catálogo y asistente pasan a `ViewModel` o a `Contenedor`; restaurar olvida los ids de cuenta de las preferencias | S24 FE, app `.nube.pruebas` (desinstalada al terminar) | `check` en verde, 13 pruebas nuevas en la JVM. Pruebas del teléfono 10/10 en una corrida limpia (2 nuevas, `RestaurarOlvidaIdsTest`); las corridas anteriores tuvieron fallas distintas cada vez mientras otra app de pruebas usaba el mismo teléfono. A mano, girando a la mitad: escáner (la lectura empezó antes de recrear la pantalla y llenó el monto), restaurar (`ultima_cuenta` queda vacía, el movimiento se conserva) y borrar datos (reinicia vacía). Instalada encima en `.nube.debug` (sin base que respaldar: la app estaba recién vaciada); abre bien. Con sesión y el backend local sobre una base temporal: el asistente conserva la conversación al girar mientras responde y sale vacío al reabrir; el formulario del catálogo conserva lo escrito tras dos giros. **Pendiente:** girar mientras se guarda, verifica o elimina un producto (cubierto solo por `AdminCatalogoViewModelTest`) | Claude e instalador |
| 2026-12-22 | "No gastar más de lo que hay" pasa a `ServicioLibro`: saldo, validación y guardado en la misma transacción para gasto, transferencia, pago de tarjeta y pago fijo. `MovimientosViewModel` y `TarjetasViewModel` se parten (`TransferenciaViewModel`, `BusquedaViewModel`, `PagoTarjetaViewModel`, `EstadoDeCuentaViewModel`) | S24 FE; las pruebas en paquetes aparte (desinstalados al terminar) | `check` en verde. 16 pruebas nuevas en la JVM: 10 de `ServicioLibroFondosTest` (una mete un gasto justo antes de la transacción) y 6 de los `ViewModel`; las que ya había se movieron con su código. En el teléfono: base 52/52, con `dos_gastos_a_la_vez_no_gastan_el_mismo_dinero` sobre Room real, y pantalla 11/11, con `FlujosDeInicioTest` nueva (transferir, buscar, capturar estado de cuenta y pagar tarjeta en Inicio con ViewModels y Room reales). Instalada encima en `.nube.debug` (respaldo `evidencia/privado/respaldo-fondos-dominio-20261222-121411`, 11 tablas, base idéntica); abre sin cierres. **Pendiente:** corregir una transferencia o un pago ya guardado desde la pantalla (cubierto solo por las pruebas de los `ViewModel`) | Claude e instalador |
| 2026-12-22 | Código repetido: el disponible se calcula una vez en `Contenedor.calculoLinea` para Inicio, Análisis y Ahorro; los diálogos de línea de tiempo, pagos fijos y pago de tarjeta son los mismos en Inicio y Análisis (`DialogosDePagos`), así que Análisis gana "+ Agregar cuenta"; diez `ViewModel` guardan con `Formulario`. Ningún formulario se cierra ni se edita mientras guarda, tampoco la hoja de captura | S24 FE; las pruebas en paquetes aparte (desinstalados al terminar) | `check` en verde: 124 pruebas de `:app`, 4 nuevas en `FormularioTest`. `FlujosDeInicioTest` ahora es `FlujosDePantallaTest`, con un recorrido nuevo: registrar un pago fijo desde Análisis con una cuenta recién creada. En el teléfono: pantalla 12/12. Instalada encima en `.nube.debug` (respaldo `evidencia/privado/respaldo-codigo-repetido-20261222-124958`, 11 tablas, base idéntica); abre sin cierres. **Pendiente:** bajar la hoja de captura mientras guarda no tiene prueba propia | Claude e instalador |
| 2026-12-22 | Documentación comparada con el código y las 12 capturas de `docs/capturas/` repetidas con las gráficas de D-031; `datos-de-ejemplo.py` llega hasta el 21 de diciembre | S24 FE, app `.nube.pruebas` (desinstalada al terminar); `.nube.debug` no se tocó | `verificarDocs` en verde. Base de ejemplo: 25 movimientos, los asientos suman 0. Barra de estado y pestaña del panel lateral tapadas. Visto en las capturas: con un pago de tarjeta por vencer, los botones de la tarjeta se transparentan bajo la barra inferior; en Metas el resumen cuenta 9 días restantes y cada tope divide entre 10. **Pendiente:** corregir esas dos | Claude e instalador |
| 2026-12-22 | "Borrar datos" también cierra la sesión y quita la caché de Mercado, las imágenes descargadas y las fotos del escáner; la foto de un ticket se borra al terminar de leerla | S24 FE; las pruebas en un paquete aparte (desinstalado al terminar) | `check` en verde, 3 pruebas nuevas en `FotosDelEscanerTest`. En el teléfono: pantalla 13/13, con `BorrarDatosTest` nueva. Instalada encima en `.nube.debug` (respaldo `evidencia/privado/respaldo-borrar-datos-completo-20261222-133651`, 11 tablas, base idéntica); abre sin cierres. Con el escáner real: ticket leído a las 13:42 y su foto ya no está en la caché; siguen 6 de versiones anteriores, que se van con "Borrar caché" de Android o "Borrar datos". **Pendiente:** "Borrar datos" con una sesión iniciada | Autor, Claude e instalador |
| 2026-12-22 | Metas cuenta los mismos días en el resumen y en cada tope, la barra inferior es sólida y la app recuerda "Usar sin cuenta". Capturas de `docs/capturas/` repetidas | S24 FE; las pruebas y las capturas en `.nube.pruebas` (desinstalada al terminar) | `check` en verde. Pantalla 14/14, con `ArranqueSinCuentaTest` nueva (la primera corrida falló: esperaba a que el símbolo del login dejara de moverse; se corrigió la prueba). A mano: tras "Usar sin cuenta" y cerrar la app por completo, abre en Inicio; Metas dice "para 10 días"; nada se ve detrás de la barra en claro ni en oscuro. Instalada encima en `.nube.debug` (respaldo `evidencia/privado/respaldo-barra-dias-sin-cuenta-20261222-150313`, 11 tablas, base idéntica) | Claude e instalador |
| 2026-12-22 | Recordatorios: la siguiente alarma se programa antes de mostrar los avisos; `Programador` y `CierreDeSesion` con pruebas (10 nuevas) | S24 FE, `.nube.pruebas` con datos inventados (desinstalada al terminar) | `check` en verde; pantalla 14/14. Una sola alarma, el 31 dic a las 9:00; un aviso de la tarjeta que vence el 23 dic, guardado como entregado y sin repetirse al reabrir; reinstalar la app vuelve a programar la alarma. **Sin probar:** que la alarma suene a su hora, y cerrar una sesión real. No se instaló en `.nube.debug` | Claude e instalador |
| 2026-12-22 | Orden interno: módulo `:core:ui`, `ui/cuentas` y `ui/dictado`, sin imports en círculo entre pantallas (lo revisa `verificarCodigo`), `PaginaKren` y `FilaAvance`, un archivo por apartado de Perfil, tabla de bancos verificados y datos de demostración solo en debug | S24 FE, app `.nube.pruebas` con datos inventados (desinstalada al terminar) | `check` y `assembleRelease` en verde, con pruebas nuevas de `PrivacidadViewModel`. Medición con 10,000 movimientos inventados, en la computadora: el cálculo más pesado (los cuatro periodos de Análisis) tarda 28 ms en segundo plano, así que no se optimizó. Pantalla 14/14; Perfil y sus apartados, Metas y alta de cuenta vistos en claro, y Privacidad y Metas también en oscuro; 0 cierres en logcat. Se vio un defecto anterior a este cambio: en el reloj de flujo una barra larga tapa la etiqueta del día. **Pendiente a mano:** Mercado (pide sesión), "Bloquear al abrir" y los periodos Mes, 30 días y 3 meses de Análisis | Claude e instalador |
| 2026-12-22 | Widget con el Disponible real y atajos para registrar y dictar, meses sin intereses juntos en Inicio y avisos del banco unidos a su pago fijo (D-034) | Computadora; sin teléfono conectado | `check`, `assembleRelease` y `assembleDebug` en verde, con pruebas nuevas de `terminaEl`, `fijoDelAviso`, guardar un aviso con su pago fijo y el monto tapado del widget. La prueba de pantalla nueva compila, pero no se ha corrido. **Pendiente en el S24 FE:** pruebas de pantalla; widget en claro y oscuro y con el monto tapado; registrar y dictar con la app cerrada, abierta y bloqueada; girar con la hoja abierta; texto al 130 %; y un aviso real de Nu de un pago fijo | Claude |
| 2026-12-22 | Préstamos por persona, Análisis por quincena y devoluciones a la tarjeta (D-035) | Computadora; sin teléfono conectado | `check`, `assembleRelease` y `assembleDebug` en verde: 625 pruebas (321 dominio, 153 app, 141 nube, 10 datos), 29 nuevas. Otras 3 (guardar y leer una persona, respaldarla, y el flujo en pantalla) compilan, pero no se han corrido. **Pendiente en el S24 FE:** esas 3 pruebas; crear, prestar, cobrar, editar, archivar y reactivar a una persona; flechas y etiquetas de la quincena; registrar, editar y eliminar una devolución; claro, oscuro y texto al 130 % | Claude |
| 2026-12-23 | Widget, meses sin intereses, avisos unidos a su pago fijo (D-034), préstamos, quincena y devoluciones (D-035): instalación y pruebas en el teléfono | S24 FE por depuración inalámbrica; las pruebas en un paquete aparte, desinstalado al terminar | Instalada como actualización con respaldo previo: base **idéntica** (11 tablas). Base de datos 54/54 y pantalla 16/16, con las 4 pruebas que no se habían corrido. La pantalla dio 14/16 y 15/16 antes: eran fallas de `FlujosDePantallaTest` (datos de una prueba en la siguiente, un texto que ya no sale al abrir la captura y un renglón tapado por la barra de pestañas), corregidas ahí sin tocar la app. **Pendiente a mano:** widget y atajos reales, con el monto tapado y la app cerrada, abierta y bloqueada; girar con la hoja abierta; login con correo y con Google; Mercado y bloqueo; editar, archivar y reactivar a una persona; devoluciones; quincena; claro, oscuro y texto al 130 %; y un aviso real de Nu de un pago fijo | Claude |
