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

## 5. Arquitectura y diseño (modelo C4)

### 5.1 Segunda iteración (resumen)

En el corte 2 el monolito se dividió en `usuarios-service`, `preguntas-service`, `revision-service` y
`notificaciones-service`, cada uno con su base de datos, comunicados por un bus de eventos
(ActiveMQ Artemis) y expuestos a un frontend web por un API Gateway con fachada. El detalle está en
[`docs/corte2/ARQUITECTURA-C4.md`](../corte2/ARQUITECTURA-C4.md). La tercera iteración conserva esa
base y agrega lo que se ve en los diagramas siguientes.

### 5.2 Nivel 1 — Contexto del sistema (tercera iteración)

```mermaid
flowchart TB
    autor["👤 Autor de preguntas<br/>Crea preguntas y saca versiones mejoradas"]
    admin["👤 Administrador<br/>Gestiona usuarios, asigna revisores, publica, audita"]
    revisor["👤 Revisor<br/>Evalúa las preguntas asignadas"]
    docente["👤 Docente / Estudiante<br/>Consulta el banco publicado"]
    sistema["🖥️ Sistema Banco de Preguntas Saber Pro<br/>Gestión, validación, revisión por pares,<br/>versionado y auditoría de preguntas"]
    kc["🔐 Keycloak<br/>Proveedor de identidad (OIDC)<br/>Autentica y emite tokens JWT"]
    correo["✉️ Servicio de correo<br/>(simulado)"]

    autor & admin & revisor & docente -->|"usa (navegador)"| sistema
    autor & admin & revisor & docente -->|"inicia sesión"| kc
    kc -->|"token JWT firmado (roles, usuario_id)"| sistema
    sistema -->|"crea cuentas y asigna roles (API de administración)"| kc
    sistema -. "avisos" .-> correo
```

### 5.3 Nivel 2 — Contenedores

```mermaid
flowchart TB
    nav["Navegador<br/>(usuario)"]
    kc["Keycloak 26<br/>realm banco-preguntas<br/>:8180"]
    kcdb[("PostgreSQL<br/>keycloak")]

    subgraph sistema["Sistema Banco de Preguntas (docker compose)"]
        front["frontend-web<br/>HTML + JS, login OIDC con PKCE<br/>:3000"]
        gw["api-gateway<br/>Spring Cloud Gateway<br/>Resource server JWT · Rutas · Fachada<br/>:8080"]
        us["usuarios-service<br/>Perfiles y roles<br/>:8081"]
        ps["preguntas-service<br/>Autoría — HEXAGONAL + DDD<br/>:8082"]
        rs["revision-service<br/>Revisión por pares<br/>:8083"]
        ns["notificaciones-service<br/>Avisos<br/>:8085"]
        as["auditoria-service<br/>Traza inmutable<br/>:8086"]
        bus[("event-bus<br/>ActiveMQ Artemis<br/>:61616")]
        dbu[("PostgreSQL<br/>usuarios")]
        dbp[("PostgreSQL<br/>preguntas")]
        dbr[("PostgreSQL<br/>revisión")]
        dbn[("PostgreSQL<br/>notificaciones")]
        dba[("PostgreSQL<br/>auditoría")]
    end

    nav -->|"HTTPS / HTML"| front
    nav -->|"1. login (PKCE)"| kc
    nav -->|"2. REST + Bearer JWT"| gw
    gw -->|"valida firma con JWKS"| kc
    gw -->|"REST + mismo JWT (token relay)"| us & ps & rs & ns & as
    us -->|"API admin (client credentials)"| kc
    kc --- kcdb
    us --- dbu
    ps --- dbp
    rs --- dbr
    ns --- dbn
    as --- dba
    ps -->|"PreguntaCreada, Editada, EnviadaARevision,<br/>CambioDeEstado, Versionada"| bus
    rs -->|"RevisoresAsignados, PreguntaEvaluada"| bus
    bus -->|"eventos de revisión"| ps
    bus -->|"todos los de interés"| ns
    bus -->|"todos"| as
```

