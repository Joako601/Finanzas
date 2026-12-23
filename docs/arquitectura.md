# Arquitectura

Este documento describe cómo está organizado Kren hoy: qué módulos tiene, qué puede depender
de qué, cómo viajan los datos y qué nunca sale del teléfono. El porqué de cada decisión está
en [decisiones.md](decisiones.md), citada aquí como D-xxx. Las palabras del dominio
(corte, MSI, disponible real…) se explican en el [glosario](glosario.md).

**Para quién es:** quien va a cambiar el código o quiere evaluar cómo está hecho. Lo que hace la app
para el usuario está en [funciones.md](funciones.md).

**Alcance:** la app Android de este repositorio. El
[backend](https://github.com/Joako601/Finanzas-backend) de Mercado y el asistente tiene el suyo; aquí
solo se describe qué le pide la app.

**Contenido**

1. [Contexto](#1-contexto)
2. [Módulos](#2-módulos)
3. [Capas dentro de cada módulo](#3-capas-dentro-de-cada-módulo)
4. [Flujos principales](#4-flujos-principales)
5. [Base de datos (esquema v9)](#5-base-de-datos-esquema-v9)
6. [Disponible real](#6-disponible-real)
7. [Recordatorios](#7-recordatorios)
8. [Estado, hilos y fallos](#8-estado-hilos-y-fallos)
9. [Pruebas](#9-pruebas)
10. [Seguridad en el build](#10-seguridad-en-el-build)
11. [Tecnologías](#11-tecnologías)

---

## 1. Contexto

Kren es una app Android sin servidor propio para el libro: los movimientos, saldos, tarjetas
y metas viven en una base SQLite del teléfono. La red solo sirve para la cuenta opcional,
Mercado y el asistente, y todo ese código está en un único módulo (D-026). La excepción es ML Kit: al
escanear un ticket, la librería envía a Google datos de uso, sin la foto ni el texto (D-029).

```mermaid
flowchart LR
    usuario(["Usuario"])
    subgraph tel ["Teléfono"]
        kren["Kren<br/>io.github.joako601.finanzas.nube"]
        banco["Apps del banco<br/>(sus notificaciones)"]
        sistema["Android<br/>AlarmManager · BiometricPrompt<br/>SpeechRecognizer · ML Kit"]
        db[("SQLite<br/>el libro")]
    end
    subgraph net ["Internet (opcional)"]
        fb["Firebase Auth<br/>correo y Google"]
        api["Backend Spring Boot<br/>repositorio aparte"]
        gem["Gemini<br/>(lo llama el backend)"]
    end

    usuario -->|"captura, consulta"| kren
    banco -->|"aviso de compra"| kren
    kren <--> sistema
    kren <--> db
    kren -->|"sesión"| fb
    kren -->|"divisas, indicadores,<br/>inhábiles, catálogo, preguntas"| api
    api --> gem
```

Qué cruza la frontera del teléfono y qué no está detallado en [privacidad.md](privacidad.md).

## 2. Módulos

```mermaid
flowchart TB
    app[":app<br/>Compose · ViewModels · Contenedor<br/>recordatorios · lectura de avisos · escaneo"]
    nube[":feature:nube<br/>sesión · Mercado · catálogo · asistente<br/><b>todo el código de red</b>"]
    ui[":core:ui<br/>botones · movimiento · página"]
    voz[":core:voz<br/>dictado en el teléfono"]
    data[":core:data<br/>Room v9 · respaldo cifrado"]
    domain[":core:domain<br/>Kotlin Multiplatform (JVM + JS)<br/>reglas puras y puertos"]

    app --> nube
    app --> ui
    app --> voz
    app --> data
    app --> domain
    nube --> ui
    nube --> voz
    nube --> domain
    data -->|api| domain
    nube -.-x|prohibido por la guardia| data

    classDef red stroke:#FF9F0A,stroke-width:2px
    class nube red
```

| Módulo | Depende de | Qué contiene | Regla que lo protege |
|---|---|---|---|
| [`:core:domain`](../core/domain/README.md) | kotlinx-datetime y coroutines | Tipos de valor, servicios con las reglas, puertos `Repositorio*`, lectores de avisos, tickets y dictado | Compila también para JS: no puede importar nada de Android ni de la JVM (D-004) |
| [`:core:data`](../core/data/README.md) | `:core:domain` (como `api`) | Room, DAOs, adaptadores que implementan los puertos, respaldo cifrado | `verificarDependencias` rechaza Firebase, Play Services y librerías HTTP |
| [`:core:ui`](../core/ui/README.md) | Compose y Lottie | Botones, animaciones, movimiento de Kren y `PaginaKren` | Sin red ni `:core:data`; no conoce el dominio |
| [`:core:voz`](../core/voz/README.md) | Compose y el `SpeechRecognizer` del sistema | Dictado en vivo y su aviso | Sin red ni `:core:data`; solo `createOnDeviceSpeechRecognizer`, nunca el de la nube |
| [`:feature:nube`](../feature/nube/README.md) | `:core:domain`, `:core:ui`, `:core:voz`, Firebase Auth, Credential Manager | Login, registro, Mercado, catálogo, asistente, cliente REST | No puede depender de `:core:data`: nunca lee la base (D-020, D-025) |
| [`:app`](../app/README.md) | Todos los anteriores, ML Kit, biometric, Lottie | Pantallas, ViewModels, `Contenedor`, recordatorios, `ServicioLecturaBancos`, escáner | `verificarPermisos*` falla si aparece un permiso fuera de la lista (D-026) |
| `:herramientas:registrador-notificaciones` | — | App aparte para juntar avisos reales de bancos (fase 0) | No entra al APK de Kren ([README](../herramientas/registrador-notificaciones/README.md)) |

Las guardias corren con `./gradlew check` y en el CI. Rompen el build si `:core:*` recibe una librería
de red o si `:feature:nube` alcanza `:core:data`. `:app` queda fuera: une los dos lados y puede usar
cualquier dependencia, así que ahí lo cuida la revisión (D-026).

Fuera de los módulos:

| Carpeta | Contenido |
|---|---|
| `gradle/` | Catálogo de versiones, hashes de dependencias y guardias |
| `herramientas/` | Registrador de notificaciones, scripts de medición y datos de ejemplo para las capturas |
| `scripts/` | Instalación en un teléfono con respaldo previo y comparación de la base |
| `docs/` | Esta documentación ([índice](README.md)) |

## 3. Capas dentro de cada módulo

Kren sigue puertos y adaptadores, sin framework:

```mermaid
flowchart LR
    subgraph pres ["Presentación · :app"]
        pantalla["Pantalla Compose"] -->|"evento"| vm["ViewModel"]
        vm -->|"StateFlow del estado"| pantalla
    end
    subgraph dom ["Dominio · :core:domain"]
        servicio["Servicios y reglas<br/>Registro · CalendarioTarjeta<br/>LineaDeTiempo · PlanRecordatorios"]
        puerto["Puertos<br/>RepositorioLibro · RepositorioTarjetas<br/>RepositorioRecurrentes · RepositorioMetas<br/>RepositorioRecordatorios · RepositorioAvisos"]
    end
    subgraph datos ["Datos · :core:data"]
        adaptador["Repositorio*Room"] --> dao["DAO"] --> sqlite[("SQLite")]
    end
    cont["Contenedor.kt<br/>composición, una sola vez"]

    vm --> servicio
    vm --> puerto
    adaptador -. implementa .-> puerto
    cont -. crea .-> vm
    cont -. crea .-> adaptador
```

1. **Dominio** (`:core:domain`): `Dinero` (`Long` de centavos en una `value class`, D-003),
   entidades y servicios con las reglas. Las interfaces `Repositorio*` son los puertos. Todo es
   código puro y se prueba en la JVM; el objetivo JS solo sirve para que el compilador lo exija (D-004).
2. **Datos** (`:core:data`): adaptadores de Room que implementan los puertos. Las entidades de
   Room son `internal` y nunca salen del módulo: los mapeos las convierten en tipos del dominio.
3. **Presentación** (`:app` y `:feature:nube`): un `ViewModel` por pantalla expone un
   `StateFlow` de estado inmutable que la pantalla dibuja. La navegación es estado propio, sin
   Navigation Compose (D-008, D-021).
4. **Composición** (`Contenedor.kt`): crea la base, los repositorios y los servicios una sola
   vez y los entrega a los ViewModels, sin Hilt ni Koin (D-007).

Cómo se aplica esto clase por clase (una responsabilidad, dónde va cada cálculo, qué no se
duplica) está en [reglas-de-codigo.md](reglas-de-codigo.md).

## 4. Flujos principales

### 4.1 Registrar un gasto con tarjeta

```mermaid
sequenceDiagram
    actor U as Usuario
    participant P as HojaCaptura
    participant VM as MovimientosViewModel
    participant S as ServicioLibro (dominio)
    participant D as Registro (dominio)
    participant R as RepositorioLibroRoom
    participant DB as Room (SQLite)

    U->>P: monto, categoría, tarjeta, meses
    P->>VM: guardarCaptura()
    VM->>S: guardarCaptura(...)
    Note over S,DB: una sola transacción
    S->>R: saldoDe(tarjeta)
    S->>D: desdeCaptura(..., disponible)
    D-->>S: ResultadoRegistro.Valido(movimiento)<br/>cargo a la categoría, abono a la tarjeta
    S->>R: registrar(movimiento)
    R->>DB: INSERT movimiento + asientos
    S-->>VM: Valido con su id, o Invalido (SIN_FONDOS)
    DB-->>R: Flow de saldos actualizado
    R-->>VM: Flow<List<Movimiento>>
    VM-->>P: nuevo estado (saldo y disponible real)
```

Cada pantalla observa un `Flow` de Room, así que guardar un gasto actualiza Inicio, Tarjetas,
Análisis y el disponible real sin recargar nada a mano. Si los asientos no suman cero,
`Registro` devuelve un resultado inválido y nada llega a la base (D-002).

### 4.2 Tres formas de llenar la misma hoja

El aviso del banco, el dictado y el escáner no guardan nada: solo llenan la hoja de captura,
y el usuario confirma. Así un error de lectura nunca ensucia el libro (D-027, D-029).

```mermaid
flowchart LR
    subgraph fuentes ["Fuente"]
        aviso["Aviso del banco<br/>ServicioLecturaBancos"]
        voz["Dictado<br/>DictadoLocal (:core:voz)"]
        foto["Foto del ticket<br/>Escaner · ML Kit"]
    end
    subgraph lectores ["Lector puro (:core:domain)"]
        la["LectorAvisos.leer"]
        im["interpretarMovimiento"]
        ld["leerComprobante"]
    end
    aviso --> la --> pend[("aviso_pendiente")] --> inicio["Inicio: pendientes"]
    voz --> im
    foto --> ld
    inicio -->|"tocar"| hoja
    im --> hoja
    ld --> hoja
    hoja["HojaCaptura llena<br/>(marca lo que falta)"] -->|"Guardar"| reg["Flujo 4.1"]
```

- **Aviso del banco:** del texto solo se guardan monto, comercio, fecha y si el formato está
  verificado; el texto completo se descarta. Si parece un pago o cobro fijo (`fijoDelAviso`), Inicio
  lo ofrece y al guardar avanza su fecha en la misma transacción (D-034). Nu se lee con formatos comprobados en avisos
  reales; otras apps, de forma genérica y marcadas como no verificadas.
- **Dictado:** `SpeechRecognizer` en el teléfono; el audio nunca sale (D-026).
- **Escaneo:** ML Kit descargado por Play Services. La imagen y el texto se procesan en el
  teléfono, `leerComprobante` saca monto, fecha y comercio, y Kren no guarda copia
  de la foto (D-029).

### 4.3 Mercado

```mermaid
sequenceDiagram
    participant P as PantallaMercado
    participant VM as MercadoViewModel
    participant R as RepositorioMercado
    participant C as CacheMercado (noBackupFilesDir)
    participant API as Backend

    P->>VM: abrir pestaña
    VM->>R: cargar()
    R->>C: leer último guardado (por uid)
    C-->>VM: datos con su antigüedad
    alt pasaron más de 15 min o el usuario jala para actualizar
        R->>API: /divisas · /indicadores · /calendario/inhabiles · /productos
        API-->>R: cada parte por separado
        R->>C: escritura atómica
        R-->>VM: datos nuevos (una parte que falla conserva la anterior)
    end
    VM->>VM: comparar con el uso propio<br/>(calculado en :app, nunca enviado)
```

Los cálculos contra CETES y el comparador de tarjetas viven en `:core:domain`. El uso propio
(gasto de 3 meses, deuda, tasa) lo calcula `:app` y se lo pasa a la pestaña; nada del libro
viaja al servidor (D-025).

### 4.4 Respaldo y restauración

```mermaid
sequenceDiagram
    actor U as Usuario
    participant VM as RespaldoViewModel
    participant K as Contenedor
    participant R as Respaldo (:core:data)
    participant C as CifradoRespaldo
    participant DB as Room

    U->>VM: restaurar(archivo, contraseña)
    VM->>K: restaurarRespaldo(sobre, contraseña)
    K->>R: restaurar(sobre, contraseña)
    R->>C: descifrar (PBKDF2-SHA256 600 000 vueltas + AES-GCM)
    C-->>R: copia de la base o error de contraseña
    R->>R: abrir la copia con Room (migra si es de una versión vieja)
    R->>R: validarConElDominio(copia)
    R->>DB: copiarTodo en una sola transacción
    K->>K: olvidar los ids de cuenta de las preferencias
    DB-->>VM: Flows emiten los datos restaurados
```

Si cualquier paso falla, la base original queda intacta: la copia vive en un archivo temporal
que se borra al terminar (D-018). El trabajo corre en el alcance de `Contenedor`, no en el de la
pantalla, así que girar el teléfono no lo corta. Al final se olvidan los ids de cuenta guardados en
preferencias (última cuenta, cuenta de cada banco, días inhábiles), porque eran de los datos
reemplazados.

### 4.5 Arranque y desbloqueo

```mermaid
stateDiagram-v2
    state "Pestañas" as Pestanas
    [*] --> Splash: MainActivity.onCreate
    Splash --> Bloqueada: bloqueo activado y el teléfono tiene PIN
    Splash --> Pestanas: sin bloqueo
    Bloqueada --> Pestanas: BiometricPrompt (huella o PIN)
    Bloqueada --> Bloqueada: cancelar, tocar el logo reintenta
    Pestanas --> Bloqueada: vuelve tras más de 30 s en segundo plano
```

Las pestañas son Inicio, Análisis, Metas, Mercado (solo con sesión) y Perfil. En el primer uso,
con el historial vacío, Inicio abre una sola vez el tutorial a pantalla completa (D-033). Si el
teléfono ya no tiene PIN, la app no bloquea para no dejar al usuario fuera. Con la opción de pantallas protegidas,
la ventana usa `FLAG_SECURE`: el sistema no permite capturas y la miniatura de recientes sale
en blanco (D-028).

El widget y los atajos del ícono abren `MainActivity` con una acción propia, sin datos. `Accesos`
guarda el pedido hasta que la app se desbloquea y `ContenedorPrincipal` abre la hoja de captura (D-034).

## 5. Base de datos (esquema v9)

```mermaid
erDiagram
    cuenta ||--o{ asiento : "recibe"
    movimiento ||--|{ asiento : "se compone de"
    cuenta ||--o| tarjeta : "si es de crédito"
    tarjeta ||--o{ estado_de_cuenta : "captura cada ciclo"
    cuenta ||--o{ recurrente : "categoría y cuenta preferida"
    cuenta ||--o| tope_categoria : "límite mensual"
    meta_ahorro ||--o{ aporte_meta : "historial"

    cuenta {
        long id PK
        string nombre
        string tipo "ACTIVO, PASIVO, GASTO, INGRESO, CAPITAL, PERSONA"
        bool archivada
        int orden
        string icono
        string clabe "v9"
        string terminacion "v9"
    }
    movimiento {
        long id PK
        date fecha
        string descripcion
        instant creado_en
        int meses "null o 3 a 24 (MSI)"
    }
    asiento {
        long id PK
        long movimiento_id FK
        long cuenta_id FK
        long centavos "los asientos suman 0"
    }
    tarjeta {
        long cuenta_id PK
        long linea_centavos
        int dia_corte
        int dia_limite
        double tasa_anual
    }
    estado_de_cuenta {
        long id PK
        long tarjeta_id FK
        date fecha_corte
        date fecha_limite
        long pago_sin_intereses
        long pago_minimo
    }
    recurrente {
        long id PK
        string nombre
        string clase
        long monto_centavos
        long categoria_id FK
        long cuenta_id FK
        date proxima
    }
    tope_categoria {
        long categoria_id PK
        long limite_centavos
    }
    meta_ahorro {
        long id PK
        string nombre
        long objetivo_centavos
        long apartado_centavos
        date fecha_limite
    }
    aporte_meta {
        long id PK
        long meta_id FK
        date fecha
        long centavos
    }
    recordatorio_entregado {
        string clave PK
        string tipo
        instant entregado_en
    }
    aviso_pendiente {
        long id PK
        string clave UK "evita duplicados"
        string paquete
        string clase
        long centavos
        string detalle
        string fecha
        bool verificado
        long recibido_en
    }
```

| Versión | Cambio | Decisión |
|---|---|---|
| 1 | Libro en partida doble: `cuenta`, `movimiento`, `asiento` | D-002 |
| 2 | Tarjetas y estados de cuenta | D-013 |
| 3 | `recordatorio_entregado` | D-015 |
| 4 | Pagos y cobros fijos (`recurrente`, con la especificación `De3a4`) | D-016 |
| 5 | Topes por categoría y metas de ahorro | — |
| 6 | Meses sin intereses (`movimiento.meses`) | D-022 |
| 7 | Aportes a metas, ícono de cuenta, tasa de la tarjeta, cuenta preferida del pago fijo | D-023 |
| 8 | `aviso_pendiente` | D-027 |
| 9 | CLABE y terminación de la cuenta | — |

Los esquemas exportados de cada versión están en `core/data/schemas/` y cada salto es una
`AutoMigration` con su prueba en un dispositivo real (D-012). La guardia de documentación
comprueba que el número de este título sea el de `KrenDatabase`.

## 6. Disponible real

```mermaid
flowchart LR
    saldo["Efectivo y débito hoy"] --> lt
    fijos["Pagos y cobros fijos<br/>próximos 30 días"] --> lt
    tarj["Pagos de tarjeta<br/>estado capturado o estimado<br/>(incluye MSI)"] --> lt
    metas["Metas con<br/>reservar del disponible"] --> lt
    lt["LineaDeTiempo<br/>saldo proyectado día por día"] --> min["Disponible real =<br/>mínimo de los 30 días"]
```

El número que ve el usuario no es el saldo de hoy, sino el punto más bajo al que llegará el
saldo antes de que entre el siguiente ingreso. Así se evita gastar hoy un dinero que ya está
comprometido para la tarjeta (D-017).

Se calcula una sola vez para toda la app: `Contenedor.calculoLinea` es un `Flow` compartido que leen
Inicio, Análisis y Metas (ahorro), así que las tres muestran siempre el mismo número. Si una lectura
falla, se reintenta en lugar de dejar a las pantallas con el último valor. El widget hace la misma
cuenta con `Contenedor.disponibleAlDia`, una lectura nueva cada vez, para no repetir la de ayer.

## 7. Recordatorios

```mermaid
flowchart LR
    evento["Cambio de datos<br/>o reinicio del teléfono"] --> plan["PlanRecordatorios.calcular<br/>(dominio, puro)"]
    plan --> alarma["AlarmManager inexacto<br/>una sola alarma: la próxima"]
    alarma --> recv["ReceptorAlarma"]
    recv --> aviso["Notificación"]
    recv --> anota["recordatorio_entregado"]
    recv --> plan
```

El plan se recalcula cada vez en lugar de guardar una lista de alarmas. Por eso un reinicio o
un cambio de hora no deja avisos huérfanos, y `recordatorio_entregado` impide que uno se
repita (D-015).

## 8. Estado, hilos y fallos

- **Estado:** cada ViewModel combina `Flow`s de los repositorios con `combine` y publica un
  solo `StateFlow` inmutable. La UI no guarda estado de negocio; solo el de la interacción
  (texto a medio escribir, hoja abierta) con `rememberSaveable`.
- **Formularios:** las hojas y diálogos que guardan usan `Formulario` (`ui/Formulario.kt`): mientras
  la base trabaja no se cierran, no se editan ni se guardan dos veces, y si falla siguen abiertos con
  el aviso.
- **Hilos:** Room ejecuta sus consultas fuera del hilo principal; el respaldo y la red usan
  `withContext(Dispatchers.IO)`. Las corrutinas viven en `viewModelScope`, así que se cancelan
  al cerrar la pantalla; borrar y restaurar datos corren en el alcance de `Contenedor` para terminar
  siempre.
- **Errores esperados** (dato inválido, contraseña incorrecta, red caída) se devuelven como
  tipos sellados (`ResultadoRegistro`, `ResultadoAsistente`…) y se muestran en la pantalla.
  Las excepciones quedan para lo inesperado.

Qué pasa cuando algo falla:

| Falla | Qué hace Kren |
|---|---|
| No hay red o el backend no responde | Mercado muestra lo último guardado con su antigüedad; la parte que falla conserva su dato anterior. El libro no depende de la red |
| El backend responde `401` | Renueva el token de Firebase una sola vez, coordinado entre peticiones |
| No se puede guardar un formulario | Sigue abierto, con lo escrito y un aviso |
| Un movimiento no cuadra o no hay fondos | `Registro` devuelve un resultado inválido y nada llega a la base |
| La contraseña del respaldo no es correcta o el archivo está dañado | No cambia nada: la restauración reemplaza todo en una transacción o no reemplaza nada (D-018) |
| Un aviso del banco no cuadra con el formato verificado | No se sugiere ningún movimiento; no se adivina (D-027) |
| Falla guardar que un recordatorio se entregó | La siguiente alarma ya quedó programada |
| El teléfono no puede dictar sin red | El micrófono no se ofrece; nunca se usa el reconocimiento en la nube |
| El teléfono ya no tiene PIN | La app no bloquea, para no dejar al usuario fuera (D-028) |

## 9. Pruebas

```mermaid
flowchart BT
    dom["Dominio · kotlin.test y Kotest en la JVM<br/>la mayoría de las pruebas"]
    jvm["ViewModels y lógica de :app y :feature:nube<br/>JUnit en la JVM"]
    room["Room, migraciones y respaldo<br/>en el teléfono"]
    ui["UI y accesibilidad<br/>Compose en el teléfono"]
    manual["Instalar encima en el S24 FE<br/>y comparar la huella de la base"]
    dom --> jvm --> room --> ui --> manual
```

| Nivel | Comando | Dónde corre |
|---|---|---|
| Dominio, ViewModels, guardias, lint | `./gradlew check` | Local y CI |
| Room, migraciones, respaldo | `./gradlew :core:data:connectedDebugAndroidTest` | Teléfono |
| UI y accesibilidad | `./gradlew :app:connectedPruebasAndroidTest` | Teléfono (tipo de build `pruebas`) |

El registro de cada versión probada está en [verificacion.md](verificacion.md).

## 10. Seguridad en el build

- `gradle/verification-metadata.xml`: SHA-256 de cada artefacto descargado (D-010).
- `gradle/guardia-dependencias.gradle.kts`: grupos permitidos por módulo, para que una
  dependencia de red no se cuele en `:core:*`.
- `gradle/guardia-codigo.gradle.kts`: tamaño de clases y funciones, imports sin uso
  ([reglas-de-codigo.md](reglas-de-codigo.md)).
- `gradle/guardia-docs.gradle.kts`: enlaces rotos en la documentación y números que deben
  coincidir con el código ([README de docs](README.md#cómo-se-mantiene-al-día)).
- `settings.gradle.kts`: el repositorio de Google solo sirve grupos de Google y AndroidX, para
  evitar la confusión de dependencias.
- Respaldo de Android desactivado para la base (`backup_rules.xml`,
  `data_extraction_rules.xml`, D-006): el único respaldo es el cifrado con tu contraseña.

Qué se protege y contra qué está en el [modelo de amenazas](privacidad.md#modelo-de-amenazas).

## 11. Tecnologías

| Capa | Herramientas |
|---|---|
| Lenguaje | Kotlin 2.4 (JVM 17), Kotlin Multiplatform en el dominio |
| UI | Jetpack Compose (BoM 2026.09), Material 3, Lottie, BiometricPrompt |
| Datos | Room 2.8 con migraciones automáticas y esquemas exportados, kotlinx-datetime |
| Concurrencia | Coroutines y Flow |
| Pruebas | kotlin.test y Kotest en el dominio, JUnit 4, AndroidX Test, pruebas de Compose |
| Build | Gradle 9.9 con catálogo de versiones, AGP 9.5, KSP, verificación SHA-256 |
| En el teléfono | `SpeechRecognizer` local, ML Kit (documentos, texto y QR) vía Play Services |
| Nube (opcional) | Firebase Auth, Credential Manager, kotlinx-serialization y Coil, solo en `:feature:nube` |

Las versiones exactas están en `gradle/libs.versions.toml`. Cada dependencia está justificada, con la
alternativa que se descartó, en [decisiones.md](decisiones.md#dependencias-y-su-razón).
