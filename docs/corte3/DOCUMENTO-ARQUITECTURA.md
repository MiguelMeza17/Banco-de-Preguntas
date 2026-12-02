# Banco de Preguntas Saber Pro — Documento de arquitectura (tercer corte)

**Universidad del Cauca** · Facultad de Ingeniería Electrónica y Telecomunicaciones · Programa de Ingeniería de Sistemas
**Ingeniería de Software II — Teoría y Laboratorio, Grupo A · 2026.2**
**Profesor:** W. Libardo Pantoja Yépez

**Equipo (Grupo 7):** Duvan Alexis Hoyos Meneses · Juan José Hurtado Molano · Santiago Vidal Martínez · Miguel Ángel Meza López

**Repositorio:** https://github.com/MiguelMeza17/Banco-de-Preguntas

---

## 1. Introducción

Este documento describe la arquitectura del **Sistema para la Gestión, Validación y Administración de
un Banco de Preguntas para las Pruebas Saber Pro** al cierre de la tercera iteración. Recoge lo
construido en los tres cortes:

| Iteración | Estilo arquitectónico | Qué se agregó |
|---|---|---|
| Corte 1 | Monolito en capas (MVC) con Swing | Crear preguntas con validación estructural, estados, listado con filtros, asignación de revisores. |
| Corte 2 | Microservicios orientados a eventos | 4 servicios con base de datos propia, bus de eventos, API Gateway con fachada, frontend web separado, evaluación por pares (HU-5), 7 patrones GoF. |
| Corte 3 | Microservicios + **arquitectura hexagonal y DDD** en `preguntas-service` + **seguridad con Keycloak y JWT** + **Docker Compose** | Historial de revisiones y versión mejorada (HU-6), servicio de auditoría separado, correcciones de la retroalimentación del corte 2 y 3 patrones GoF nuevos. |

El documento sigue la estructura pedida para el tercer corte: historias de usuario de las tres
iteraciones, planificación de los sprints, escenarios de calidad, arquitectura con el modelo C4
(con los aspectos de seguridad), evidencia de la dockerización, patrones de diseño y la URL del
repositorio. Los diagramas están en Mermaid dentro de los archivos `.md` del repositorio, así que
GitHub los dibuja directamente.

### 1.1 Correcciones de la retroalimentación del corte 2

| Observación del profesor | Qué se hizo | Dónde |
|---|---|---|
| "Al aprobar el revisor una pregunta, su estado debería ser Aprobada, no En revisión." | Se encontraron dos causas: (1) el estado lo actualiza un evento asíncrono y el frontend recargaba la pregunta antes de que llegara; (2) con varios revisores la pregunta espera a que evalúen todos y eso no se mostraba. Ahora `POST /revisiones/{id}/evaluar` responde con el **progreso** de la revisión (cuántos faltan y el dictamen final), el revisor ve de inmediato "Revisión completa: la pregunta quedó Aprobada" o "Faltan N revisores", y su tarjeta muestra a la vez su dictamen y el estado real de la pregunta. | `revision-service` (`ProgresoRevision`, `EvaluacionResponse`), `frontend-web` |
| "El contexto de auditoría debe ser distinto al de preguntas-service." | Nuevo microservicio **`auditoria-service`** con su propia base de datos. Escucha todos los eventos del bus y guarda una traza inmutable de quién hizo qué y cuándo (RF-29, RF-30, RNF-09). `preguntas-service` ahora publica también `PreguntaEditada` y `PreguntaCambioDeEstado`. | `auditoria-service`, sección 6 |
| "No quedó claro el modelo C4. El nivel 4 no debe ser un diagrama de clases general, sino un zoom a un componente." | El C4 se rehízo nivel por nivel; el nivel 4 hace zoom solo al componente *Versión mejorada* de `preguntas-service`. | Sección 5 |
| "Mejorar la escritura de los criterios de aceptación: dado, cuando, entonces." | Todas las historias de usuario se reescribieron con criterios **Dado / Cuando / Entonces**. | Sección 2 |