Cada contenedor de negocio valida por su cuenta el JWT (resource server). Las bases de datos y el bus
guardan sus datos en **volúmenes de Docker** (sección 7).

### 5.4 Aspectos de seguridad: autenticación con Keycloak y JWT

```mermaid
sequenceDiagram
    autonumber
    actor U as Usuario
    participant F as frontend-web
    participant K as Keycloak
    participant G as api-gateway
    participant P as preguntas-service
    U->>F: Abre la aplicación
    F->>K: Redirige a /auth (code_challenge S256, PKCE)
    U->>K: Usuario y contraseña (nunca pasan por el frontend)
    K-->>F: Redirige con ?code
    F->>K: POST /token (code + code_verifier)
    K-->>F: access_token JWT (iss, exp, realm_access.roles, usuario_id) + refresh_token
    F->>G: POST /api/preguntas  Authorization: Bearer JWT
    G->>G: Valida firma (llaves JWKS de Keycloak en caché), iss y exp.<br/>Reglas por ruta (p. ej. asignar exige ADMINISTRADOR)
    G->>P: Reenvía la petición con el mismo JWT
    P->>P: Vuelve a validar el JWT y aplica @PreAuthorize hasRole AUTOR.<br/>autorId sale del claim usuario_id
    P-->>G: 201 Created
    G-->>F: 201 Created
    Note over F,K: Antes de vencer, el frontend renueva el token con el refresh_token.<br/>"Salir" cierra la sesión en Keycloak.
```

| Elemento | Decisión |
|---|---|
| Realm | `banco-preguntas`, importado automáticamente desde `keycloak/realm-banco-preguntas.json` (roles, clientes, mapper, usuarios demo, política de contraseñas, protección contra fuerza bruta, eventos de login activados para RNF-09). |
| Roles de realm | `ADMINISTRADOR`, `AUTOR`, `REVISOR`, `DOCENTE`, `ESTUDIANTE` → en Spring `ROLE_<ROL>`. |
| Cliente `banco-frontend` | Público, flujo Authorization Code + **PKCE S256**. Tiene *direct access grants* solo para probar desde Postman. |
| Claim `usuario_id` | Mapper de atributo de usuario: enlaza la cuenta de Keycloak con el perfil de `usuarios-service`. Los servicios lo usan como identidad; nunca confían en un `usuarioId` enviado en el cuerpo. |
| Cliente `usuarios-service` | Confidencial con *service account* (`manage-users`): el administrador registra usuarios por `POST /api/usuarios` (o Postman) y el servicio crea la cuenta en Keycloak con su rol y su `usuario_id`. Las contraseñas solo las guarda Keycloak (hash seguro, RNF-08). |
| Validación | Gateway y servicios son *resource servers* OAuth2: validan la firma RS256 con las llaves públicas (JWKS), el emisor y la expiración. |
| Autorización | En el gateway por ruta (primera barrera) y en cada servicio con `@PreAuthorize` (defensa en profundidad). |

### 5.5 Nivel 3 — Componentes de `preguntas-service` (arquitectura hexagonal + DDD)

