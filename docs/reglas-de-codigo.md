# Reglas de código

Este documento dice cómo se escribe código en Kren para que no vuelvan a aparecer
*god classes*, código duplicado, código muerto ni reglas de negocio en la capa equivocada.
Cada regla trae el caso real que la motivó. Lo que se puede medir lo revisa `./gradlew check`
(ver [Guardias automáticas](#guardias-automáticas)); lo demás es la lista de revisión del final.

La arquitectura general está en [arquitectura.md](arquitectura.md) y el porqué de cada
decisión en [decisiones.md](decisiones.md).

## 1. Una clase, una responsabilidad

Cada clase responde a **una sola razón para cambiar**. En Kren eso significa:

| Tipo de clase | Su única responsabilidad | Ejemplo correcto |
|---|---|---|
| `ViewModel` | El estado y las acciones de **una pantalla o un flujo** (una hoja, un diálogo con pasos) | `TopesViewModel`, `CuentasViewModel` |
| Servicio del dominio | Las reglas de **un agregado** (libro, tarjetas, metas, pagos fijos) | `ServicioMetas` |
| Repositorio / DAO | Leer y escribir **sus propias tablas** | `RepositorioRecurrentesRoom` |
| Preferencias | Guardar y leer **sus** claves | `PreferenciasPrivacidad` |
| `Contenedor` | Crear las piezas y las operaciones que cruzan toda la app | `Contenedor.borrarDatosLocales()`, `restaurarRespaldo()` |
| Composable de pantalla | Acomodar secciones y conectar el `ViewModel`; los diálogos y hojas van en su propio composable | `DialogosDeInicio` |

**Señales de que una clase ya hace demasiado** (cualquiera basta para partirla):

- Tiene secciones `// ---- … ----` de temas distintos. `MovimientosViewModel` tenía lista,
  captura, transferencia, borrado, avisos **y** gestión de cuentas.
- Otra pantalla la crea para usar solo una parte. Perfil creaba un `MovimientosViewModel`
  completo solo para archivar cuentas.
- Recibe más de 6 dependencias en el constructor o expone más de 8 `StateFlow`.
- Su nombre ya no describe lo que hace. `PreferenciasPrivacidad` además **borraba toda la
  app** (base, preferencias ajenas, archivos, notificaciones y alarmas).
- Un repositorio escribe en tablas de otro. `RepositorioTarjetasRoom` cambiaba el nombre
  en la tabla `cuenta` con una consulta propia y sin la validación del libro.
- Un nombre genérico: `Manager`, `Helper`, `Utils`, `Comun`.

**Cómo partir sin duplicar:**

1. Separar por flujo de usuario, no por capa técnica: `CuentasViewModel` se lleva todo lo de
   crear, editar y archivar cuentas.
2. Lo que dos `ViewModel` necesitan leer sale del repositorio (un `Flow`), nunca de una
   referencia de un `ViewModel` a otro.
3. Lo que uno avisa al otro pasa por la pantalla con un callback (`onCuentaCreada`).
4. Las pruebas se mueven con el código; ningún caso se borra.

Los límites numéricos (líneas y funciones públicas) están en la
[guardia de código](#guardias-automáticas) y fallan el build.

## 2. Cada cosa en su capa

- **Cálculos de dinero, porcentajes y fechas van en `:core:domain`**, con su prueba en
  `commonTest`. Un composable o un `ViewModel` no calcula, solo muestra. Casos:
  - `CalculadorAnalisis` (460 líneas de cálculo puro) vivía en `ui/analisis`; se movió al dominio.
  - La barra global de topes calculaba su porcentaje en el composable y decía "100 %" con
    dinero restante; el dominio ya tenía la regla del 99 % para cada tope.
- **Una regla, un solo lugar.** Si la pantalla filtra y la validación vuelve a filtrar, deben
  llamar a la misma función (`cuentasPara`, `categoriasPara`). Antes eran dos filtros distintos.
- **Escrituras de varios pasos, en una transacción** (`libro.enTransaccion { }`). Guardar un
  movimiento desde un aviso y quitar el aviso eran dos escrituras sueltas: si la app moría en
  medio, el aviso se podía registrar dos veces.
- **Los acumulados se suman en SQL**, no se escribe un total calculado con datos de la pantalla
  (`apartado_centavos = apartado_centavos + :monto`). Editar una entidad no reescribe sus
  acumulados.
- **Trabajo que no debe quedar a medias** (borrar, restaurar, guardar en el servidor) corre en
  `viewModelScope` o en `contenedor.alcance`, **nunca** en `rememberCoroutineScope`, que se
  cancela al girar o salir de la pantalla. E/S siempre fuera del hilo principal.
- **La fecha se inyecta** (`fechaDeHoy`, `diasDesde(fechaDeHoy)`); no se llama `hoy()` dentro de
  un `combine`, porque no se recalcula al cambiar el día ni se puede probar.
- **Sin `Context` ni `Activity` en un `ViewModel`.** La pantalla obtiene lo que la plataforma
  necesita y le pasa al `ViewModel` solo el resultado.
- **Entidades de Room solo en `:core:data`.** Los repositorios devuelven tipos del dominio.

## 3. No duplicar

Antes de escribir un componente, una función o una constante, **búscalo**:

```
grep -rn "fun NombreParecido\|val NOMBRE" app/src feature/nube/src core
```

Piezas compartidas que ya existen (úsalas en vez de copiarlas):

| Necesitas | Usa | Dónde |
|---|---|---|
| Botón principal o secundario | `BotonPrincipal`, `BotonSecundario` | `core/ui/Componentes.kt` |
| Cuerpo de una pestaña o subpantalla: márgenes, desplazamiento y ancho máximo | `PaginaKren` | `core/ui/PaginaKren.kt` |
| Barra superior de una pantalla: título y regreso | `BarraKren` | `core/ui/BarraKren.kt` |
| Encender o apagar algo, con o sin ayuda | `FilaInterruptor` | `core/ui/FilaInterruptor.kt` |
| Título de una sección; acción de texto alineada con su tarjeta | `TituloSeccion`, `AccionTexto` | `ui/componentes/Textos.kt` |
| Lo que llevas y de cuánto, en un tope o una meta | `FilaAvance` | `ui/metas/FilaAvance.kt` |
| Elegir banco, terminación, confirmar archivar | `SelectorBanco`, `CampoTerminacion`, `ConfirmarArchivar` | `ui/cuentas/DialogoNuevaCuenta.kt` |
| Animación Lottie, "sin animaciones" | `AnimacionLottie`, `rememberAnimacionesDesactivadas` | `core/ui/Componentes.kt` |
| Toque con resorte, selección que se estira, paso o subpantalla, entrada de un diálogo, vibrar según el monto | `toqueTactil`, `rememberTinta`, `cambioVertical`, `llegaDelDedo`, `segunPeso` | `core/ui/Movimiento.kt` |
| Un monto solo (rueda al cambiar) o dentro de un texto; los dos se tapan en modo discreto | `TextoMontoAnimado`, `TextoDiscreto` | `ui/componentes/Cifras.kt` |
| Filas que entran y salen empujando a las demás | `FilasVivas` | `ui/componentes/FilasVivas.kt` |
| Tarjeta o cifra que viaja al cambiar de pestaña | `tarjetaCompartida`, `disponibleCompartido` | `ui/componentes/CambioDePestana.kt` |
| Monto oculto donde no cabe la tinta (botones) | `MONTO_OCULTO` | `core/ui/Componentes.kt` |
| "¿Eliminar…?" | `DialogoConfirmarEliminar` | `ui/componentes` |
| Insignia de estado | `Insignia` | `ui/componentes` |
| "No se pudo guardar" | `ErrorAlGuardar` | `ui/componentes/Campos.kt` |
| Monto escrito o resultado de una cuenta | `montoDeCaptura` | `ui/movimientos` |
| Errores que van bajo el campo de monto | `ERRORES_MONTO`, `textoError`, `textoEditable` | `ui/componentes/TextosDeFormulario.kt` |
| Línea de tiempo y disponible (se calcula una vez para toda la app) | `Contenedor.calculoLinea` | raíz de `:app` |
| Hoja o diálogo que guarda: "guardando", "no se pudo guardar", no cerrarse a la mitad | `Formulario` con `guardar`, `editar` y `cerrar` | `ui/Formulario.kt` |
| Intentar algo en la base y saber si falló, sin tragarse una cancelación | `intentar` | `ui/Formulario.kt` |
| Hoja inferior que no se baja mientras guarda | `HojaFormulario`, `rememberEstadoHoja` | `ui/componentes/HojaFormulario.kt` |
| Línea de tiempo, pagos fijos y pago de tarjeta sobre una pantalla; diálogo de cuenta | `DialogosDePagos`, `DialogoDeCuenta` | `ui/movimientos/DialogosDePagos.kt` |
| Guardar algo que saca dinero de una cuenta (revisa fondos en la misma transacción) | `ServicioLibro.guardarCaptura`, `guardarTransferencia`, `guardarPagoDeTarjeta` | `core/domain/libro` |
| Partida doble de dos asientos | `Registro.partida` (privada) | `core/domain/libro` |
| Nombre de un archivo de preferencias | `ArchivosPreferencias` | raíz de `:app` |
| Escribir un archivo sin dejarlo a medias | `escribirAtomico`, `borrarConTemporal` | `nube/mercado` |

Reglas:

- **La segunda copia ya se extrae.** No se espera a la tercera.
- **Lo visual que usan `:app` y `:feature:nube` vive en `:core:ui`**, porque `:feature:nube` no
  puede depender de `:app` y un botón no debe arrastrar Firebase. Así nacieron tres ayudantes copiados letra por letra en los dos módulos.
- **Nada de cadenas mágicas repetidas.** `"finanzas_avisos"` estaba escrito a mano en tres
  clases y en la lista de "Borrar datos".
- **Los dobles de prueba también se comparten** dentro de su módulo de pruebas, en vez de
  copiar el mismo `RepositorioLibro` falso en cada archivo.

## 4. Sin código muerto

- **Al reemplazar algo, se borra lo viejo en el mismo cambio.** La pantalla vieja de Divisas
  (unas 830 líneas, 20 strings y la conversión remota) siguió compilando meses después de que
  Mercado la sustituyera. Git guarda la historia; el código no.
- Un campo de estado que nadie lee se borra, aunque "pueda servir": `proporcionEntradas`,
  `totalGastosCategorias`, `gastadoMesAnterior` (era `historial.first().gastado`).
- Un parámetro que siempre recibe el mismo valor se vuelve constante.
- Los strings, íconos y colores sin uso los detecta lint y **fallan el build**.

## Guardias automáticas

Todas corren con `./gradlew check`:

| Guardia | Qué detecta | Dónde se configura |
|---|---|---|
| `verificarCodigo` | Imports sin uso, paquetes de `ui/` que se importan en círculo, clases de más de **373 líneas** o más de **20 funciones públicas**, funciones de más de **273 líneas**, archivos de más de **1,019 líneas** | `gradle/guardia-codigo.gradle.kts` |
| Advertencias como errores | Variables o expresiones sin uso, `!!` innecesario, conversiones redundantes, API obsoleta (solo código de producción) | `build.gradle.kts` (raíz) |
| `UnusedResources` como error | Strings, íconos y colores sin uso en `:app`, `:feature:nube`, `:core:ui` y `:core:voz` | `lint { }` en `app/build.gradle.kts` |
| `verificarDependencias` | Red o Firebase fuera de `:feature:nube`; `:feature:nube` leyendo la base (D-020) | `gradle/guardia-dependencias.gradle.kts` |
| `verificarPermisos*` | Permisos fuera de la lista (D-026) | `app/build.gradle.kts` |

**Los límites de `verificarCodigo` son un trinquete:** son el máximo que hoy tiene el código
(`CalculadorAnalisis` marca el de clase; `MovimientosViewModel`, el de funciones públicas;
`SplashAnimadoKren`, el de función; `PantallaAnalisis.kt`, el de archivo).
Cuando se parte una clase o función grande, se **bajan** al nuevo máximo. Subirlos requiere
una decisión `D-0xx` en `docs/decisiones.md` que explique por qué esa clase no se puede partir.

Si una advertencia del compilador es intencional, se usa `@Suppress("...")` en la línea, con
un comentario que diga por qué.

Para comprobar que una guardia funciona, se rompe a propósito y se espera el fallo. Por
ejemplo: agregar `<string name="prueba">x</string>` sin usarlo y correr `./gradlew :app:lintPruebas`.

## Lista de revisión antes de cada commit

- [ ] ¿La clase que toqué sigue teniendo una sola razón para cambiar? ¿Agregué una sección
      `// ----` de un tema nuevo?
- [ ] ¿Algún cálculo de dinero, porcentaje o fecha quedó en un composable o `ViewModel`?
- [ ] ¿Escribo en más de una tabla? ¿Va en `enTransaccion`?
- [ ] ¿Escribo un acumulado como total en vez de sumarlo?
- [ ] ¿Lancé trabajo importante con `rememberCoroutineScope`?
- [ ] ¿Busqué si ya existía el componente, la función o la constante antes de escribirla?
- [ ] ¿Lo que reemplacé quedó borrado, con sus strings y pruebas?
- [ ] `./gradlew check` en verde.

## Pendientes conocidos

Cosas que rompen estas reglas y todavía no se arreglan, en orden de riesgo:

1. **`RaizViewModel`** junta sesión, foto, uso propio de Mercado y alertas. Es chico, pero si
   crece se separa el uso propio.
2. **Validar y volver a leer con `!!`** en 7 funciones de `RecurrentesViewModel`,
   `TarjetasViewModel`, `TopesViewModel` y `AhorroViewModel`, y en 4 de `Registro` y
   `ServicioTarjetas`: la validación debería devolver el valor ya leído.
