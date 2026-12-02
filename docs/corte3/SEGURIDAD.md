# Seguridad — Keycloak + JWT (corte 3)

## Resumen

- **Keycloak 26** es el proveedor de identidad (OpenID Connect). El realm `banco-preguntas` se importa
  automáticamente desde [`keycloak/realm-banco-preguntas.json`](../../keycloak/realm-banco-preguntas.json).
- El **frontend** inicia sesión con *Authorization Code + PKCE* (`js/auth.js`, sin librerías) y envía
  `Authorization: Bearer <JWT>` en cada petición.
- El **API Gateway** y **cada microservicio** son *resource servers*: validan la firma RS256 con las
  llaves públicas del realm (JWKS), el emisor y la expiración. El gateway aplica reglas por ruta y
  reenvía el mismo token a los servicios (también desde la fachada: *token relay*).
- Cada servicio aplica `@PreAuthorize` y toma la identidad del claim **`usuario_id`**; los ids que
  lleguen en el cuerpo se ignoran.
- Las contraseñas solo las guarda Keycloak (hash seguro, RNF-08). Los inicios de sesión quedan como
  eventos de Keycloak y las acciones sobre preguntas en `auditoria-service` (RNF-09).

## Roles y permisos

| Operación | ADMINISTRADOR | AUTOR | REVISOR | DOCENTE / ESTUDIANTE |
|---|:-:|:-:|:-:|:-:|
| Registrar usuarios, activar/desactivar | ✔ | | | |
| Crear, editar, enviar a revisión, crear versión mejorada | | ✔ (solo las suyas) | | |
| Asignar revisores | ✔ | | | |
| Ver bandeja de revisiones, iniciar y evaluar | | | ✔ (solo las suyas) | |
| Publicar | ✔ | | | |
| Archivar | ✔ | ✔ (las suyas) | | |
| Consultar el banco | todas | todas | todas | solo publicadas |
| Historial de revisiones | ✔ | ✔ | ✔ | ✔ |
| Auditoría general / por pregunta | ✔ / ✔ | — / ✔ | | |

## Usuarios de demostración

| Usuario | Contraseña | Rol | `usuario_id` |
|---|---|---|---|
| `admin` | `Demo#2026` | ADMINISTRADOR | 1 |
| `autor` | `Demo#2026` | AUTOR | 2 |
| `revisor1` | `Demo#2026` | REVISOR | 3 |
| `revisor2` | `Demo#2026` | REVISOR | 4 |

Consola de administración de Keycloak: http://localhost:8180 (usuario `admin`, contraseña `admin` en
desarrollo; cámbiela con `KEYCLOAK_ADMIN_PASSWORD` en un archivo `.env`).

## Gestión de usuarios y roles por Postman

La colección [`postman/BancoPreguntas-Corte3.postman_collection.json`](../../postman/BancoPreguntas-Corte3.postman_collection.json)
trae las peticiones listas:

1. **Token del administrador** (`POST /realms/banco-preguntas/protocol/openid-connect/token`, grant
   `password` con el cliente `banco-frontend`). El script de la petición guarda el token en la
   variable `token`.
2. **Registrar usuario** (`POST /api/usuarios` con el token de administrador): crea el perfil en
   `usuarios-service` y la cuenta en Keycloak con su rol y su atributo `usuario_id`.
3. **Desactivar usuario** (`PATCH /api/usuarios/{id}/estado`): también deshabilita la cuenta en Keycloak.
4. Peticiones del flujo: crear pregunta, enviar a revisión, asignar, evaluar, historial, versión
   mejorada, auditoría.
5. **API de administración de Keycloak directa** (opcional): token de `admin-cli` en el realm
   `master` y `GET /admin/realms/banco-preguntas/users`.

> Si crea un usuario directamente en la consola de Keycloak, debe agregarle el atributo `usuario_id`
> con el id de su perfil en `usuarios-service`; por eso se recomienda registrar siempre por
> `POST /api/usuarios`.

## Pruebas de seguridad automatizadas

Cada servicio tiene una prueba `*SeguridadTest` (MockMvc o WebTestClient con JWT simulados) que
verifica 401 sin token, 403 con un rol sin permiso y que la identidad sale del token. La prueba de
punta a punta (`pruebas-e2e/e2e.py`) repite esas verificaciones contra el sistema corriendo.