```mermaid
flowchart LR
    gw["api-gateway"]
    bus[("event-bus")]
    db[("PostgreSQL preguntas")]

    subgraph infra_in["Infraestructura · adaptadores de ENTRADA"]
        ctrl["PreguntaController<br/>REST + seguridad"]
        adap["PreguntaRequestAdapter<br/>Adapter"]
        cons["ConsumidorEventosRevision<br/>JMS (Observer)"]
    end

    subgraph app["Aplicación · casos de uso"]
        pin["Puertos de entrada<br/>CrearPregunta · EditarPregunta · ConsultarPreguntas<br/>CambiarEstado · RegistrarResultadoRevision<br/>CrearVersionMejorada"]
        svc["Servicios de aplicación<br/>(una clase por caso de uso)"]
    end

    subgraph dom["Dominio · Java puro (DDD)"]
        agg["Pregunta<br/>raíz del agregado<br/>Builder · Prototype"]
        vo["Opciones · Clasificacion · Dictamen<br/>objetos de valor"]
        st["EstadoPregunta<br/>State (7 estados)"]
        fab["FabricaPreguntas / CreadorPregunta<br/>Factory Method + Template Method"]
        val["ValidadorEstructural<br/>Chain of Responsibility"]
        ev["Eventos de dominio"]
        pout["Puertos de salida<br/>RepositorioPreguntas · PublicadorEventos · UnidadDeTrabajo"]
    end

    subgraph infra_out["Infraestructura · adaptadores de SALIDA"]
        jpa["RepositorioPreguntasJpa<br/>+ PreguntaEntidad + MapeadorPregunta"]
        fil["CombinadorFiltros / EstrategiaFiltro<br/>Strategy → SQL"]
        pub["PublicadorEventosSpring + ReenvioEventosAlBus<br/>JMS después del commit"]
        tx["UnidadDeTrabajoSpring<br/>transacciones"]
    end

    gw --> ctrl --> adap --> pin
    bus --> cons --> pin
    pin --> svc
    svc --> agg & fab & pout
    fab --> val
    agg --> st & vo & ev
    pout -.implementa.- jpa & pub & tx
    jpa --> fil
    jpa --> db
    pub --> bus
```

**Regla de dependencias:** las flechas siempre apuntan hacia el dominio. El paquete `dominio` no
importa nada de Spring, JPA, Jackson ni HTTP; la aplicación solo conoce los puertos; los adaptadores
dependen de los puertos y no al revés. La entidad JPA (`PreguntaEntidad`) es distinta del agregado
(`Pregunta`), y `MapeadorPregunta` traduce entre los dos.

```text
preguntas-service/src/main/java/co/unicauca/bancopreguntas/preguntas/
├── dominio/                       ← núcleo (Java puro)
│   ├── modelo/                    Pregunta (agregado), Opciones, Clasificacion, Dictamen, estado/ (State)
│   ├── fabrica/                   Factory Method + FuenteDatosPregunta (objetivo del Adapter)
│   ├── validacion/                Chain of Responsibility (6 reglas RF-08 a RF-13)
│   ├── evento/                    eventos de dominio y tópicos
│   ├── busqueda/                  CriteriosBusqueda, Pagina
│   └── puerto/                    RepositorioPreguntas, PublicadorEventos, UnidadDeTrabajo
├── aplicacion/
│   ├── puerto/entrada/            6 interfaces de casos de uso
│   └── servicio/                  6 servicios de aplicación
└── infraestructura/
    ├── entrada/rest/              controlador, DTO, adaptador, manejo de errores
    ├── entrada/mensajeria/        consumidor de eventos de revisión
    ├── salida/persistencia/       entidad JPA, mapeador, repositorio, filtros (Strategy), transacción
    ├── salida/mensajeria/         publicación al bus
    └── config/                    ensamblado del hexágono, seguridad, OpenAPI
```

### 5.6 Nivel 3 — Componentes de los demás contenedores

