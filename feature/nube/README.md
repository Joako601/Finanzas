# `:feature:nube`

Todo lo que usa red, y solo eso: sesión, Mercado, catálogo de productos y asistente. Es el
único módulo con `INTERNET` y **no puede depender de `:core:data`**, así que no tiene forma de
leer el libro (D-020, D-026). La guardia de dependencias lo comprueba en cada `check`.

## Qué hay

| Paquete | Contenido |
|---|---|
| `sesion` | `RepositorioSesion` con Firebase Auth (y su versión falsa para pruebas) |
| `login`, `registro`, `recuperar` | Pantallas de acceso en dos pasos: correo, Google con Credential Manager y GitHub en la página que abre Firebase |
| `red` | `ClienteHttpBackend` con `HttpURLConnection`: token de Firebase, tiempos límite, sin redirecciones. `ImagenRemota` y `descargarImagen`: imágenes por `https` con Coil, sin token |
| `mercado` | Pestaña Mercado: caché en `noBackupFilesDir`, alertas locales, comparador (D-025) |
| `divisas`, `catalogo` | Tipos de cambio y productos financieros; administración del catálogo para cuentas admin |
| `asistente` | Preguntas al backend, que responde con Gemini; la llave no está en la app |
| `navegacion` | Rutas propias, sin Navigation Compose (D-021) |

## Configuración

Sin `firebase.properties` el módulo compila y la app funciona sin cuenta. Para el inicio de
sesión, copia `firebase.properties.ejemplo` y llena los valores. El backend vive en otro
repositorio.

## Contrato con el backend

| Método y ruta | Uso |
|---|---|
| `GET /api/v1/divisas/actual?base=…` | Tipos de cambio |
| `GET /api/v1/indicadores/actual` | CETES y otros indicadores |
| `GET /api/v1/calendario/inhabiles?anio=…` | Días inhábiles bancarios |
| `GET /api/v1/productos` | Catálogo (solo se comparan los `verificado`) |
| `POST /api/v1/asistente` | Pregunta en texto; responde texto |
| `GET /api/v1/usuarios/me` | Rol de la cuenta (para mostrar la administración del catálogo) |
| `POST`, `PUT`, `DELETE /api/v1/admin/productos` | Altas y cambios del catálogo, solo cuentas admin |

Todas llevan el token de Firebase en `Authorization: Bearer`. Qué viaja en cada llamada está en [privacidad.md](../../docs/privacidad.md).
