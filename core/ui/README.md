# `:core:ui`

Las piezas visuales que comparten `:app` y `:feature:nube`.

- Botones (`BotonPrincipal`, `BotonSecundario`), `SelectorSegmentadoSeda` y `CargandoKren`.
- `AnimacionLottie` y `rememberAnimacionesDesactivadas`, que respetan "Quitar animaciones".
- El movimiento propio de Kren ([D-030](../../docs/decisiones.md)): `toqueTactil`,
  `rememberTinta`, `cambioVertical`, `llegaDelDedo` y `segunPeso`.
- `PaginaKren`: márgenes, desplazamiento y ancho máximo de una pestaña o subpantalla.

No conoce el dominio, la base ni la red: un módulo nuevo puede usar un botón sin cargar con
Firebase. Lo que solo usa una pantalla se queda en su módulo.