| Contenedor | Componentes principales |
|---|---|
| `api-gateway` | `SeguridadConfig` (resource server, reglas por ruta, CORS), rutas de Spring Cloud Gateway, `BancoPreguntasFacade` (Facade) con `ClientesMicroservicios` y `ReenvioToken` (token relay). Operaciones compuestas: bandeja del revisor, detalle, **historial de revisiones de todas las versiones (HU-6)** y asignación validada. |
| `revision-service` | `RevisionController` (identidad del token), `AsignacionRevisionService`, `EvaluacionRevisionService`, `ConsultaRevisionService`, dominio `Revision` + `EstadoRevision` + **`ProgresoRevision`** (objeto de valor del dictamen final), publicación de eventos. |
| `usuarios-service` | `UsuarioController` (`/usuarios/yo`, registro solo ADMIN), `UsuarioService`, puerto **`ProveedorIdentidad`** con el adaptador `KeycloakAdminCliente` (API de administración de Keycloak), sincronización de cuentas al arrancar. |
| `notificaciones-service` | `ConsumidorEventos` (Observer), `NotificacionService` (a quién avisar, incluida la versión mejorada), proyecciones `PreguntaConocida` y `RevisorAsignado`, canal **`CanalConReintentos`** (Decorator) sobre `CanalCorreoSimulado`. |
| `auditoria-service` | `ConsumidorEventos` (lee el mensaje crudo de los 7 tópicos), `DescriptorEventos` (traduce cada evento a una entrada legible), `RegistroAuditoria` (inmutable), consultas por pregunta, usuario y tipo. |

### 5.7 Nivel 4 — Código: zoom al componente *Versión mejorada* (HU-6)

Como pidió el profesor, el nivel 4 no muestra todas las clases del sistema: hace zoom a **un solo
componente** del nivel 3, el caso de uso *Crear versión mejorada* de `preguntas-service`, y muestra
las clases que lo implementan y cómo colaboran.

```mermaid
classDiagram
    direction LR
    class PreguntaController {
        +crearVersion(id, VersionMejoradaRequest) PreguntaResponse
        +versiones(id) List~PreguntaResponse~
    }
    class CrearVersionMejoradaCasoUso {
        <<interface · puerto de entrada>>
        +crearVersionMejorada(id, FuenteDatosPregunta, usuarioId, enviarARevision) Pregunta
    }
    class CrearVersionMejoradaServicio {
        -RepositorioPreguntas repositorio
        -FabricaPreguntas fabrica
        -PublicadorEventos eventos
        -UnidadDeTrabajo transaccion
        +crearVersionMejorada(...) Pregunta
    }
    class Pregunta {
        <<raíz del agregado>>
        -int version
        -Long versionAnteriorId
        -CodigoEstado estado
        +crearVersionMejorada(usuarioId, Pregunta contenido) Pregunta
        ~clonar() Pregunta
        +enviarARevision(usuarioId)
        +archivar(usuarioId)
        +extraerEventos() List~EventoDominio~
    }
    class FabricaPreguntas {
        +crear(FuenteDatosPregunta, autorId) Pregunta
    }
    class RepositorioPreguntas {
        <<interface · puerto de salida>>
        +guardar(Pregunta) Pregunta
        +buscarPorId(id) Optional~Pregunta~
        +buscarVersionSiguiente(id) Optional~Pregunta~
    }
    class PublicadorEventos {
        <<interface · puerto de salida>>
        +publicar(EventoDominio)
    }
    class UnidadDeTrabajo {
        <<interface · puerto de salida>>
        +ejecutar(Supplier~T~) T
    }
    class PreguntaVersionada {
        <<evento de dominio>>
        preguntaId, versionAnteriorId, autorId, version
    }
    class RepositorioPreguntasJpa {
        <<adaptador de salida>>
    }
    class PublicadorEventosSpring {
        <<adaptador de salida>>
    }

    PreguntaController --> CrearVersionMejoradaCasoUso : usa
    CrearVersionMejoradaServicio ..|> CrearVersionMejoradaCasoUso
    CrearVersionMejoradaServicio --> FabricaPreguntas : valida el contenido corregido
    CrearVersionMejoradaServicio --> Pregunta : crearVersionMejorada()
    CrearVersionMejoradaServicio --> RepositorioPreguntas
    CrearVersionMejoradaServicio --> PublicadorEventos
    CrearVersionMejoradaServicio --> UnidadDeTrabajo
    Pregunta ..> Pregunta : clonar() — Prototype
    CrearVersionMejoradaServicio ..> PreguntaVersionada : publica
    RepositorioPreguntasJpa ..|> RepositorioPreguntas
    PublicadorEventosSpring ..|> PublicadorEventos
```

