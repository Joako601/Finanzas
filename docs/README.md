# Documentación de Kren

Por dónde empezar según lo que buscas:

| Si quieres… | Lee |
|---|---|
| Saber qué es Kren y compilarlo | [README del proyecto](../README.md) |
| Ver todo lo que hace, con capturas | [Funciones](funciones.md) |
| Entender cómo está armado | [Arquitectura](arquitectura.md): contexto, módulos, flujos, base de datos |
| Saber por qué algo es como es | [Decisiones](decisiones.md): registro tipo ADR, de D-001 a D-036 |
| Saber qué datos salen del teléfono | [Privacidad y modelo de amenazas](privacidad.md) |
| Entender una palabra (corte, MSI, disponible real) | [Glosario](glosario.md) |
| Escribir código que pase la revisión | [Reglas de código](reglas-de-codigo.md) y [CONTRIBUTING](../CONTRIBUTING.md) |
| Ver qué está hecho y qué sigue | [Hoja de ruta](hoja-de-ruta.md) y [CHANGELOG](../CHANGELOG.md) |
| Ver cómo se probó cada versión | [Verificación](verificacion.md) |
| Reportar una vulnerabilidad | [SECURITY](../SECURITY.md) |

Cada módulo tiene además su propio README con su mapa de paquetes y sus pruebas:
[`:app`](../app/README.md), [`:core:domain`](../core/domain/README.md),
[`:core:data`](../core/data/README.md), [`:core:ui`](../core/ui/README.md), [`:core:voz`](../core/voz/README.md),
[`:feature:nube`](../feature/nube/README.md) y el
[registrador de notificaciones](../herramientas/registrador-notificaciones/README.md).

## Convenciones

- **Todo en español**, igual que el código: las clases se llaman como las cosas del dominio
  (`EstadoDeCuenta`, `LineaDeTiempo`), así que los documentos y el código usan las mismas
  palabras.
- **Diagramas en Mermaid**, dentro del Markdown. GitHub los dibuja y se revisan en el mismo
  diff que el código. Las imágenes en `imagenes/` son solo de identidad (logo y banner).
- **Capturas sin datos reales.** Las de `capturas/` salen del tipo de build `pruebas` (otro
  paquete, con su propia base) llenado con `herramientas/datos-de-ejemplo.py`, en claro y
  oscuro, con la barra de estado tapada y reducidas a 540 px de ancho.
- **Decisiones que no se borran.** Una decisión nueva que cambia otra la cita con
  "Reemplaza: D-xxx"; la anterior se queda como historia. Cada una dice contexto, decisión,
  qué se descartó y consecuencias.
- **Evidencia, no promesas.** Lo que se afirma de una versión (pruebas, instalación encima,
  huella de la base) se registra en [verificacion.md](verificacion.md) con fecha y commit.

## Cómo se mantiene al día

`./gradlew check` corre la tarea `verificarDocs` (`gradle/guardia-docs.gradle.kts`), también
en el CI. Falla si:

- un enlace relativo apunta a un archivo o a un encabezado que no existe;
- se cita una decisión D-xxx que no está en `decisiones.md`, o "D-001 a D-0NN" no nombra la
  última;
- "esquema vN" no coincide con la versión de `KrenDatabase`;
- un módulo de `settings.gradle.kts` no tiene README.

Lo que la guardia no puede ver se revisa a mano en cada *pull request* (la plantilla lo
pregunta): si cambia un flujo, un permiso, una tabla o un envío de red, se actualizan la
arquitectura, la privacidad o el módulo que corresponda en el mismo cambio.
