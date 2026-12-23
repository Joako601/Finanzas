<p align="center">
  <img src="docs/imagenes/banner.svg" alt="Kren: finanzas personales para México que funcionan sin internet" width="100%">
</p>

**Finanzas personales para México que funcionan sin internet.**

[![CI](https://github.com/Joako601/Kren/actions/workflows/ci.yml/badge.svg)](https://github.com/Joako601/Kren/actions/workflows/ci.yml)
[![Versión](https://img.shields.io/github/v/release/Joako601/Kren?label=versi%C3%B3n)](https://github.com/Joako601/Kren/releases)
![Android 8.0+](https://img.shields.io/badge/Android-8.0%2B%20(API%2026)-3DDC84?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-2.4-7F52FF?logo=kotlin&logoColor=white)
![Licencia](https://img.shields.io/badge/licencia-todos%20los%20derechos%20reservados-lightgrey)

Kren es una app Android para llevar el dinero del día a día en México. Está pensada para
la quincena, el ciclo de las tarjetas de crédito y las compras a meses sin intereses. Los
datos del libro viven solo en el teléfono: la red se usa para la cuenta opcional, el
catálogo y Mercado, y una regla del build impide que el código de red llegue a la base.

> [!NOTE]
> Es un proyecto personal en desarrollo activo. La versión 1.0 la usa el autor a diario
> en su teléfono, pero todavía no se publica en Google Play
> ([hoja de ruta](docs/hoja-de-ruta.md)).

**Contenido:** [Capturas](#capturas) · [Funciones](#funciones) · [Principios de diseño](#principios-de-diseño) ·
[Arquitectura](#arquitectura) · [Tecnologías](#tecnologías) · [Cómo compilar](#cómo-compilar) ·
[Pruebas](#pruebas) · [Estructura](#estructura-del-repositorio) ·
[Documentación](#documentación) · [Contribuir](#contribuir-y-seguridad) · [Licencia](#licencia)

## Capturas

<p align="center">
  <picture><source media="(prefers-color-scheme: dark)" srcset="docs/capturas/oscuro-inicio.png"><img src="docs/capturas/claro-inicio.png" alt="Inicio: disponible real, cuentas, tarjeta y pagos fijos" width="260"></picture>
  <picture><source media="(prefers-color-scheme: dark)" srcset="docs/capturas/oscuro-captura.png"><img src="docs/capturas/claro-captura.png" alt="Hoja para registrar un gasto de 236 pesos" width="260"></picture>
  <picture><source media="(prefers-color-scheme: dark)" srcset="docs/capturas/oscuro-tarjeta.png"><img src="docs/capturas/claro-tarjeta.png" alt="Tarjeta Nu: ciclo, uso de la línea y compras a meses" width="260"></picture>
<br>
  <picture><source media="(prefers-color-scheme: dark)" srcset="docs/capturas/oscuro-analisis.png"><img src="docs/capturas/claro-analisis.png" alt="Análisis: saldo proyectado de 30 días y flujo del mes" width="260"></picture>
  <picture><source media="(prefers-color-scheme: dark)" srcset="docs/capturas/oscuro-metas.png"><img src="docs/capturas/claro-metas.png" alt="Metas: topes de gasto por categoría" width="260"></picture>
  <picture><source media="(prefers-color-scheme: dark)" srcset="docs/capturas/oscuro-movimientos.png"><img src="docs/capturas/claro-movimientos.png" alt="Movimientos del mes agrupados por día" width="260"></picture>
</p>

<p align="center"><sub>Datos inventados. Se muestran en claro u oscuro según el tema de GitHub.</sub></p>

## Funciones

| Área | Qué hace |
|---|---|
| **Movimientos** | Gastos, ingresos y transferencias entre cuentas propias, en partida doble. Búsqueda y filtros por tipo, cuenta y categoría. |
| **Captura sin teclear** | Sugerencias a partir de los avisos del banco (Nu verificado), dictado procesado en el teléfono ("gasté 150 en comida") y foto del ticket, que llena monto, fecha y comercio. Nada se guarda sin confirmar. |
| **Tarjetas de crédito** | Fechas de corte y de pago, captura del estado de cuenta (pago para no generar intereses y pago mínimo), saldo a favor y predicción del siguiente ciclo con su margen de error. |
| **Meses sin intereses** | Compras a 3, 6, 9, 12, 18 o 24 meses, con la mensualidad repartida en cada corte. |
| **Disponible real** | El saldo más bajo que tendrás en los próximos 30 días, después de pagos fijos, tarjetas y metas. Incluye una línea de tiempo día por día. |
| **Pagos y cobros fijos** | Quincenales, mensuales o cada *n* días. Se registran con un toque y avisan un día antes. |
| **Recordatorios** | Avisos antes del corte, para capturar el estado de cuenta y antes de la fecha límite de pago (con el monto). Las alarmas sobreviven a un reinicio del teléfono. |
| **Análisis** | Flujo del mes, gasto por categoría, curva de liquidez y patrimonio neto, comparados con el periodo anterior. |
| **Metas y topes** | Metas de ahorro con historial de aportes y topes de gasto por categoría, con aviso desde el 80 %. |
| **Respaldo** | Respaldo cifrado con tu contraseña (PBKDF2 + AES-GCM), restauración en una sola transacción y exportación a CSV. |
| **Mercado** (con cuenta: correo o Google) | Tipos de cambio, CETES, días inhábiles y un catálogo de tarjetas comparado con tu propio uso, calculado en el teléfono. |
| **Privacidad** | Modo discreto que oculta los montos, desbloqueo con huella o PIN, pantallas protegidas contra capturas y opción de borrar todos los datos. Qué sale del teléfono y qué no está en [privacidad.md](docs/privacidad.md). |

## Principios de diseño

- **El libro no sale del teléfono.** La red vive solo en `:feature:nube`, que no puede
  depender de la base; si alguien lo intenta, el build falla ([D-026](docs/decisiones.md#d-026-una-sola-distribución-la-nube)).
- **El dinero nunca es `Double`.** Se guarda como `Long` de centavos dentro de una
  `value class` ([D-003](docs/decisiones.md#d-003-dinero-como-long-de-centavos-en-una-value-class)).
- **Partida doble.** Cada movimiento son asientos que suman cero, así que los saldos
  siempre cuadran ([D-002](docs/decisiones.md#d-002-partida-doble)).
- **Actualizar nunca borra datos.** Cada cambio de esquema trae su migración de Room
  y su prueba, desde la versión 1 ([D-012](docs/decisiones.md#d-012-actualizar-sin-perder-datos-migraciones-obligatorias-desde-la-versión-1)).
- **Dominio puro.** `:core:domain` es Kotlin Multiplatform (JVM y JS), así que no puede
  importar nada de Android por accidente ([D-004](docs/decisiones.md#d-004-el-dominio-tiene-dos-objetivos-jvm-y-js-para-que-la-regla-de-pureza-sea-real)).
- **Dependencias verificadas.** Cada artefacto descargado se comprueba contra su SHA-256
  ([D-010](docs/decisiones.md#d-010-verificación-de-dependencias-con-sha-256)).

## Arquitectura

```mermaid
flowchart LR
    app[":app<br/>Compose · ViewModels"]
    data[":core:data<br/>Room · respaldo cifrado"]
    domain[":core:domain<br/>Kotlin Multiplatform<br/>reglas y puertos"]
    nube[":feature:nube<br/>Firebase Auth · REST<br/>único módulo con red"]
    ui[":core:ui<br/>botones y movimiento"]
    voz[":core:voz<br/>dictado en el teléfono"]

    app --> data
    app --> domain
    data -->|"api"| domain
    app --> nube
    app --> ui
    app --> voz
    nube --> ui
    nube --> voz
    nube --> domain
    nube -.-x|prohibido| data
```

El dominio define los puertos (`RepositorioLibro`, `RepositorioTarjetas`, …) y
`:core:data` los implementa con Room. La app los conecta a mano, sin un framework de
inyección ([D-007](docs/decisiones.md#d-007-inyección-de-dependencias-manual-koin-pospuesto)).
Cada flecha la verifica el build: si `:feature:nube` intentara leer la base, `check` falla.
En [docs/arquitectura.md](docs/arquitectura.md) están el contexto, los flujos (gasto, avisos
del banco, Mercado, respaldo, desbloqueo), el esquema de la base y la estrategia de pruebas.

## Tecnologías

| Capa | Herramientas |
|---|---|
| Lenguaje | Kotlin 2.4 (JVM 17), Kotlin Multiplatform en el dominio |
| UI | Jetpack Compose (BoM 2026.09), Material 3, Lottie, BiometricPrompt |
| Datos | Room 2.8 con migraciones automáticas y esquemas exportados, kotlinx-datetime |
| Concurrencia | Coroutines y Flow |
| Pruebas | Kotest (dominio, JVM y JS), JUnit 4, AndroidX Test, pruebas de Compose |
| Build | Gradle con catálogo de versiones, AGP 9.5, KSP, verificación SHA-256 |
| En el teléfono | `SpeechRecognizer` local, ML Kit (documentos, texto y QR) vía Play Services |
| Nube (opcional) | Firebase Auth y Credential Manager, solo en `:feature:nube` |

Cada dependencia está justificada, con la alternativa que se descartó, en
[docs/decisiones.md](docs/decisiones.md#dependencias-y-su-razón).

## Cómo compilar

### Requisitos

- JDK 17 o superior (el proyecto se desarrolla con JDK 21)
- Android SDK con la plataforma 37 (Android Studio la descarga sola)
- Un teléfono con Android 8.0 (API 26) o superior

### Pasos

```bash
git clone https://github.com/Joako601/Kren.git
cd Kren
./gradlew :app:assembleDebug
```

El APK queda en `app/build/outputs/apk/debug/`. También puedes abrir la carpeta
en Android Studio y ejecutar la configuración `app`.

### Variantes

El paquete es `io.github.joako601.finanzas.nube`: conserva el nombre anterior del proyecto porque
Android trataría otro paquete como otra app, sin los datos. Hay tres tipos de build: `debug` (sufijo `.debug`), `pruebas`
(`.pruebas`, para las pruebas instrumentadas sin tocar los datos de la app instalada) y
`release` (R8 con reducción de recursos).

La app compila sin credenciales. Para que funcione el inicio de sesión,
copia `firebase.properties.ejemplo` como `firebase.properties` y llena los valores. Ese
archivo está en `.gitignore`.

## Pruebas

```bash
./gradlew check                                  # dominio (JVM y JS), app y datos en la JVM, guardias y docs
./gradlew :core:data:connectedDebugAndroidTest   # Room, migraciones y respaldo, en un dispositivo
./gradlew :app:connectedPruebasAndroidTest        # UI y accesibilidad, en un dispositivo
```

Cada versión se instala encima de la anterior en un teléfono real y se compara la
huella de la base antes y después. El registro de esas pruebas está en
[docs/verificacion.md](docs/verificacion.md).

## Estructura del repositorio

```text
app/                     UI en Compose, ViewModels y recordatorios
core/domain/             reglas de negocio puras (KMP)
core/data/               Room, DAOs, respaldo cifrado y esquemas exportados
core/ui/                 botones, animaciones y página base que comparten app y nube
core/voz/                dictado procesado en el teléfono (registrar y buscar hablando)
feature/nube/            sesión, catálogo, Mercado, asistente y red
herramientas/            registrador de notificaciones, scripts de medición y datos de ejemplo
gradle/                  catálogo de versiones, verificación y guardia de dependencias
docs/                    arquitectura, decisiones, privacidad, glosario, capturas y verificación
scripts/                 instalación en un teléfono sin perder datos
```

## Documentación

El índice completo está en [docs/README.md](docs/README.md).

- [Arquitectura](docs/arquitectura.md): contexto, módulos, capas, flujos, base de datos y pruebas.
- [Decisiones](docs/decisiones.md): un registro tipo ADR, de D-001 a D-035, con índice.
- [Privacidad y modelo de amenazas](docs/privacidad.md): qué se guarda, qué sale y por qué.
- [Glosario](docs/glosario.md): corte, MSI, disponible real y las demás palabras del dominio.
- [Reglas de código](docs/reglas-de-codigo.md): responsabilidades, capas y guardias.
- [Hoja de ruta](docs/hoja-de-ruta.md) y [cambios](CHANGELOG.md).
- [Verificación](docs/verificacion.md): la evidencia de cada versión.
- Un README por módulo: [`:app`](app/README.md), [`:core:domain`](core/domain/README.md),
  [`:core:data`](core/data/README.md), [`:core:ui`](core/ui/README.md), [`:core:voz`](core/voz/README.md),
  [`:feature:nube`](feature/nube/README.md).

La tarea `verificarDocs` corre con `check` y falla si un enlace se rompe o si la
documentación deja de cuadrar con el código.

## Contribuir y seguridad

Los reportes de errores y las ideas son bienvenidos. Usa las plantillas de *issues* y
lee [CONTRIBUTING.md](CONTRIBUTING.md) antes de abrir un *pull request*. Si encuentras
una vulnerabilidad, no abras un *issue* público: sigue [SECURITY.md](SECURITY.md).
Este proyecto se rige por un [código de conducta](CODE_OF_CONDUCT.md).

## Licencia

Copyright © 2026 Joako601. Todos los derechos reservados.

El código está publicado para que se pueda leer y evaluar, pero no tiene licencia de
código abierto. No se permite copiarlo, modificarlo ni distribuirlo sin permiso escrito
del autor. Consulta [LICENSE](LICENSE).