**Cómo funciona:** el servicio de aplicación abre una transacción por el puerto `UnidadDeTrabajo`,
carga la pregunta rechazada, valida el contenido corregido con la fábrica (Factory Method + Chain of
Responsibility) y le pide al agregado la versión mejorada. El agregado verifica sus invariantes (solo
el autor y solo desde Rechazada), se **clona** como versión `n+1` enlazada a la anterior (Prototype) y
se archiva a sí mismo. El servicio guarda las dos versiones y publica `PreguntaCambioDeEstado`,
`PreguntaVersionada` y, si se pidió, `PreguntaEnviadaARevision`. Los eventos salen al bus **después
del commit**.

### 5.8 Flujo de la HU-6 entre servicios

```mermaid
sequenceDiagram
    actor A as Autor
    participant G as api-gateway (fachada)
    participant P as preguntas-service
    participant R as revision-service
    participant B as event-bus
    participant N as notificaciones-service
    participant AU as auditoria-service
    A->>G: GET /api/fachada/preguntas/1/historial
    G->>P: GET /preguntas/1/versiones
    G->>R: GET /revisiones/pregunta/{id}/historial (por versión)
    G-->>A: versiones + revisiones + observaciones + nombres
    A->>G: POST /api/preguntas/1/versiones {contenido, enviarARevision: true}
    G->>P: (mismo JWT)
    P->>P: v1 → Archivada · v2 (Prototype) → Pendiente de revisión
    P-->>A: 201 v2
    P-)B: PreguntaCambioDeEstado, PreguntaVersionada, PreguntaEnviadaARevision
    B-)N: avisa a revisores de v1, administrador y autor
    B-)AU: registra la traza
```

---

## 6. Contextos delimitados (actualizado: Auditoría separada)

```mermaid
flowchart LR
    subgraph IDENT["Identidad<br/>(Keycloak + usuarios-service)"]
        I1[Cuenta y credenciales — Keycloak]
        I2[Perfil y rol — usuarios-service]
    end
    subgraph AUT["Autoría<br/>(preguntas-service, hexagonal + DDD)"]
        A1[Pregunta + versiones]
        A2[Ciclo de vida — State]
        A3[Validación estructural]
    end
    subgraph REV["Revisión por pares<br/>(revision-service)"]
        R1[Revisión, dictamen, observaciones]
        R2[Progreso y dictamen final]
    end
    subgraph NOT["Notificaciones<br/>(notificaciones-service)"]
        N1[Notificación]
        N2[Proyecciones: autor y revisores por pregunta]
    end
    subgraph AUD["Auditoría<br/>(auditoria-service)"]
        D1[Registro de auditoría inmutable]
    end
    AUT -- "PreguntaCreada · Editada · EnviadaARevision<br/>CambioDeEstado · Versionada" --> NOT & AUD
    REV -- "RevisoresAsignados · PreguntaEvaluada" --> AUT & NOT & AUD
    IDENT -. "usuario_id en el JWT" .-> AUT & REV & NOT & AUD
```

| Contexto | Responsabilidad | Lenguaje ubicuo |
|---|---|---|
| Identidad | Autenticar (Keycloak), perfiles y roles (usuarios-service). | Cuenta, rol, token, perfil, `usuario_id` |
| Autoría | Crear, validar, versionar y llevar el ciclo de vida de las preguntas. | Pregunta, versión, borrador, rechazada, versión mejorada |
| Revisión por pares | Asignar revisores, registrar dictámenes y observaciones, decidir el dictamen final. | Revisión, revisor, dictamen, observación, progreso |
| Notificaciones | Avisar a los implicados de lo que pasa en los demás contextos. | Notificación, destinatario, bandeja |
| **Auditoría** (nuevo) | Guardar la traza de qué pasó, a qué pregunta, quién y cuándo (RF-29, RF-30, RNF-09). | Registro, evento, responsable, sistema |

El contrato de eventos completo está en [EVENTOS.md](EVENTOS.md).

