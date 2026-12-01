# Política de privacidad de MiDosis

Versión 1 · vigente desde el 11 de diciembre de 2026

Esta política explica qué datos usa MiDosis, dónde quedan, cuánto tiempo se
guardan y cómo ejercer tus derechos. Se aplica a la aplicación MiDosis Paciente
(Android), a la aplicación web MiDosis Farmacia y a los servicios centrales
MiDosis Core.

## 1. Quién es responsable de tus datos

- **Responsable del tratamiento:** la municipalidad de la comuna donde retiraste
  tu medicamento, a través de su farmacia popular.
- **Encargado del tratamiento:** MiDosis SpA, que opera la plataforma por cuenta
  de la municipalidad, según un contrato de encargo (Ley 21.719).

MiDosis SpA no vende medicamentos, no dispensa y no decide tu tratamiento.

## 2. Lo que MiDosis no recoge

MiDosis está diseñada para no saber quién eres:

- No pide nombre, RUT, teléfono, correo ni dirección.
- No usa cuentas ni contraseñas en la aplicación del paciente.
- No recoge tu ubicación, tus contactos ni tus fotos.
- No incluye publicidad ni herramientas de seguimiento de terceros.
- El código impreso en tu comprobante no lleva ningún dato que te identifique.

## 3. Datos que quedan en tu teléfono

| Dato | Para qué | Cuánto tiempo |
|---|---|---|
| Tu tratamiento: medicamento, dosis, horario, días indicados y entregados | Programar tus alarmas | Hasta que lo borres o desinstales la aplicación |
| Tus horarios (al despertar, comidas, al acostarte) | Ajustar las tomas a tu rutina | Ídem |
| Tus respuestas a cada alarma (tomé, posponer, omitir) | Mostrarte tu avance | Ídem |
| Perfiles que administras (hasta cuatro, con un apodo y un color) | Separar tratamientos de distintas personas | Ídem |

Estos datos se guardan **cifrados** y **no se envían** a MiDosis ni a la
farmacia. Nadie más que tú puede verlos.

## 4. Datos que guarda el servidor

Los servicios centrales se alojan en Google Cloud, región de Santiago, separados
por comuna.

| Dato | Para qué | Cuánto tiempo |
|---|---|---|
| Registro de cada emisión: comuna, punto de dispensación, productos, días indicados y entregados, quién la emitió, fecha y versión del consentimiento aceptado | Trazabilidad de la dispensación, corrección y auditoría | El plazo que fija el contrato con la municipalidad |
| Sobre para recuperar el tratamiento con el código corto y el PIN, cifrado | Que puedas cargar tu tratamiento si no escaneas el código | Hasta que lo cargues o hasta 72 horas |
| Correcciones y validaciones del químico farmacéutico | Avisarte si tu tratamiento cambió | Igual que la emisión |
| Eventos de seguridad y auditoría, con los usuarios de la farmacia seudonimizados | Detectar abusos e investigar incidentes | El plazo que fija el contrato con la municipalidad |

Ninguno de estos registros contiene tu nombre, RUT ni teléfono. Los respaldos
de la base de datos se guardan 7 días (diarios) y 90 días (semanales).

## 5. Cuándo la aplicación usa internet

La aplicación funciona sin internet. Solo se conecta para:

- **Cargar tu tratamiento con el código corto y el PIN**, si no escaneas el código.
- **Consultar si la farmacia corrigió tu tratamiento.** Envía solo el
  identificador de la emisión, que no te identifica.

## 6. Permisos que pide la aplicación

| Permiso | Para qué |
|---|---|
| Cámara | Escanear el código del comprobante. Las imágenes no se guardan ni se envían |
| Notificaciones, alarmas exactas y pantalla completa | Avisarte a la hora de cada toma |
| Iniciar al encender el teléfono | Volver a programar las alarmas después de un reinicio |
| Excepción del ahorro de batería | Que las alarmas suenen aunque el teléfono esté en reposo |
| Internet | Lo indicado en la sección 5 |

## 7. Tus derechos

Según la Ley 21.719 puedes pedir acceso, rectificación, supresión, oposición y
portabilidad de tus datos.

- **En tu teléfono:** desde la aplicación puedes ver tus datos y borrar un
  tratamiento o todos tus datos en cualquier momento. El borrado es inmediato.
- **En el servidor:** como el servidor no sabe quién eres, para pedir que se
  suprima o se revise una emisión, acude a la farmacia popular con tu
  comprobante. La municipalidad responde en los plazos que fija la ley.

También puedes reclamar ante la Agencia de Protección de Datos Personales.

## 8. Seguridad

- El contenido del código va firmado digitalmente y cifrado.
- Las claves de firma viven en un módulo de claves en la nube y nunca salen de él.
- Los datos de cada comuna están aislados en la base de datos.
- La comunicación con el servidor usa conexiones cifradas (HTTPS).
- Ante un incidente de seguridad, MiDosis SpA avisa a la municipalidad dentro
  de 24 horas (Ley 21.663).

## 9. Menores de edad

La aplicación puede administrar el tratamiento de un niño o niña desde el
teléfono de su madre, padre o cuidador, mediante un perfil. No se recoge ningún
dato del menor fuera de ese teléfono.

## 10. Cambios a esta política

Cada cambio sube la versión de este documento. Si el cambio afecta lo que se
recoge o cómo se usa, la aplicación te lo mostrará antes de seguir.
