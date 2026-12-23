# Cómo contribuir

Gracias por tu interés en Kren. Es un proyecto personal con el código publicado y
**todos los derechos reservados** (ver [LICENSE](LICENSE)). Por eso los reportes de
errores y las ideas son la mejor forma de ayudar. Si quieres enviar código, abre antes
un issue para platicarlo.

## Reportar un error o proponer una idea

1. Busca en los [issues](https://github.com/Joako601/Kren/issues) si ya existe.
2. Usa la plantilla que corresponda.
3. **Nunca incluyas datos financieros reales** (saldos, números de tarjeta, capturas con
   montos verdaderos). Usa el modo discreto o datos de prueba.

Las vulnerabilidades no van en issues públicos: sigue [SECURITY.md](SECURITY.md).

## Preparar el entorno

Requisitos y pasos en el [README](README.md#inicio-rápido). El proyecto se desarrolla con JDK 21, y
también puedes abrir la carpeta en Android Studio y ejecutar la configuración `app`. Antes de abrir un
pull request, esto debe pasar en verde:

```bash
./gradlew check
```

Si tu cambio toca la base de datos, también estas, en un dispositivo:

```bash
./gradlew :core:data:connectedDebugAndroidTest
./gradlew :app:connectedPruebasAndroidTest
```

### Problemas comunes

| Síntoma | Causa y solución |
|---|---|
| `Dependency verification failed` | Cambió una dependencia y su hash no está en `gradle/verification-metadata.xml`. Corre `./gradlew --write-verification-metadata sha256 help` y revisa el diff antes de subirlo (D-010). |
| Falla `verificarPermisos<Variante>` | Una librería agregó un permiso. El reporte de fusión `app/build/outputs/logs/manifest-merger-*-report.txt` dice cuál; quítalo con `tools:node="remove"` o justifícalo en `docs/decisiones.md`. |
| Falla `verificarDependencias` | Una dependencia quedó en el módulo equivocado (por ejemplo, red en `:core:*`). El detalle está en `build/reportes/dependencias/verificarDependencias.txt` del módulo. |
| Falla `verificarCodigo` | Una clase o función pasó el límite, o hay un import sin uso. Parte la clase en lugar de subir el límite ([reglas-de-codigo.md](docs/reglas-de-codigo.md)). |
| Falla `verificarDocs` | Un enlace o ancla rota, una D-xxx que no existe o un "esquema vN" viejo. La lista está en `app/build/reportes/docs/verificarDocs.txt` ([docs/README.md](docs/README.md#cómo-se-mantiene-al-día)). |
| Una advertencia del compilador rompe el build | En producción las advertencias son errores. Corrige la causa o usa `@Suppress` con el motivo. |
| Room pide un esquema que no existe | Subiste `version` sin agregar el JSON que exporta Room en `core/data/schemas/`. Compila y súbelo con el cambio. |
| El inicio de sesión no hace nada | Falta `firebase.properties`. Para Google, además, el SHA-1 del certificado con que firmas debe estar registrado en Firebase. |
| No aparece el micrófono | El teléfono no tiene reconocimiento de voz sin red para español. Revisa con `adb logcat -s Dictado`. |

## Reglas del proyecto

Estas reglas existen para no perder los datos de nadie y no romper la privacidad:

- **Migraciones obligatorias.** Cada cambio de esquema sube la versión de Room, exporta
  el esquema a `core/data/schemas/` y agrega su prueba de migración. Nunca se usa
  `fallbackToDestructiveMigration` (D-012).
- **Sube el `versionCode`** de `app/build.gradle.kts` en cada versión que se instale.
- **El dominio es puro.** `:core:domain` no importa nada de Android ni de la JVM. El
  build lo comprueba al compilar para JS (D-004).
- **Dinero en centavos.** Nunca `Double` ni `Float` para montos (D-003).
- **Red solo en `:feature:nube`.** Nada de librerías HTTP en `:core:*`, y `:feature:nube`
  no ve `:core:data` (D-020, D-026).
- **Dependencias nuevas.** Van en `gradle/libs.versions.toml`, con su hash en
  `gradle/verification-metadata.xml` y su razón (más la alternativa descartada) en
  `docs/decisiones.md`. Para regenerar los hashes:
  `./gradlew --write-verification-metadata sha256 help`, y revisa el diff.
- **Decisiones.** Una decisión de arquitectura nueva se anota como `D-0xx` en
  `docs/decisiones.md`, con fecha, contexto, decisión y consecuencias.
- **Textos.** Todo texto visible va en `strings.xml`, en español de México.
- **Documentación en el mismo cambio.** Si cambia un flujo, una tabla, un permiso o lo que
  viaja por la red, actualiza [la arquitectura](docs/arquitectura.md),
  [la privacidad](docs/privacidad.md) o el README del módulo en el mismo *pull request*. Los
  diagramas van en Mermaid. `./gradlew check` corre `verificarDocs`, que falla con enlaces
  rotos o números que ya no cuadran con el código ([docs/README.md](docs/README.md)).

## Estilo de código

- Kotlin oficial (`kotlin.code.style=official`), con nombres de dominio en español.
- Funciones y clases pequeñas, con KDoc donde la regla de negocio no es obvia.
- Una clase, una responsabilidad; sin duplicados ni código muerto. Las reglas completas, sus
  límites y la lista de revisión están en [docs/reglas-de-codigo.md](docs/reglas-de-codigo.md);
  `./gradlew check` hace cumplir la parte medible.
- Pruebas: `kotlin.test` y Kotest (propiedades) en el dominio (`commonTest`), y JUnit 4 en Android.

## Commits y ramas

- Una rama por cambio a partir de `main`: `feat/…`, `fix/…`, `docs/…`.
- Mensajes con [Conventional Commits](https://www.conventionalcommits.org/es/v1.0.0/),
  en español: `feat: compras a meses sin intereses`, `fix(tarjetas): …`.
- Si el cambio se nota para el usuario, agrégalo en `CHANGELOG.md` bajo
  `[Sin publicar]`.

## Publicar una versión (mantenedor)

1. Mueve `[Sin publicar]` a `[x.y.z] - AAAA-MM-DD` en `CHANGELOG.md`.
2. Sube `versionCode` y `versionName` en `app/build.gradle.kts`.
3. Instálala encima de la anterior en un teléfono real y anótalo en
   `docs/verificacion.md`.
4. Crea la etiqueta anotada `vX.Y.Z` y la GitHub Release con las notas del changelog.
