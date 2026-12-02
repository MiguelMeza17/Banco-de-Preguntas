# Guion de la sustentación presencial (corte 3)

**Formato:** 10 minutos de demostración "vendiendo" el producto a los clientes (los docentes) +
2 preguntas técnicas que contesta quien elijan los docentes (5 minutos). **Pesa el 50 % de la nota:**
todos deben poder explicar cualquier parte.

## Antes de entrar

- `docker compose up -d --build` al menos 10 minutos antes y `docker compose ps` todo *healthy*.
- Dejar abiertas cuatro ventanas (o perfiles del navegador) con `admin`, `autor`, `revisor1` y `revisor2`.
- Tener a mano: Swagger (8082), la consola de Keycloak (8180), el tablero del Sprint 3 en Jira y el
  repositorio en GitHub.
- Ensayar con cronómetro.

## Demostración (10 minutos)

| Min | Quién | Qué se muestra | Mensaje para el cliente |
|---|---|---|---|
| 0:00 | Juan José | El problema y el producto en una frase; arquitectura de contenedores (C4 nivel 2). | "Un banco de preguntas con calidad garantizada por revisión por pares, listo para crecer." |
| 1:00 | Santiago | Inicio de sesión en Keycloak; un autor intenta asignar revisores → 403. Mostrar el token en jwt.io (roles, `usuario_id`). | Seguridad: nadie hace lo que su rol no permite, ni siquiera llamando la API a mano. |
| 2:30 | Miguel | Autor crea una pregunta con "Todas las anteriores" → la validación la rechaza; la corrige y la envía a revisión. | Calidad automática (RF-08 a RF-13). |
| 3:30 | Miguel | Administrador asigna dos revisores; revisor1 rechaza con observaciones; el sistema avisa al autor. | Revisión por pares trazable. |
| 4:30 | Miguel | **HU-6:** el autor abre el *Historial*, lee las observaciones y crea la versión mejorada; v1 queda archivada; revisor1 recibe el aviso. | Mejora continua sin perder la historia (RNF-16). |
| 6:00 | Duvan | Los dos revisores aprueban → "Revisión completa: la pregunta quedó Aprobada" (corrección del corte 2). Administrador publica. | Lo que el profesor observó en el corte 2 ya está resuelto. |
| 7:00 | Duvan | Código de `preguntas-service`: paquetes `dominio / aplicacion / infraestructura`; el dominio no importa Spring; prueba de casos de uso con repositorio en memoria. | Modificabilidad: se puede cambiar la base de datos o agregar criterios sin tocar el núcleo. |
| 8:00 | Juan José | `docker compose ps`, `docker volume ls`; detener y volver a subir: los datos siguen. Traza de auditoría. | Despliegue reproducible, escalable y auditable. |
| 9:00 | Todos | Pruebas: `mvnw -f pom-microservicios.xml test` (246) y `pruebas-e2e/e2e.py` (41 verificaciones). Cierre. | Calidad comprobada. |

## Preguntas técnicas probables (y respuesta corta)

1. **¿Por qué el JWT se valida en el gateway y otra vez en cada servicio?** Defensa en profundidad: si
   alguien llega directo a un servicio, igual necesita un token válido con el rol correcto. Validar es
   barato porque se hace localmente con las llaves públicas de Keycloak (en caché), sin llamarlo.
2. **¿Cómo sabe preguntas-service quién es el autor?** Del claim `usuario_id` del token, que pone un
   mapper de Keycloak a partir del atributo de la cuenta; `usuarios-service` lo asigna al crearla. El
   cuerpo de la petición no se usa para la identidad.
3. **¿Qué es PKCE y por qué?** El frontend es un cliente público (no puede guardar un secreto). PKCE
   liga el código de autorización a un verificador aleatorio que solo conoce el navegador que inició
   el login, así un código robado no sirve.
4. **¿Qué hace hexagonal la arquitectura de preguntas-service?** El dominio define puertos
   (`RepositorioPreguntas`, `PublicadorEventos`, `UnidadDeTrabajo`); los casos de uso son puertos de
   entrada; REST, JMS y JPA son adaptadores. Las dependencias apuntan al dominio. Prueba: el dominio no
   importa Spring y los casos de uso se prueban con adaptadores en memoria.
5. **¿Qué elementos de DDD usan?** Agregado `Pregunta` con invariantes (solo el autor edita, solo
   desde Rechazada se versiona), objetos de valor (`Opciones`, `Clasificacion`, `Dictamen`), eventos de
   dominio (`PreguntaCambioDeEstado` los registra el agregado), contextos delimitados con lenguaje ubicuo.
6. **¿Por qué la entidad JPA es distinta del agregado?** Para que el dominio no dependa del ORM; el
   mapeador traduce. Cambiar de base de datos o de tecnología de persistencia no toca el dominio.
7. **¿Dónde está Prototype / Chain of Responsibility / Decorator?** `Pregunta.clonar()` en la versión
   mejorada; `ReglaValidacion` y sus 6 reglas; `CanalConReintentos` envolviendo el canal de correo.
8. **¿Qué pasa si notificaciones-service se cae?** Los eventos esperan en el bus (suscripción durable,
   journal persistente en un volumen) y se entregan al volver.
9. **¿Por qué la pregunta se quedaba "En revisión" en el corte 2?** El estado lo cambia un evento
   asíncrono y el frontend recargaba antes; además, con varios revisores se espera al último. Ahora la
   respuesta de evaluar trae el progreso y el dictamen final.
10. **¿Cómo escalan?** Servicios sin estado, base de datos por servicio, réplicas que comparten la
    suscripción del bus, consumidores idempotentes y paginación en la base de datos.
11. **¿Por qué auditoría es un servicio aparte?** Es otro contexto (otro lenguaje y otro ciclo de
    vida); necesita escuchar a todos los contextos y su traza debe ser inmutable e independiente de
    quien la produce.
12. **¿Qué guarda cada volumen?** Ver la tabla de `DESPLIEGUE.md`; si se borra un contenedor los datos
    siguen; solo `docker compose down -v` los borra.
