# Despliegue — Docker Compose (corte 3)

## Requisitos

- Docker Desktop (o Docker Engine) con Docker Compose v2.
- Puertos libres: 3000, 8080–8083, 8085, 8086, 8180 y 61616.
- La primera construcción descarga las imágenes base y las dependencias de Maven (unos minutos).

## Levantar todo

```powershell
docker compose up -d --build
docker compose ps          # esperar a que todos digan "healthy" (Keycloak tarda ~1 minuto)
```

| URL | Qué es |
|---|---|
| http://localhost:3000 | Frontend web (inicia sesión con Keycloak) |
| http://localhost:8080/api | API Gateway |
| http://localhost:8180 | Keycloak (consola: `admin` / `admin`) |
| http://localhost:8082/swagger-ui.html | Swagger de preguntas-service (también 8081, 8083, 8085, 8086) |

## Imágenes

Cada componente tiene un `Dockerfile` **multi-stage**:

1. `maven:3.9.9-eclipse-temurin-21`: copia primero el `pom.xml` y descarga dependencias (capa que se
   reutiliza mientras el pom no cambie), luego compila el `.jar`.
2. `eclipse-temurin:21-jre-alpine`: solo el JRE y el `.jar`, usuario `banco` sin privilegios,
   `HEALTHCHECK` contra `/actuator/health`.

## Volúmenes (persistencia)

| Volumen | Montado en | Contenido |
|---|---|---|
| `banco-preguntas_keycloak-datos` | `keycloak-db:/var/lib/postgresql/data` | Realm, usuarios y sesiones de Keycloak |
| `banco-preguntas_bus-datos` | `event-bus:/app/data` | Journal de Artemis (mensajes pendientes de entregar) |
| `banco-preguntas_usuarios-datos` | `usuarios-db:/var/lib/postgresql/data` | Perfiles |
| `banco-preguntas_preguntas-datos` | `preguntas-db:/var/lib/postgresql/data` | Preguntas y versiones |
| `banco-preguntas_revision-datos` | `revision-db:/var/lib/postgresql/data` | Revisiones |
| `banco-preguntas_notificaciones-datos` | `notificaciones-db:/var/lib/postgresql/data` | Notificaciones y proyecciones |
| `banco-preguntas_auditoria-datos` | `auditoria-db:/var/lib/postgresql/data` | Traza de auditoría |

### Evidencia de persistencia

```powershell
docker volume ls --filter name=banco-preguntas
python pruebas-e2e/e2e.py --keycloak      # crea preguntas, revisiones, notificaciones y auditoría
docker compose down                       # elimina los contenedores, NO los volúmenes
docker compose up -d
# las preguntas, revisiones y la traza siguen ahí:
#   frontend -> Mis preguntas, o GET http://localhost:8080/api/preguntas con un token
docker compose down -v                    # SOLO para empezar de cero: borra los volúmenes
```

## Configuración por variables de entorno

Los servicios leen la configuración del entorno (los `application.yml` traen valores para correr en
local): `SPRING_DATASOURCE_*`, `SPRING_ARTEMIS_BROKER_URL`, `KEYCLOAK_ISSUER_URI`,
`KEYCLOAK_JWK_SET_URI`, `SERVICIOS_*` (gateway) y `KEYCLOAK_URL` / `KEYCLOAK_ADMIN_CLIENT_SECRET`
(usuarios-service). Las claves de desarrollo se pueden cambiar copiando `.env.example` como `.env`.

**Emisor del token:** el navegador obtiene el token en `http://localhost:8180`, por eso ese es el
emisor (`iss`) que validan los servicios (`KEYCLOAK_ISSUER_URI`), mientras que las llaves públicas
se descargan por la red interna (`KEYCLOAK_JWK_SET_URI=http://keycloak:8080/...`). Keycloak se
configura con `KC_HOSTNAME=http://localhost:8180` y `KC_HOSTNAME_BACKCHANNEL_DYNAMIC=true`.

## Ejecutar sin Docker para los servicios

`.\iniciar.ps1` compila y arranca los 8 componentes como procesos Java (H2 en archivo). Keycloak sigue
siendo necesario: el script lo levanta con `docker compose up -d keycloak` si hay Docker, o se puede
usar la distribución de Keycloak 26 (`kc.bat start-dev --http-port 8180 --import-realm` con el realm
copiado en `data\import`). `.\detener.ps1` detiene todo.

> Si en su equipo quedaron datos H2 del corte 2 (`*/data/`), bórrelos antes del primer arranque: el
> perfil de usuario ya no guarda contraseña y los ids de los usuarios demo deben ser 1 a 4.
