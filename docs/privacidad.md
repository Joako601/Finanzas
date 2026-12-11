# Privacidad y modelo de amenazas

Kren maneja dinero, así que este documento responde tres preguntas con el código como fuente:
qué datos guarda, cuáles salen del teléfono y contra qué se protege. Para reportar una
vulnerabilidad, sigue [SECURITY.md](../SECURITY.md).

## Qué se guarda y dónde

| Dato | Dónde | ¿Entra al respaldo de Android? | ¿Se borra con "Borrar datos"? |
|---|---|---|---|
| Libro: cuentas, movimientos, tarjetas, estados de cuenta, pagos fijos, metas, topes | Room (`FinanzasDatabase`, esquema v9) | No (D-006) | Sí |
| Sugerencias de los avisos del banco: monto, comercio, fecha, si está verificado | Tabla `aviso_pendiente` | No | Sí |
| Preferencias: privacidad, lectura de bancos, palabras del dictado | `SharedPreferences` (`ArchivosPreferencias`) | No | Sí, salvo el tema y la fecha del último respaldo |
| Caché y alertas de Mercado | `noBackupFilesDir/mercado`, con el `uid` dentro | No | Sí (y también al cerrar sesión) |
| Fotos de tickets, reducidas | `filesDir/tickets/{id}.jpg` | No | Fuera del respaldo cifrado y se borran al restaurar uno (D-029) |
| Sesión | Firebase Auth (su propio almacenamiento) | — | Al cerrar sesión |

El único respaldo posible es el archivo cifrado con la contraseña del usuario (D-018): llave
PBKDF2-HMAC-SHA256 con 600 000 vueltas y sal aleatoria, cifrado AES-GCM. La exportación a CSV
es en claro y la elige el usuario a sabiendas.

## Qué sale del teléfono

```mermaid
flowchart LR
    subgraph tel ["Teléfono"]
        libro[("Libro")]
        nube[":feature:nube"]
        mlkit["ML Kit"]
    end
    fb["Firebase Auth"]
    api["Backend"]
    google["Google<br/>(métricas de ML Kit)"]

    nube -->|"correo, contraseña o token de Google"| fb
    nube -->|"token de Firebase<br/>+ pregunta del asistente"| api
    mlkit -->|"modelo, versión, tiempos<br/>sin imágenes ni texto"| google
    libro -.-x|"nunca: :feature:nube no puede ver :core:data"| nube
```

| Envío | Qué lleva | Cuándo | Decisión |
|---|---|---|---|
| Firebase Auth | Correo y contraseña, o el token de la cuenta de Google | Al entrar, registrarse o recuperar la contraseña | D-020 |
| Backend, lectura | Token de Firebase en `Authorization: Bearer` | Al abrir Mercado, como mucho cada 15 min | D-025 |
| Backend, asistente | El texto de la pregunta (hasta un largo máximo) y el token | Al preguntar | — |
| Google (ML Kit) | Datos de uso del modelo, sin imágenes ni texto | Al escanear | D-029 |

Nunca salen: movimientos, saldos, tarjetas, metas, el texto de los avisos del banco, el audio
del dictado ni las fotos. El uso propio que Mercado compara contra el catálogo (gasto de tres
meses, deuda, tasa) se calcula en el teléfono y no se envía (D-025).

Sin cuenta, Kren no hace ninguna llamada de red propia.

## Permisos

La lista es cerrada: `verificarPermisos*` falla el build si el manifiesto fusionado pide uno
más (D-026).

| Permiso | Para qué | Cuándo se pide |
|---|---|---|
| `POST_NOTIFICATIONS` | Recordatorios de corte, pago y pagos fijos | Al activar los avisos |
| `RECEIVE_BOOT_COMPLETED` | Volver a programar la próxima alarma tras reiniciar | Se concede al instalar |
| `RECORD_AUDIO` | Dictado procesado en el teléfono | Al tocar el micrófono |
| `INTERNET`, `ACCESS_NETWORK_STATE` | Sesión, Mercado y asistente | Se conceden al instalar |
| `USE_BIOMETRIC`, `USE_FINGERPRINT` | Pedir la hoja de desbloqueo del sistema; no dan acceso a la huella | Se conceden al instalar |
| Acceso a notificaciones (`BIND_NOTIFICATION_LISTENER_SERVICE`) | Leer avisos de las apps de banco elegidas | El usuario lo activa en Ajustes del sistema |
| `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` | Permiso propio de firma que agrega `androidx.core` | Interno |

## Modelo de amenazas

| Amenaza | Mitigación | Dónde |
|---|---|---|
| Una librería nueva manda datos por la red | La red solo existe en `:feature:nube`, que no puede depender de `:core:data`; la guardia de dependencias rechaza librerías HTTP en `:core:*` | D-020, D-026 |
| Dependencia alterada en el repositorio de Maven | SHA-256 de cada artefacto y repositorio de Google limitado a sus grupos | D-010 |
| Alguien toma el teléfono desbloqueado | Bloqueo con huella o PIN al volver tras 30 s, modo discreto, `FLAG_SECURE` opcional | D-028 |
| El respaldo cae en otras manos | Cifrado con contraseña propia; sin la contraseña no se abre | D-018 |
| Copia por el respaldo de Google o la transferencia entre teléfonos | La base y las preferencias están excluidas | D-006 |
| Un aviso falso o mal leído ensucia el libro | Nada se guarda sin confirmar; solo los formatos verificados se marcan como tales | D-027 |
| Fuga del token en redirecciones | El cliente HTTP no sigue redirecciones automáticas | `ClienteHttpBackend` |
| Llave de Gemini expuesta | La llave vive en el backend; la app solo llama al backend | `RepositorioAsistente` |

Fuera de alcance: un teléfono con root o ya comprometido, y el backend, que tiene su propio
repositorio.

## Pendiente antes de Google Play

- Llenar la sección "Seguridad de los datos" con las tablas de arriba, incluido el envío de
  métricas de ML Kit (D-029).
- Publicar una política de privacidad con este mismo contenido en lenguaje para usuarios.
