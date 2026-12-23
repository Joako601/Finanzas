<p align="center">
  <img src="docs/imagenes/banner.svg" alt="Kren: finanzas personales para México, sin internet. Una línea baja por escalones hasta un punto verde, el disponible real, y vuelve a subir con la quincena." width="100%">
</p>

# Kren

[![CI](https://github.com/Joako601/Kren/actions/workflows/ci.yml/badge.svg)](https://github.com/Joako601/Kren/actions/workflows/ci.yml)
[![Versión](https://img.shields.io/github/v/release/Joako601/Kren?label=versi%C3%B3n)](https://github.com/Joako601/Kren/releases)
![Android 8.0+](https://img.shields.io/badge/Android-8.0%2B%20(API%2026)-3DDC84?logo=android&logoColor=white)
[![Licencia](https://img.shields.io/badge/licencia-todos%20los%20derechos%20reservados-lightgrey)](LICENSE)

Kren es una app Android que calcula cuánto puedes gastar hoy sin quedarte corto antes de la
próxima quincena, para quien maneja efectivo, débito y tarjetas de crédito en México.

El saldo del banco no descuenta la renta de la próxima semana ni el pago de la tarjeta. Kren
proyecta tus próximos 30 días y muestra el punto más bajo al que llegará tu dinero: el
**disponible real**. Tus movimientos se guardan solo en el teléfono, y el módulo que habla con
internet no puede leerlos: si alguien agrega esa dependencia, el build falla.

## Estado

En desarrollo. La versión 1.0.0 salió el 26 de noviembre de 2026 y el autor usa la app a diario. No
está en Google Play ni tiene un APK para descargar: hay que compilarla. Ve los
[cambios](CHANGELOG.md) y la [hoja de ruta](docs/hoja-de-ruta.md).

## Capturas

<p align="center">
  <picture><source media="(prefers-color-scheme: dark)" srcset="docs/capturas/oscuro-inicio.png"><img src="docs/capturas/claro-inicio.png" alt="Inicio: disponible real, cuentas y tarjeta de crédito" width="260"></picture>
  <picture><source media="(prefers-color-scheme: dark)" srcset="docs/capturas/oscuro-tarjeta.png"><img src="docs/capturas/claro-tarjeta.png" alt="Detalle de una tarjeta: ciclo, uso de la línea y compras a meses" width="260"></picture>
  <picture><source media="(prefers-color-scheme: dark)" srcset="docs/capturas/oscuro-metas.png"><img src="docs/capturas/claro-metas.png" alt="Metas: topes de gasto por categoría y cuánto queda para el mes" width="260"></picture>
</p>

<p align="center"><sub>Datos inventados. Hay más capturas en <a href="docs/funciones.md#capturas">funciones</a>.</sub></p>

## Qué hace

- **Dice cuánto puedes gastar.** Resta de tus próximos 30 días los pagos fijos, las tarjetas y lo
  apartado en metas, y muestra el saldo más bajo.
- **Registra un gasto sin teclear.** Lee el aviso del banco, lo que dictas o la foto de un ticket
  y llena la hoja. Nada se guarda hasta que confirmas.
- **Sigue el ciclo de cada tarjeta.** Avisa antes del corte y de la fecha límite, con el monto para
  no generar intereses, y reparte las compras a meses en cada corte.
- **Muestra en qué se va el dinero.** Compara el flujo y el gasto por categoría con el periodo
  anterior, por quincena o por mes, y avisa cuando un tope llega al 80 %.
- **Separa los préstamos.** Lleva por persona lo que te deben y lo que debes, sin contarlo como gasto.
- **Respalda sin subir nada.** Crea un archivo cifrado con tu contraseña y exporta a CSV.

La lista completa está en [docs/funciones.md](docs/funciones.md).

## Inicio rápido

Necesitas:

- JDK 17 o superior.
- El SDK de Android con la plataforma 37. Android Studio lo instala y crea `local.properties`; si
  compilas solo por terminal, pon su ruta en la variable `ANDROID_HOME`.
- Un teléfono con Android 8.0 o superior, si quieres instalarla.

```bash
git clone https://github.com/Joako601/Kren.git
cd Kren
./gradlew :app:assembleDebug
```

Funcionó si termina en `BUILD SUCCESSFUL` y existe `app/build/outputs/apk/debug/app-debug.apk`.
Para instalarla, conecta el teléfono con la depuración USB activada y corre
`./gradlew :app:installDebug`.

No hacen falta credenciales: sin ellas, la app abre con el aviso "Firebase no está configurado" y
**Volver** la abre sin cuenta. Para iniciar sesión, sigue los pasos de
[`:feature:nube`](feature/nube/README.md#configuración).

## Arquitectura

Kotlin 2.4, Jetpack Compose, Room y Coroutines, en seis módulos con puertos y adaptadores.

```mermaid
flowchart LR
    app[":app<br/>pantallas y ViewModels"]
    data[":core:data<br/>Room · respaldo cifrado"]
    domain[":core:domain<br/>reglas y puertos<br/>Kotlin Multiplatform"]
    nube[":feature:nube<br/>sesión y Mercado<br/>código de red"]
    ui[":core:ui<br/>botones y movimiento"]
    voz[":core:voz<br/>dictado en el teléfono"]

    app --> data
    app --> domain
    app --> nube
    app --> ui
    app --> voz
    data --> domain
    nube --> domain
    nube --> ui
    nube --> voz
    nube -.-x|prohibido| data
```

| Decisión | Motivo |
|---|---|
| [El código de red vive en un módulo sin acceso a la base](docs/decisiones.md#d-026-una-sola-distribución-la-nube) | Lo que habla con internet no tiene cómo abrir tus movimientos |
| [Partida doble](docs/decisiones.md#d-002-partida-doble) | Transferencias, pagos de tarjeta y compras a meses usan el mismo mecanismo, y los saldos siempre cuadran |
| [Dinero en centavos, como `Long`](docs/decisiones.md#d-003-dinero-como-long-de-centavos-en-una-value-class) | `Double` no representa 0.10 exacto |
| [Dominio con dos objetivos, JVM y JS](docs/decisiones.md#d-004-el-dominio-tiene-dos-objetivos-jvm-y-js-para-que-la-regla-de-pureza-sea-real) | El compilador rechaza cualquier import de Android o de Java en las reglas |
| [Una migración probada por cada cambio de esquema](docs/decisiones.md#d-012-actualizar-sin-perder-datos-migraciones-obligatorias-desde-la-versión-1) | Actualizar la app no borra datos |

Los flujos, la base de datos y el manejo de fallos están en
[docs/arquitectura.md](docs/arquitectura.md).

## Limitaciones conocidas

- Solo los avisos de Nu se leen con un formato verificado. Los de otras apps se leen de forma
  genérica y se marcan como no verificados.
- Mercado y el asistente necesitan una cuenta y el
  [backend](https://github.com/Joako601/Finanzas-backend), que vive en otro repositorio.
- La base no está cifrada dentro del teléfono: la protege el almacenamiento privado de Android.
- El escáner solo lee tickets. Al usarlo, ML Kit envía a Google datos de uso, sin la foto ni el texto.
- El respaldo es manual y, si olvidas la contraseña, no se puede abrir.

## Pruebas

```bash
./gradlew check
```

Corre las pruebas en la JVM, lint y las guardias de permisos, dependencias, código y documentación.
Al 23 de diciembre de 2026 son 628 pruebas, contadas en los reportes de esa corrida. Las que
necesitan un teléfono están en [CONTRIBUTING.md](CONTRIBUTING.md#preparar-el-entorno).

## Documentación

- [Índice](docs/README.md): por dónde empezar según lo que buscas.
- [Funciones](docs/funciones.md): qué hace cada parte de la app, con capturas.
- [Arquitectura](docs/arquitectura.md): módulos, flujos, base de datos y fallos.
- [Decisiones](docs/decisiones.md): el porqué, de D-001 a D-036.
- [Privacidad y modelo de amenazas](docs/privacidad.md): qué se guarda y qué sale del teléfono.

## Contribuir y seguridad

Los reportes de errores y las ideas son bienvenidos: lee [CONTRIBUTING.md](CONTRIBUTING.md) y el
[código de conducta](CODE_OF_CONDUCT.md). Las vulnerabilidades se reportan en privado, como indica
[SECURITY.md](SECURITY.md).

## Autor

**Joaquin Uriona**, Backend Developer Jr. Autor de la app y de su
[backend](https://github.com/Joako601/Finanzas-backend).
[GitHub](https://github.com/Joako601) · [LinkedIn](https://www.linkedin.com/in/joaquin-uriona-3b47133ab/)

## Licencia

Copyright © 2026 Joako601. Todos los derechos reservados: puedes leer y evaluar el código, pero no
usarlo, copiarlo, modificarlo ni distribuirlo sin permiso escrito. Los componentes de terceros
conservan su propia licencia. El texto completo está en [LICENSE](LICENSE).