---

## 2. Historias de usuario (tres iteraciones)

Las historias HU-01 a HU-05 vienen de los cortes anteriores (se mantienen, ahora corriendo sobre la
arquitectura del corte 3); HU-06 es la historia nueva del tercer corte.

### HU-01 · Crear preguntas de selección múltiple (cortes 1, 2 y 3)

> **Como** autor de preguntas **necesito** crear preguntas de selección múltiple con única respuesta,
> acordes al Diseño Centrado en Evidencia, **para** alimentar el banco de preguntas Saber Pro.

| # | Dado | Cuando | Entonces |
|---|---|---|---|
| 1 | que inicié sesión con rol AUTOR | guardo una pregunta con contexto, pregunta directa, cuatro opciones, respuesta correcta, justificación, bibliografía, competencia, tema, subtema y dificultad | el sistema la guarda en estado **Borrador**, versión 1, con mi usuario como autor. |
| 2 | que estoy creando una pregunta | dejo el contexto vacío o escribo dos preguntas directas | el sistema no la guarda y me muestra **todos** los errores (RF-08, RF-09). |
| 3 | que estoy creando una pregunta | una opción dice "Todas las anteriores" o "Ninguna de las anteriores" (sin importar tildes ni mayúsculas) | el sistema la rechaza indicando la opción y la regla RF-12. |
| 4 | que estoy creando una pregunta | repito una opción, dejo una vacía o pongo una clave distinta de A–D | el sistema la rechaza (RF-10, RF-11, RF-13). |
| 5 | que inicié sesión con rol REVISOR | intento crear una pregunta | el sistema responde **403** y no la guarda. |

### HU-02 · Enviar a revisión con estados en colores (cortes 1, 2 y 3)

> **Como** autor de preguntas **necesito** cambiar el estado de mis preguntas de "Borrador" a
> "Pendiente de revisión" **para** que el administrador les asigne al menos un revisor.

| # | Dado | Cuando | Entonces |
|---|---|---|---|
| 1 | una pregunta mía en Borrador | pulso "Enviar a revisión" | pasa a **Pendiente de revisión** y el administrador recibe una notificación. |
| 2 | una pregunta de otro autor | intento enviarla a revisión | el sistema lo impide ("Solo el autor de la pregunta puede enviar a revisión"). |
| 3 | una pregunta ya Pendiente de revisión | intento enviarla otra vez | el sistema responde que la transición no es válida desde ese estado (patrón State). |
| 4 | cualquier listado de preguntas | lo veo en pantalla | cada estado tiene su color (Borrador gris, Pendiente ámbar, En revisión azul, Aprobada verde, Rechazada rojo, Publicada turquesa, Archivada gris). |

### HU-03 · Listar mis preguntas con paginación y filtros (cortes 1, 2 y 3)

> **Como** autor de preguntas **necesito** listar las preguntas que he creado **para** poder más
> adelante verlas y editarlas.

| # | Dado | Cuando | Entonces |
|---|---|---|---|
| 1 | que tengo más preguntas que el tamaño de página | abro "Mis preguntas" | veo solo las mías, de la más reciente a la más antigua, paginadas, con el total de páginas. |
| 2 | el listado abierto | filtro por estado, tema, competencia, dificultad o texto | se combinan los filtros (AND) y la paginación se recalcula en la base de datos. |
| 3 | una pregunta en Borrador | pulso "Editar" y guardo | se actualiza el contenido y queda registrado en la auditoría (RF-06, RF-29). |
| 4 | que inicié sesión como DOCENTE o ESTUDIANTE | consulto el banco | solo veo preguntas **Publicadas**, aunque pida otro estado. |

### HU-04 · Asignar entre 1 y 3 revisores (cortes 1, 2 y 3)

