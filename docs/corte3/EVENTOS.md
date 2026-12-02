# Contrato de eventos — Corte 3

Todos los mensajes viajan por el bus (ActiveMQ Artemis) en **tópicos** con suscripciones durables y
compartidas. El cuerpo es JSON y la cabecera `_tipo` lleva el **nombre lógico** del evento. Cada
consumidor define su propia clase solo con los campos que usa, así que un productor puede agregar
campos sin romperlo. `auditoria-service` lee el mensaje crudo y no depende de ninguna clase.

| Tópico | `_tipo` | Productor | Consumidores | Campos principales |
|---|---|---|---|---|
| `banco.preguntas.creada` | `PreguntaCreada` | preguntas | notificaciones, auditoría | `preguntaId`, `autorId`, `titulo`, `competencia`, `tema`, `ocurridoEn` |
| `banco.preguntas.editada` *(nuevo)* | `PreguntaEditada` | preguntas | auditoría | `preguntaId`, `usuarioId`, `titulo`, `ocurridoEn` |
| `banco.preguntas.enviada-revision` | `PreguntaEnviadaARevision` | preguntas | notificaciones, auditoría | `preguntaId`, `autorId`, `titulo`, `version` *(nuevo)*, `versionAnteriorId` *(nuevo)*, `ocurridoEn` |
| `banco.preguntas.cambio-estado` *(nuevo)* | `PreguntaCambioDeEstado` | preguntas (lo registra el agregado en cada transición) | auditoría | `preguntaId`, `usuarioId` (nulo si lo provocó otro contexto), `estadoAnterior`, `estadoNuevo`, `ocurridoEn` |
| `banco.preguntas.versionada` *(nuevo, HU-6)* | `PreguntaVersionada` | preguntas | notificaciones, auditoría | `preguntaId` (la nueva), `versionAnteriorId`, `autorId`, `version`, `titulo`, `ocurridoEn` |
| `banco.revisiones.revisores-asignados` | `RevisoresAsignados` | revisión | preguntas, notificaciones, auditoría | `preguntaId`, `revisionIds`, `revisorIds`, `ocurridoEn` |
| `banco.revisiones.pregunta-evaluada` | `PreguntaEvaluada` | revisión | preguntas, notificaciones, auditoría | `revisionId`, `preguntaId`, `revisorId`, `resultado`, `observaciones`, `destinatarios`, `revisionCompleta`, `resultadoPregunta`, `ocurridoEn` |

## Garantías

- **Después del commit:** los eventos se reenvían al bus con `@TransactionalEventListener`, así no se
  anuncia un cambio que luego se deshace.
- **Durables y compartidas:** si un servicio está caído los mensajes esperan; varias réplicas de un
  servicio se reparten los mensajes (consumidores en competencia).
- **Idempotencia:** `registrarInicioRevision` y `registrarDictamen` no hacen nada si la pregunta ya no
  está en el estado esperado; las proyecciones de notificaciones se guardan con `save` por id.
