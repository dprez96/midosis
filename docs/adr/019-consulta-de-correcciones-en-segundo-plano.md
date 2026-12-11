# ADR-019. La aplicación consulta en segundo plano si la farmacia corrigió un tratamiento

**Estado:** propuesta

## Contexto

La HU-33 permite al químico farmacéutico corregir un tratamiento ya cargado y decir qué hace el
paciente mientras no carga el código de reemplazo: seguir o suspender. El teléfono se entera
preguntando a core por los jti de sus códigos (`POST /api/estado`).

Ese uso de la red se agregó con la HU-33 sin un ADR propio, aunque el ADR-017 lo exige. Además,
la consulta solo ocurría con la aplicación abierta: un paciente que no la abre no se entera de
que debe suspender un tratamiento, justo el caso en que más importa.

## Decisión

1. La aplicación consulta el estado de sus códigos al volver al frente y, en segundo plano, cada
   15 minutos como mínimo, con `JobScheduler`: solo con red, con persistencia tras el reinicio y
   solo mientras haya tratamientos cargados.
2. Si un código pasa a corregido o revocado, muestra una notificación local con el medicamento
   y la instrucción. Cada cambio se avisa una vez.
3. La consulta envía solo los jti, que son aleatorios. No se registra el teléfono en ningún
   servidor y no se usan servicios de Google.
4. La aplicación no desactiva las alarmas por su cuenta: la respuesta de core no va firmada y
   una respuesta falsa no debe poder apagar un tratamiento. El paciente las desactiva desde el
   aviso.

## Alternativas descartadas

- **Notificaciones push (Firebase Cloud Messaging).** Son instantáneas, pero exigen que core o
  Google relacionen cada código con un teléfono, lo que contradice el ADR-002, y dependen de los
  servicios de Google Play.
- **Consultar solo al abrir la aplicación.** Deja sin aviso al paciente que no la abre.
- **WorkManager.** Hace lo mismo que `JobScheduler` con una dependencia más.

## Consecuencias

- **Ventaja.** El paciente se entera de una corrección aunque no abra la aplicación.
- **Desventaja.** El aviso no es instantáneo: Android agrupa las revisiones y en el ahorro
  profundo puede atrasarlas. Si el paciente detiene la aplicación a la fuerza, no hay revisión
  hasta que la vuelva a abrir.
- core recibe una consulta periódica por teléfono con tratamientos. Por ejemplo, con 2.000
  teléfonos activos son unas 8 consultas por segundo en el peor caso.
- Mientras core no esté publicado, la compilación de depuración llega a él solo con
  `adb reverse tcp:8080 tcp:8080` y el teléfono conectado por USB (ADR-017).