> **Como** administrador **necesito** asignar revisores (entre 1 y 3) a las preguntas en estado
> "Pendiente de revisión" **para** que sean revisadas por otros docentes.

| # | Dado | Cuando | Entonces |
|---|---|---|---|
| 1 | una pregunta Pendiente de revisión | asigno 1 a 3 revisores activos | se crean las asignaciones, la pregunta pasa a **En revisión** y cada revisor recibe una notificación ("correo" simulado). |
| 2 | una pregunta en otro estado | intento asignar revisores | el sistema responde 409 indicando el estado actual. |
| 3 | un usuario que no es revisor o está inactivo | lo incluyo en la asignación | el sistema rechaza la asignación. |
| 4 | que inicié sesión como AUTOR | intento asignar revisores | el gateway responde **403** antes de llegar al servicio. |

### HU-05 · Evaluar las preguntas asignadas (corte 2, se mantiene)

> **Como** revisor **necesito** listar las preguntas que me han sido asignadas **para** leerlas,
> dejar la evaluación y cambiar el estado a Aprobada/Rechazada.

| # | Dado | Cuando | Entonces |
|---|---|---|---|
| 1 | que inicié sesión como REVISOR | abro "Mis revisiones" | veo solo mis asignaciones, primero las pendientes, con mi dictamen **y el estado real de la pregunta**. |
| 2 | una revisión asignada | la abro | pasa de Asignada a En revisión. |
| 3 | que soy el único revisor | apruebo la pregunta | el sistema me confirma "Revisión completa: la pregunta quedó **Aprobada**" y la pregunta queda Aprobada (corrección del corte 2). |
| 4 | que hay otro revisor pendiente | emito mi dictamen | el sistema me indica cuántos revisores faltan y la pregunta sigue En revisión hasta el último dictamen. |
| 5 | una revisión | la rechazo sin observaciones | el sistema lo impide: un rechazo exige observaciones para el autor. |
| 6 | una revisión asignada a otro revisor | intento evaluarla | el sistema lo impide (409); un revisor tampoco puede ver la bandeja de otro (403). |
| 7 | que emití mi dictamen | — | el autor y el administrador reciben una notificación; si la revisión terminó, con el dictamen final (basta un rechazo para que la pregunta quede rechazada). |

### HU-06 · Historial de revisiones y versión mejorada (**nueva en el corte 3**)

> **Como** autor de preguntas **necesito** listar y ver el historial de revisiones y sus observaciones
> **para** poder sacar una versión mejorada de la pregunta y cambiar de estado.
> *Contexto: el sistema debe enviar notificaciones a los implicados.*

| # | Dado | Cuando | Entonces |
|---|---|---|---|
| 1 | una pregunta mía que ya pasó por revisión | pulso "Historial" | veo cada versión con su estado, sus revisores (por nombre), el dictamen de cada uno, sus observaciones y el dictamen final de esa ronda. |
| 2 | una pregunta mía **Rechazada** | pulso "Crear versión mejorada", corrijo según las observaciones y guardo | se crea la **versión 2** (copia de la anterior con mis cambios, en Borrador o, si lo marco, en Pendiente de revisión) y la versión 1 queda **Archivada** (no se borra, RNF-16). |
| 3 | que creé una versión mejorada | — | los revisores de la versión anterior, el administrador y yo recibimos una notificación; queda registrado en la auditoría. |
| 4 | que el contenido corregido no cumple la validación estructural | intento crear la versión | no se crea nada y la versión rechazada sigue igual. |
| 5 | una pregunta que no está Rechazada, o de otro autor | intento crear una versión mejorada | el sistema lo impide (409). |
| 6 | cualquiera de las versiones | consulto sus versiones | obtengo la cadena completa v1 → v2 → … en orden, desde cualquier versión. |

### Historias técnicas del corte 3 (requisitos no funcionales)

