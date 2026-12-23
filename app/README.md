# `:app`

La app Android: pantallas, ViewModels, el punto de composición y todo lo que necesita el
sistema operativo (alarmas, lector de notificaciones, escáner, bloqueo). Las reglas no viven
aquí: se llaman en [`:core:domain`](../core/domain/README.md).

## Mapa

| Ruta | Contenido |
|---|---|
| `KrenApp`, `Contenedor` | Arranque y composición manual de dependencias (D-007) |
| `MainActivity`, `ContenidoApp`, `RaizViewModel` | Splash, bloqueo con `BiometricPrompt` (D-028) y raíz de la navegación |
| `ui/navegacion` | Barra inferior y contenedor de pestañas, con estado propio (D-008) |
| `ui/Formulario.kt` | Una sola forma de guardar hojas y diálogos: "guardando", "no se pudo guardar" y no cerrarse a la mitad |
| `ui/cuentas` | Efectivo, débito y tarjetas: alta, edición, archivar y con cuál se registra. Lo usan Inicio, Perfil, Análisis y Tarjetas |
| `ui/dictado` | Palabras de cada categoría para registrar hablando |
| `ui/movimientos` | Inicio: lista, hoja de captura, tutorial (D-033), transferencias, búsqueda y avisos del banco. `DialogosDePagos` también lo usa Análisis |
| `ui/tarjetas`, `ui/disponible`, `ui/analisis`, `ui/metas`, `ui/recurrentes` | Una carpeta por área, con un ViewModel por pantalla o flujo |
| `ui/perfil`, `ui/respaldo` | Ajustes, privacidad, categorías, respaldo cifrado y CSV |
| `ui/escaneo` | `rememberEscaner` y `EscaneoViewModel`: ML Kit lee la foto (documento, texto, QR) y el dominio la interpreta (D-029) |
| `ui/componentes`, `ui/tema` | Componentes compartidos e identidad visual propia (D-014) |
| `recordatorios` | `Programador`, receptores de alarma y de reinicio (D-015) |
| `lectura` | `ServicioLecturaBancos` (`NotificationListenerService`) y sus preferencias (D-027) |
| `mercado` | Fuente de datos públicos que conecta Mercado con el uso propio calculado aquí |

Las reglas de clase y capa (qué va en un ViewModel y qué en el dominio) están en
[reglas-de-codigo.md](../docs/reglas-de-codigo.md).

## Tipos de build

El paquete conserva `finanzas`, el nombre anterior del proyecto: Android trataría otro paquete como
otra app, sin los datos.

| Tipo | Paquete | Para qué |
|---|---|---|
| `debug` | `io.github.joako601.finanzas.nube.debug` | Desarrollo |
| `pruebas` | `….nube.pruebas` | Pruebas instrumentadas sin tocar los datos de la app instalada |
| `release` | `io.github.joako601.finanzas.nube` | R8 y reducción de recursos |

## Guardias que corren con `check`

- `verificarPermisos*`: lista cerrada de permisos en el manifiesto fusionado
  ([privacidad.md](../docs/privacidad.md#permisos)).
- `verificarCodigo`: tamaño de clases y funciones, imports sin uso.
- `verificarDocs`: enlaces y números de la documentación ([docs/README.md](../docs/README.md)).

## Pruebas

Las pruebas usan el tipo de build `pruebas` (`testBuildType`), también en la JVM: `testDebugUnitTest`
no existe en este módulo.

```bash
./gradlew :app:testPruebasUnitTest              # ViewModels en la JVM
./gradlew :app:connectedPruebasAndroidTest      # UI y accesibilidad en un teléfono
```
