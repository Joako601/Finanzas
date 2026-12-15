# `:core:voz`

Dictado procesado en el teléfono, para registrar un movimiento o buscar hablando.

- `DictadoLocal` usa `SpeechRecognizer.createOnDeviceSpeechRecognizer`: si el teléfono no
  puede reconocer sin red, el dictado no se ofrece. Nunca cae al reconocimiento en la nube.
- `EscuchaViva` y `AvisoDictado` son la interfaz de Compose mientras escucha.
- El texto reconocido lo interpreta `interpretarMovimiento` en
  [`:core:domain`](../domain/README.md); este módulo no sabe de dinero.

No depende de `:core:data` ni tiene red. Lo usan `:app` (registrar) y `:feature:nube`
(buscar en el catálogo).

Para diagnosticar en un teléfono: `adb logcat -s Dictado`. En teléfonos sin el modelo
`es-MX` se usa `es-US`.
