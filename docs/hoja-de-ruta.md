# Hoja de ruta

Estado al 2026-12-22: **Kren 1.0.0 publicada** (`versionCode` 12, base v7). Lo hecho después está en
desarrollo, sin publicar y con la base en v9. Ver [CHANGELOG.md](../CHANGELOG.md). Se actualiza al cerrar cada módulo. El detalle de cada decisión
está en `decisiones.md` y la evidencia en `verificacion.md`.

## Hecho

| Módulo | Versión | Evidencia |
|---|---|---|
| Base del proyecto: Gradle, catálogo de versiones, verificación de dependencias, dominio multiplataforma con guardia de pureza | — | D-004, D-010 |
| Ingresos y egresos manuales con partida doble, cuentas de efectivo y débito | versionCode 1 | 23 pruebas de dominio, 7 de Room, prueba manual en el S24 FE |
| Tarjetas de crédito: alta, compras, pagos, captura de estado de cuenta, situación del ciclo | versionCode 2 | 48 pruebas de dominio, 13 de Room con migración 1→2, recorrido en emulador |
| Identidad visual propia en claro y oscuro; Guardar fijo sobre el teclado | versionCode 3 | Capturas en `evidencia/`, instalada en el S24 FE |
| Registrador de notificaciones (herramienta de la fase 0) | — | Corrió del 2026-11-20 al 2026-12-02 en el S24 FE: 35 avisos, sin cortes |
| Captura automática desde los avisos del banco: Nu verificado, otras apps sin verificar, pendientes por confirmar en Inicio (D-027) | — | 12 pruebas del lector, 1 del ViewModel, migración 7→8; instalada en el S24 FE |
| Recordatorios: antes del corte, capturar estado de cuenta, pago con monto | versionCode 4 | 12 pruebas del plan, 15 de Room, recorrido con reloj movido y reinicio en emulador; falta la medición de dos semanas en el S24 FE |
| Disponible real y línea de tiempo de 30 días (D-017) | versionCode 6 | 24 pruebas de dominio; sin cambios en la base; revisada por el autor en el S24 FE (TalkBack pendiente) |
| Respaldo cifrado con contraseña, restauración con simulacro y exportación a CSV (D-018) | versionCode 7 | 15 pruebas en la JVM, 7 de Room en el S24 FE con el simulacro, 8 del ViewModel; instalada en el S24 FE y simulacro real hecho por el autor |
| Editar movimientos, transferencias entre cuentas propias y `targetSdk` 37 (D-019) | versionCode 8 | 5 pruebas de dominio, 3 de Room en el S24 FE, 6 del ViewModel; instalada en el S24 FE |
| Saldo a favor en la tarjeta y faltante que cuadra con el disponible | versionCode 9 | 5 pruebas de dominio, una con el caso real; instalada en el S24 FE |
| Tarjetas en carrusel de lado con círculos de posición; todas del mismo tamaño | versionCode 10 y 11 | `CarruselTarjetasTest` (3 casos) en el S24 FE al 0.9 y al 130 %; capturas en claro, oscuro y al 130 % |
| Pagos y cobros fijos: periodicidades, registro de un toque, aviso un día antes, categoría de impuestos (D-016) | versionCode 5 | 14 pruebas de dominio, 4 del ViewModel, 24 de Room en el S24 FE; instalada en el S24 FE con migración 3→4 verificada sobre datos reales |
| Base de distribución nube opcional y aislada (`privada` / `nube`, `:feature:nube`, Firebase Auth manual, guardias de permisos y dependencias, contrato `RepositorioSesion` y placeholders; D-020, D-021) | — | `./gradlew check`, `aapt2 dump permissions` en `privadaRelease` y `nubeDebug`, contraprueba de guardia de dependencias, 5 pruebas JVM de sesión. Las dos distribuciones se unieron después en una (D-026) |
| **Kren 1.0**: compras a MSI, bienvenida, búsqueda y filtros, Análisis, Metas y topes, Perfil (privacidad, archivar, tema, horas de aviso), login en dos pasos en nube (D-022, D-023, D-024) | versionCode 12 · v1.0.0 | `./gradlew check` y CI; Room 49/49 y app 7/7 en el S24 FE; instalada encima sin perder datos |
| Mercado: divisas con alertas, indicadores, días inhábiles, catálogo y comparador con el uso propio (D-025) | En desarrollo | Filas del 2026-11-26 en `verificacion.md` |
| Una sola distribución: se retira `privada` y queda el paquete `.nube` (D-026) | En desarrollo | Fila del 2026-12-01 |
| Desbloqueo con `BiometricPrompt` y modo discreto en todas las pestañas (D-028) | En desarrollo | Fila del 2026-12-02 |
| Foto del ticket: monto, fecha y comercio (D-029). Recibos y estados de cuenta no se leen | En desarrollo | Pruebas del lector con el texto de cuatro tickets reales |
| Movimiento propio, gráficas de Análisis, eliminar rasgando el ticket y tutorial en cuaderno (D-030 a D-033) | En desarrollo | Filas del 2026-12-14 al 2026-12-17; capturas repetidas el 2026-12-22 |
| Widget y atajos, meses sin intereses juntos y avisos unidos a su pago fijo (D-034) | En desarrollo | Fila del 2026-12-22 |
| Préstamos por persona, Análisis por quincena y devoluciones a la tarjeta (D-035) | En desarrollo | Fila del 2026-12-22 |
| Una sola medida para títulos, filas e interruptores (D-036) | En desarrollo | Fila del 2026-12-23 |
| Girar no pierde trabajo, fondos revisados en el dominio, un solo cálculo del disponible y un solo guardado de formularios | En desarrollo | Filas del 2026-12-22: base 52/52 y pantalla 12/12 en el S24 FE |

