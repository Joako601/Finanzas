# `:app`

La app Android: pantallas, ViewModels, el punto de composición y todo lo que necesita el
sistema operativo (alarmas, lector de notificaciones, escáner, bloqueo). Las reglas no viven
aquí: se llaman en [`:core:domain`](../core/domain/README.md).

## Mapa

| Ruta | Contenido |
|---|---|
| `FinanzasApp`, `Contenedor` | Arranque y composición manual de dependencias (D-007) |
| `MainActivity`, `ContenidoApp`, `RaizViewModel` | Splash, bloqueo con `BiometricPrompt` (D-028) y raíz de la navegación |
| `ui/navegacion` | Barra inferior y contenedor de pestañas, con estado propio (D-008) |
| `ui/movimientos` | Inicio: lista, hoja de captura, bienvenida, cuentas, transferencias, avisos del banco |
| `ui/tarjetas`, `ui/disponible`, `ui/analisis`, `ui/metas`, `ui/recurrentes` | Una carpeta por área, cada una con su ViewModel |
| `ui/perfil`, `ui/respaldo` | Ajustes, privacidad, categorías, respaldo cifrado y CSV |
| `ui/escaneo` | `rememberEscaner`: ML Kit (documento, texto, QR) y entrega de renglones al dominio (D-029) |
| `ui/componentes`, `ui/tema` | Componentes compartidos e identidad visual propia (D-014) |
| `recordatorios` | `Programador`, receptores de alarma y de reinicio (D-015) |
| `lectura` | `ServicioLecturaBancos` (`NotificationListenerService`) y sus preferencias (D-027) |
| `mercado` | Fuente de datos públicos que conecta Mercado con el uso propio calculado aquí |

Las reglas de clase y capa (qué va en un ViewModel y qué en el dominio) están en
[reglas-de-codigo.md](../docs/reglas-de-codigo.md).

## Tipos de build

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

```bash
./gradlew :app:testDebugUnitTest                # ViewModels en la JVM
./gradlew :app:connectedPruebasAndroidTest      # UI y accesibilidad en un teléfono
```