---

## 7. Evidencia de la dockerización con Docker Compose y volúmenes

**Archivos:** un `Dockerfile` multi-stage por componente (compila con Maven dentro del contenedor y la
imagen final solo tiene el JRE y el `.jar`, con usuario sin privilegios y *healthcheck*), y
`docker-compose.yml` en la raíz. Detalle en [DESPLIEGUE.md](DESPLIEGUE.md).

| Contenedor | Imagen | Puerto | Volumen |
|---|---|---|---|
| `keycloak` + `keycloak-db` | `quay.io/keycloak/keycloak:26.0.7`, `postgres:16.4-alpine` | 8180 | `keycloak-datos` |
| `event-bus` | `banco-preguntas/event-bus:0.3.0` | 61616 | `bus-datos` (journal de Artemis) |
| `usuarios-service` + `usuarios-db` | propia + Postgres | 8081 | `usuarios-datos` |
| `preguntas-service` + `preguntas-db` | propia + Postgres | 8082 | `preguntas-datos` |
| `revision-service` + `revision-db` | propia + Postgres | 8083 | `revision-datos` |
| `notificaciones-service` + `notificaciones-db` | propia + Postgres | 8085 | `notificaciones-datos` |
| `auditoria-service` + `auditoria-db` | propia + Postgres | 8086 | `auditoria-datos` |
| `api-gateway` | propia | 8080 | — |
| `frontend-web` | propia | 3000 | — |

```powershell
docker compose up -d --build      # construye y arranca los 15 contenedores
docker compose ps                 # todos deben quedar "healthy"
docker volume ls                  # los 7 volúmenes banco-preguntas_*
python pruebas-e2e/e2e.py --keycloak   # recorre el flujo completo con tokens reales de Keycloak
docker compose down               # al volver a subir, los datos siguen ahí (volúmenes)
```

> **Pantallazos:** insertar aquí la salida de `docker compose ps` (todos *healthy*), `docker volume ls`
> y la prueba de persistencia (crear una pregunta, `docker compose down`, `docker compose up -d`, la
> pregunta sigue).

---

## 8. Patrones de diseño implementados

| # | Patrón | Tipo | Dónde | Contexto del problema |
|---|---|---|---|---|
| 1 | **Builder** | Creacional | `Pregunta.Builder` | La pregunta tiene 13 datos; se arma paso a paso y tiene dos finales: `build()` (nueva, en Borrador) y `reconstituir()` (desde la base de datos). |
| 2 | **Factory Method** | Creacional | `CreadorPregunta` → `CreadorPreguntaSeleccionMultiple`, `FabricaPreguntas` | Cada tipo de pregunta decide cómo construirse; agregar un tipo es agregar un creador (RNF-13). |
| 3 | **Prototype** *(corte 3)* | Creacional | `Pregunta.clonar()` usado por `crearVersionMejorada` | La versión mejorada (HU-6) nace como copia de la rechazada y luego recibe el contenido corregido, sin repetir la construcción. |
| 4 | **Adapter** | Estructural | `PreguntaRequestAdapter` → `FuenteDatosPregunta` | El DTO REST plano se adapta a la interfaz que espera el dominio. |
| 5 | **Facade** | Estructural | `BancoPreguntasFacade` (gateway) | Operaciones que combinan 3 servicios (bandeja del revisor, historial de todas las versiones, asignación validada) en una sola llamada. |
| 6 | **Decorator** *(corte 3)* | Estructural | `CanalConReintentos` sobre `CanalCorreoSimulado` | Agrega reintentos al canal de notificación sin modificarlo; los decoradores se pueden apilar. |
| 7 | **State** | Comportamiento | `EstadoPregunta` y 7 estados | Cada estado decide qué transiciones permite (RF-14, RF-15). |
| 8 | **Strategy** | Comportamiento | `EstrategiaFiltro` y 6 filtros | Filtros intercambiables que se combinan en una consulta SQL paginada. |
| 9 | **Observer** | Comportamiento | Eventos de dominio + bus + `@JmsListener` | Los servicios reaccionan a lo que pasa en otros sin conocerse. |
| 10 | **Chain of Responsibility** *(corte 3)* | Comportamiento | `ReglaValidacion` y 6 reglas en `ValidadorEstructural` | Cada regla de la validación estructural (RF-08 a RF-13) es un eslabón; un criterio nuevo es un eslabón más. |
| 11 | **Template Method** | Comportamiento | `CreadorPregunta.crear()` | Algoritmo fijo (construir → validar → entregar) con el paso `construir()` que define cada subclase. |