## Siguiente, en orden

1. ~~Instalar el registrador de notificaciones~~ (hecho; corre dos semanas).
2. ~~Recordatorios~~ (hecho; corre la medición de dos semanas con
   `herramientas/medir-recordatorios.sh`).
3. ~~Pagos recurrentes e ingresos esperados~~ (hecho, D-016; instalado en el S24 FE).
4. ~~Compras a MSI~~ (hecho en la 1.0, D-022; antes pospuesto el 2026-11-19: el autor todavía no lo usa; el disponible
   real trata una compra a meses como deuda completa hasta entonces, S9): repartidas en los estados de cuenta siguientes; el gasto cuenta
   el mes de la compra y el flujo, mes a mes.
5. ~~Línea de tiempo de 30 días y "disponible real"~~ (hecho, D-017).
6. ~~Exportación CSV y respaldo cifrado~~ (hecho, D-018; simulacro real en el S24 FE).
7. ~~Pequeños pendientes~~ (hecho: editar movimientos, transferencias, `targetSdk` 37;
   D-019). El botón Registrar no tenía nombre para TalkBack: lo encontró y lo cubre
   `AccesibilidadTest` en el S24 FE. Queda escuchar con TalkBack los símbolos.

Con eso queda completo el alcance de la **versión 0.1**.

## Antes de la prueba cerrada en Google Play

- Modelo de amenazas (STRIDE, LINDDUN, MASVS L1 + privacidad) y casos del MASTG con
  evidencia.
- Decidir SQLCipher y el diseño de llaves (Keystore, recuperación).
- Métricas numéricas aprobadas: tiempo para registrar un gasto, arranque en frío en
  gama baja, retraso máximo de un recordatorio.
- Prueba de usabilidad con cinco personas.
- Plan de pruebas por marca con datos de mercado de México.
- Cómo se cobra sin romper "sin internet" y qué reciben los usuarios de Huawei.

## Versión 0.2: captura automática

Lector de notificaciones diseñado a partir del corpus del registrador, con movimientos
pendientes de confirmar con un toque. Hecho para Nu (D-027); falta ver rechazos y
devoluciones, y avisos reales de otros bancos.

## Fase 0 de evidencia (en paralelo)

| Material | Estado |
|---|---|
| Notificaciones bancarias reales | Hecho: 35 avisos de Nu y Mercado Pago en 12 días (D-027) |
| Estados de cuenta | Reemplazado por la captura dentro de la app (D-011) |
| Regulación y contratos (Banxico, CONDUSEF, CNBV) | Pendiente |
| Recibos de servicios | Pendiente; necesario para el paso 3 |
| Reseñas de competidores y mercado de teléfonos | Pendiente; necesario antes de Play |
| Gastos propios | Se están capturando en la app |