| Historia | Criterio de aceptación (Dado / Cuando / Entonces) |
|---|---|
| **Seguridad:** autenticación y autorización con tokens JWT emitidos por Keycloak. | **Dado** un usuario sin token, **cuando** llama a cualquier `/api/**`, **entonces** recibe 401. **Dado** un token con un rol sin permiso, **cuando** llama a una operación restringida, **entonces** recibe 403 tanto en el gateway como en el servicio. **Dado** un token válido, **cuando** actúa, **entonces** el sistema toma su identidad del claim `usuario_id` y no del cuerpo de la petición. |
| **Modificabilidad:** arquitectura hexagonal + DDD en el microservicio con más reglas de dominio. | **Dado** el código de `preguntas-service`, **cuando** se revisa el paquete `dominio`, **entonces** no importa Spring, JPA ni HTTP, y los casos de uso se prueban con adaptadores en memoria. |
| **Despliegue:** dockerizar con Docker Compose y volúmenes. | **Dado** el repositorio, **cuando** se ejecuta `docker compose up -d --build`, **entonces** arrancan los 15 contenedores y, **cuando** se reinician, **entonces** los datos se conservan en los volúmenes. |

---

## 3. Planificación de los sprints (Jira)

La planificación se lleva en Jira (proyecto **SCRUM — "Mi equipo de software"**) y se refleja en los
issues de GitHub con las etiquetas `sprint-N`, `pts-N` y `epic-*`.

| Sprint | Fechas | Épicas | Puntos |
|---|---|---|---|
| Sprint 1 (corte 1) | 18 sep – 2 oct 2026 | HU-1 a HU-4 en el monolito MVC | — |
| Sprint 2 (corte 2) | 9 oct – 23 oct 2026 | Refactor a microservicios (HU-1 a HU-4), HU-5, arquitectura base distribuida | 39 tareas |
| Sprint 3 (corte 3) | 23 nov – 7 dic 2026 | E7 HU-6 · E8 Keycloak/JWT · E9 Hexagonal/DDD · E10 Docker · E11 Correcciones · E12 Documento y sustentación | 86 puntos, 33 tareas |

**Reparto del Sprint 3**

| Integrante | Épicas / tareas | Puntos |
|---|---|---|
| Miguel Ángel Meza López | E7 HU-6 (T7.1–T7.6), T11.1, T12.3, T12.7 | 22 |
| Santiago Vidal Martínez | E8 Keycloak + JWT (T8.1–T8.7), T12.4 | 20 |
| Duvan Alexis Hoyos | E9 Hexagonal + DDD (T9.1–T9.6), T11.2, T11.3 | 23 |
| Juan José Hurtado | E10 Docker Compose (T10.1–T10.4), T12.1, T12.2, T12.5, T12.6 | 21 |

> **Pantallazos:** insertar aquí las capturas del tablero/backlog de Jira de los Sprints 1, 2 y 3
> (Jira → Backlog / Informes → Informe de sprint). Los de los sprints 1 y 2 están en los PDF de los
> cortes anteriores.

---

## 4. Escenarios de calidad

### 4.1 Modificabilidad

| Campo | Descripción |
|---|---|
| **Contexto** | El comité académico pide un nuevo criterio de calidad para las preguntas (por ejemplo: "ningún distractor puede tener más del doble de palabras que la respuesta correcta") y, más adelante, cambiar el motor de base de datos del contexto de Autoría. RNF-11, RNF-13 y RNF-14 piden incorporar cambios sin tocar significativamente lo existente. |
| **Fuente del estímulo** | Un desarrollador del equipo. |
| **Estímulo** | (a) Agregar una regla de validación estructural nueva. (b) Reemplazar la persistencia JPA de `preguntas-service` por otra tecnología. |
| **Artefacto** | `preguntas-service`: cadena de validación (`dominio.validacion`) y puerto `RepositorioPreguntas`. |
| **Ambiente** | Tiempo de diseño y desarrollo de una nueva iteración. |
| **Respuesta** | (a) Se crea una subclase de `ReglaValidacion` y se enlaza en `ValidadorEstructural` (Chain of Responsibility); ninguna regla existente cambia. (b) Se escribe un nuevo adaptador de salida que implemente `RepositorioPreguntas`; el dominio, los casos de uso, el controlador y las pruebas del dominio no cambian (arquitectura hexagonal). |
| **Medición de la respuesta** | (a) 1 clase nueva + 1 línea modificada, menos de 2 horas, las pruebas existentes siguen pasando. (b) 0 clases del paquete `dominio` ni de `aplicacion` modificadas; solo cambia el paquete `infraestructura.salida.persistencia`. |
| **Resultado esperado** | Las 127 pruebas de `preguntas-service` siguen pasando; las de dominio y aplicación corren sin base de datos (adaptadores en memoria, `CasosDeUsoPreguntaTest`). |

