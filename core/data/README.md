# `:core:data`

Adaptadores de persistencia: implementa con Room los puertos `Repositorio*` de
[`:core:domain`](../domain/README.md) y hace el respaldo cifrado. No tiene red: la guardia
de dependencias rechaza Firebase, Play Services y librerías HTTP.

## Qué hay

| Paquete | Contenido |
|---|---|
| raíz | `FinanzasDatabase` (esquema v9, migraciones automáticas) y la fábrica `Datos` |
| `libro` | Entidades, `LibroDao`, mapeos y `RepositorioLibroRoom` |
| `tarjetas` | Tarjetas, estados de cuenta y `RepositorioTarjetasRoom` |
| `recurrentes`, `metas`, `recordatorios`, `avisos` | Un archivo por tema con entidad, DAO y repositorio |
| `respaldo` | `Respaldo` (crear, restaurar con simulacro, borrar todo) y `CifradoRespaldo` (PBKDF2-SHA256 + AES-GCM) |

Las entidades de Room son `internal`: fuera del módulo solo se ven tipos del dominio.
El diagrama entidad-relación está en [arquitectura.md](../../docs/arquitectura.md#5-base-de-datos-esquema-v9).

## Cambiar el esquema

1. Cambia la entidad y sube `version` en `FinanzasDatabase`.
2. Agrega la `AutoMigration` (o una especificación si renombra o borra).
3. Compila: Room exporta el JSON nuevo en `schemas/`; súbelo con el cambio.
4. Agrega el caso a `MigracionTest` y córrelo en un teléfono.
5. Actualiza el título "esquema vN" de la arquitectura; `verificarDocs` falla si no.

Actualizar la app nunca puede borrar datos (D-012).

## Pruebas

```bash
./gradlew :core:data:testDebugUnitTest              # en la JVM
./gradlew :core:data:connectedDebugAndroidTest      # Room, migraciones y respaldo en un teléfono
```