**Patrones de arquitectura:** microservicios, arquitectura orientada a eventos, API Gateway, base de
datos por servicio, **arquitectura hexagonal (puertos y adaptadores)**, **DDD** (agregado, objetos de
valor, eventos de dominio, contextos delimitados), token relay.

**Principios SOLID visibles:** *S* — un servicio de aplicación por caso de uso; *O* — reglas de
validación, filtros, creadores y canales se agregan sin modificar lo existente; *L* — cualquier
adaptador de `RepositorioPreguntas` sustituye al JPA (lo prueban los adaptadores en memoria); *I* —
puertos de entrada pequeños, uno por caso de uso; *D* — el dominio define los puertos y la
infraestructura los implementa.

---

## 9. Pruebas automatizadas

| Servicio | Pruebas | Qué cubren |
|---|---|---|
| `preguntas-service` | 127 | Dominio completo (agregado, estados, versión mejorada, objetos de valor, cadena de validación), casos de uso con adaptadores en memoria, adaptador JPA contra H2, seguridad REST (401/403, identidad del token). |
| `revision-service` | 46 | Dominio (`Revision`, `EstadoRevision`, `ProgresoRevision`), servicios, seguridad e historial. |
| `usuarios-service` | 23 | Dominio, servicio, adaptador de Keycloak contra un servidor simulado, seguridad. |
| `notificaciones-service` | 18 | Reglas de a quién avisar (incluida la HU-6), Decorator, seguridad de la bandeja. |
| `auditoria-service` | 17 | Registro inmutable, traducción de cada evento, consultas, consumidor, seguridad. |
| `api-gateway` | 15 | Fachada (incluido el historial), token relay, reglas de seguridad y CORS. |
| **Total** | **246** | `.\mvnw.cmd -f pom-microservicios.xml test` |

Además, `pruebas-e2e/e2e.py` recorre el sistema completo por el gateway (41 verificaciones:
seguridad, HU-1 a HU-6, corrección del estado Aprobada con dos revisores, notificaciones y auditoría).

---

## 10. Interfaz (capturas)

| Historial de revisiones (HU-6) | Versión mejorada (HU-6) |
|---|---|
| ![Historial](img/ui-historial-revisiones.jpg) | ![Versión mejorada](img/ui-version-mejorada.jpg) |
| **Revisor: su dictamen y el estado real de la pregunta** | **Corrección del corte 2: "la pregunta quedó Aprobada"** |
| ![Revisor](img/ui-revisor-dictamen-y-estado.jpg) | ![Revisión completa](img/ui-revisor-revision-completa.jpg) |
| **Traza de auditoría** | |
| ![Auditoría](img/ui-traza-auditoria.jpg) | |

---

## 11. Enlaces

| Recurso | URL |
|---|---|
| Repositorio de GitHub | https://github.com/MiguelMeza17/Banco-de-Preguntas |
| Documentación del corte 2 | `docs/corte2/` |
| Despliegue con Docker | [`docs/corte3/DESPLIEGUE.md`](DESPLIEGUE.md) |
| Seguridad y Postman | [`docs/corte3/SEGURIDAD.md`](SEGURIDAD.md), `postman/` |
| Guion de la sustentación | [`docs/corte3/GUION-SUSTENTACION.md`](GUION-SUSTENTACION.md) |