**Tácticas:** *encapsular* (puertos del dominio), *usar intermediarios* (adaptadores, fachada),
*restringir dependencias* (el dominio no depende de frameworks), *abstraer servicios comunes*
(eventos de dominio publicados por un puerto).

### 4.2 Escalabilidad

| Campo | Descripción |
|---|---|
| **Contexto** | Semana previa a las pruebas Saber Pro: docentes de varias facultades cargan y envían preguntas a revisión al mismo tiempo y los revisores evalúan en paralelo. RNF-17 pide 500 usuarios concurrentes con respuestas de consulta por debajo de 3 s. |
| **Fuente del estímulo** | 500 usuarios concurrentes (autores, revisores y administradores), autenticados con Keycloak. |
| **Estímulo** | La carga sube de 100 a 500 usuarios en 10 minutos, con picos de 50 consultas/s y 10 evaluaciones/s. |
| **Artefacto** | `preguntas-service`, `revision-service`, `auditoria-service`, el bus de eventos y el gateway. |
| **Ambiente** | Producción con Docker Compose (o un orquestador), operación normal. |
| **Respuesta** | Se agregan réplicas de los servicios de negocio sin cambiar código: no guardan estado de sesión (la identidad viaja en el JWT y se valida localmente con las llaves públicas de Keycloak, sin llamarlo en cada petición), cada servicio tiene su base de datos y las suscripciones durables compartidas reparten los eventos entre réplicas sin perderlos ni duplicar su efecto. |
| **Medición de la respuesta** | El 95 % de las consultas responde en menos de 3 s con 500 usuarios; 0 eventos perdidos; al duplicar la carga y las réplicas, el tiempo de procesamiento de eventos crece menos del 20 %. |
| **Resultado esperado** | Con 2 réplicas de `preguntas-service` y de `revision-service` se atienden 500 usuarios cumpliendo la medición; agregar una réplica toma menos de 5 minutos. |

**Tácticas:** *introducir concurrencia* (réplicas y consumidores en competencia), *mantener varias
copias de cómputo*, *reducir la sobrecarga* (validación local del JWT, paginación en la base de
datos), *colas de mensajes* (bus de eventos con suscripciones durables), *consumidores idempotentes*.

### 4.3 Seguridad (complementario)

| Campo | Descripción |
|---|---|
| **Fuente / estímulo** | Un usuario autenticado con rol AUTOR intenta asignar revisores o publicar una pregunta; un atacante intenta usar la API sin token o con un token alterado. |
| **Artefacto** | API Gateway y microservicios (resource servers OAuth2). |
| **Respuesta** | Sin token o con firma inválida: 401. Rol sin permiso: 403 en el gateway y de nuevo en el servicio (defensa en profundidad). La identidad se toma del token, no del cuerpo. Los inicios de sesión quedan en los eventos de Keycloak y las acciones sobre preguntas en `auditoria-service`. |
| **Medición** | 100 % de los intentos no autorizados bloqueados (verificado por las pruebas automatizadas 401/403 de cada servicio y por la prueba de punta a punta). |

---
