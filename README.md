# Banco de Preguntas Saber Pro

Plataforma web para **crear, validar, revisar por pares, versionar y publicar** preguntas de
selección múltiple con única respuesta para la preparación de las pruebas Saber Pro.

Proyecto de curso de **Ingeniería de Software II** — Universidad del Cauca, Facultad de Ingeniería
Electrónica y Telecomunicaciones, Programa de Ingeniería de Sistemas, 2026.2.

**Equipo:** Duvan Alexis Hoyos · Juan José Hurtado · Santiago Vidal Martínez · Miguel Ángel Meza López

![Java 21](https://img.shields.io/badge/Java-21-blue) ![Spring Boot 3.3](https://img.shields.io/badge/Spring%20Boot-3.3-green)
![Keycloak 26](https://img.shields.io/badge/Keycloak-26-orange) ![Docker Compose](https://img.shields.io/badge/Docker-Compose-2496ED)
![Pruebas](https://img.shields.io/badge/pruebas-246%20unitarias%20%2B%2041%20e2e-brightgreen)

---

## Qué hace

| Rol | Puede |
|---|---|
| **Autor** | Crear preguntas con validación estructural automática (contexto, una sola pregunta directa, 4 opciones, sin "todas/ninguna de las anteriores"...), enviarlas a revisión, ver el **historial de revisiones con las observaciones** y sacar una **versión mejorada** de una pregunta rechazada. |
| **Administrador** | Registrar usuarios y roles, asignar de 1 a 3 revisores, publicar o archivar preguntas y consultar la **auditoría** completa. |
| **Revisor** | Ver sus preguntas asignadas, evaluarlas (aprobar / rechazar con observaciones) y ver de inmediato el dictamen final. |
| **Docente / Estudiante** | Consultar el banco publicado con filtros y paginación. |

Cada acción importante genera notificaciones para los implicados y queda en una traza de auditoría
inmutable. Ninguna pregunta se borra: se archiva o se versiona.

## Arquitectura

Microservicios orientados a eventos, cada uno con su base de datos, detrás de un API Gateway, con
autenticación OpenID Connect en Keycloak y tokens JWT validados en el gateway y en cada servicio.
`preguntas-service` (el contexto con más reglas de negocio) aplica **arquitectura hexagonal + DDD**.

```mermaid
flowchart LR
    nav["Navegador"] -->|login PKCE| kc["Keycloak"]
    nav --> front["frontend-web :3000"]
    nav -->|Bearer JWT| gw["api-gateway :8080<br/>JWT · rutas · fachada"]
    gw --> us["usuarios :8081"] & ps["preguntas :8082<br/>hexagonal + DDD"] & rs["revisión :8083"] & ns["notificaciones :8085"] & as["auditoría :8086"]
    us -->|API admin| kc
    ps & rs -->|eventos| bus[("event-bus<br/>Artemis")]
    bus --> ps & ns & as
```

| Componente | Responsabilidad |
|---|---|
| `frontend-web` | Cliente web (HTML + JavaScript sin frameworks), login OIDC con PKCE. |
| `api-gateway` | Punto de entrada, validación del JWT, reglas por rol, fachada que combina servicios, token relay. |
| `usuarios-service` | Perfiles y roles; crea y sincroniza las cuentas en Keycloak. |
| `preguntas-service` | Autoría: creación, validación (Chain of Responsibility), ciclo de vida (State), consultas (Strategy) y versiones mejoradas (Prototype). Hexagonal + DDD. |
| `revision-service` | Asignación de revisores, dictámenes, observaciones, progreso e historial. |
| `notificaciones-service` | Avisos a autores, revisores y administradores a partir de los eventos (canal con reintentos, Decorator). |
| `auditoria-service` | Traza de quién hizo qué y cuándo sobre cada pregunta (RF-29, RF-30, RNF-09). |
| `event-bus` | ActiveMQ Artemis con suscripciones durables compartidas. |

**Patrones GoF:** Builder, Factory Method, Prototype, Adapter, Facade, Decorator, State, Strategy,
Observer, Chain of Responsibility y Template Method. Detalle en el
[documento de arquitectura](docs/corte3/DOCUMENTO-ARQUITECTURA.md).

## Tecnologías

Java 21 · Spring Boot 3.3 (Web, Data JPA, Security / OAuth2 Resource Server, JMS) · Spring Cloud
Gateway · Keycloak 26 · ActiveMQ Artemis · PostgreSQL 16 (H2 para desarrollo) · springdoc OpenAPI ·
JUnit 5, Mockito, Spring Security Test · Docker y Docker Compose.

## Ejecutar

### Qué se necesita

El sistema son 14 piezas corriendo a la vez: 5 microservicios, el API Gateway, el frontend, el bus
de eventos, Keycloak y sus bases de datos. Antes de ejecutarlo hay que tener:

| Requisito | Para qué | Con Docker | Sin Docker |
|---|---|---|---|
| **Docker + Docker Compose** (Docker Desktop, o Docker dentro de WSL) | Contenedores | Obligatorio | Solo para Keycloak (opcional, ver abajo) |
| **Java 21 o superior** (JDK) | Compilar y correr los servicios | No | Obligatorio |
| **Maven** | Compilar | No | No hace falta instalarlo: viene `mvnw.cmd` |
| **Keycloak 26** | Inicio de sesión (JWT) | Lo levanta Docker | En Docker o con la distribución para Windows |
| **Internet la primera vez** | Descargar dependencias e imágenes | Sí | Sí |
| **RAM libre** | | ~4–5 GB | ~3–4 GB |
| **Disco libre** | | ~5 GB (imágenes) | ~1 GB (dependencias Maven) + ~200 MB si Keycloak va sin Docker |
| **Python 3** | Solo para las pruebas e2e | Opcional | Opcional |

Puertos que deben estar libres: **3000** (frontend), **8080** (gateway), **8081–8083, 8085, 8086**
(servicios), **8070 y 61616** (bus de eventos) y **8180** (Keycloak). Si otro programa o contenedor
los usa, hay que detenerlo antes.

La primera ejecución tarda: Maven descarga dependencias y compila (varios minutos) y Docker descarga
las imágenes. Las siguientes veces arranca en 1–2 minutos.

### Con Docker (recomendado)

```powershell
docker compose up -d --build
docker compose ps        # esperar a que todo quede "healthy"
```

Abrir http://localhost:3000 e iniciar sesión con un usuario de demostración (contraseña `Demo#2026`):
`admin`, `autor`, `revisor1`, `revisor2`. Consola de Keycloak: http://localhost:8180 (`admin` / `admin`).
Detalle, volúmenes y evidencia de persistencia en [docs/corte3/DESPLIEGUE.md](docs/corte3/DESPLIEGUE.md).

### Sin Docker para los servicios

Desde la carpeta del proyecto, en PowerShell:

```powershell
.\iniciar.cmd        # compila y arranca los 8 componentes y abre http://localhost:3000
.\detener.cmd        # detiene los servicios
```

`iniciar.cmd` llama a `iniciar.ps1` sin problemas de permisos de PowerShell. Opciones:

| Opción | Qué hace |
|---|---|
| `-SinCompilar` | Arranca con los `.jar` ya compilados (mucho más rápido después de la primera vez) |
| `-ConPruebas` | Compila ejecutando todas las pruebas |
| `-SinNavegador` | No abre el navegador al terminar |
| `-SinKeycloak` | No verifica Keycloak (solo para pruebas con `pruebas-e2e\EmisorTokens.java`) |

Mientras compila no muestra nada más que *"Compilando los microservicios..."*: es normal, no hay que
cerrar la terminal. Al final aparece **"Sistema listo"**. Los servicios quedan corriendo en segundo
plano aunque se cierre la terminal; se detienen con `.\detener.cmd`. Los registros quedan en `logs\`.

**Keycloak** debe estar arriba en `http://localhost:8180`. El script lo arranca solo con
`docker compose up -d keycloak` usando Docker de Windows o, si no hay, el Docker instalado dentro de
WSL. Si no hay Docker, se usa la distribución de Keycloak 26 para Windows (requiere Java 21+):

```powershell
# en la carpeta donde se descomprimió Keycloak 26, copiando antes
# keycloak\realm-banco-preguntas.json en su carpeta data\import
bin\kc.bat start-dev --http-port 8180 --import-realm
```

Para detener Keycloak en Docker: `docker compose stop keycloak keycloak-db` (en WSL, anteponer
`wsl`).

### Problemas comunes

| Mensaje | Solución |
|---|---|
| *Keycloak no esta disponible en http://localhost:8180* | Arrancar Keycloak (ver arriba), esperar a que cargue la página y volver a ejecutar `.\iniciar.cmd -SinCompilar`. |
| *Hay puertos ocupados por otros programas* | Cerrar el programa que muestra. Si es un contenedor de Docker: `docker ps` y `docker stop <nombre>`. |
| *&lt;servicio&gt; no arranco* | Revisar `logs\<servicio>.log` y `logs\<servicio>.err.log`. |
| Se cerró la terminal mientras compilaba | Volver a ejecutar `.\iniciar.cmd` (la compilación se cortó). |

## Pruebas

```powershell
.\mvnw.cmd -f pom-microservicios.xml test     # 246 pruebas unitarias y de integración
python pruebas-e2e\e2e.py --keycloak           # 41 verificaciones de punta a punta (con Docker)
```

## Documentación

- Corte 3: [Documento de arquitectura](docs/corte3/DOCUMENTO-ARQUITECTURA.md) ·
  [Seguridad (Keycloak/JWT)](docs/corte3/SEGURIDAD.md) · [Despliegue](docs/corte3/DESPLIEGUE.md) ·
  [Eventos](docs/corte3/EVENTOS.md) · [Guion de sustentación](docs/corte3/GUION-SUSTENTACION.md) ·
  [Colección de Postman](postman/BancoPreguntas-Corte3.postman_collection.json)
- Corte 2: [C4](docs/corte2/ARQUITECTURA-C4.md) · [Contextos delimitados](docs/corte2/CONTEXTOS-DELIMITADOS.md) ·
  [Escalabilidad](docs/corte2/ESCENARIO-ESCALABILIDAD.md) · [Eventos](docs/corte2/EVENTOS.md)
- Corte 1: [Documento de arquitectura](docs/ARQUITECTURA.md) y la sección siguiente.

---

# Corte 1 — Aplicación monolítica (referencia)

---

## 👥 Integrantes
Integrante 1: Duvan Alexis Hoyos.
Integrante 2: Juan José Hurtado.

---

## 📌 Descripción del Proyecto

Este proyecto implementa la aplicación de escritorio monolítica en Java Swing para la gestión de usuarios del sistema de evaluación Saber Pro, cumpliendo con los requerimientos expresados en la guía de laboratorio.

Permite el registro de usuarios con roles específicos, validación rigurosa de complejidad de contraseñas, almacenamiento cifrado seguro con **Argon2id**, persistencia en **SQLite** y un tablero o menú contextual con opciones diferenciadas por el rol del usuario autenticado.

---

## 📐 Cumplimiento de Principios SOLID

El diseño de la arquitectura sigue el ejemplo 5 de Inversión de Dependencias (DIP) visto en la teoría del curso:

1. **Single Responsibility Principle (SRP):**
   - `User`: Representa la entidad de dominio.
   - `PasswordValidator`: Responsable exclusivamente de validar las reglas de complejidad de la contraseña.
   - `PasswordHasher`: Responsable únicamente del hashing y verificación segura utilizando Argon2.
   - `SqliteUserRepository`: Encargado de la persistencia de datos en SQLite.
   - `UserService`: Gestiona la lógica de negocio del registro y autenticación.
   - `LoginFrame`, `RegisterFrame`, `DashboardFrame`: Encargados de la capa de presentación (GUI Swing).

2. **Open/Closed Principle (OCP):**
   - Las abstracciones `IUserRepository`, `IPasswordHasher` y `IPasswordValidator` permiten extender o cambiar la implementación (por ejemplo, cambiar a PostgreSQL, MariaDB o BCrypt) sin modificar el código fuente de `UserService`.

3. **Liskov Substitution Principle (LSP):**
   - `SqliteUserRepository` sustituye limpiamente a `IUserRepository` garantizando el contrato de la interfaz sin comportamiento inesperado.

4. **Interface Segregation Principle (ISP):**
   - Las interfaces son pequeñas y orientadas a propósitos específicos (`IUserRepository`, `IPasswordHasher`, `IPasswordValidator`).

5. **Dependency Inversion Principle (DIP):**
   - El módulo de alto nivel (`UserService`) depende únicamente de interfaces/abstracciones y no de clases concretas de infraestructura. Las dependencias se inyectan a través de su constructor en `Main.java`.

---

## 🔑 Requisitos de Seguridad y Contraseñas

Durante el registro de un usuario, se solicitan los siguientes datos:
- **Nombre de usuario (Login)**
- **Nombre completo**
- **Rol del usuario:** Administrador, Autor de preguntas, Revisor, Docente, Estudiante.
- **Estado del usuario:** Activo / Inactivo.
- **Contraseña:** Debe cumplir con:
  - Mínimo 6 caracteres.
  - Al menos una letra mayúscula.
  - Al menos un dígito.
  - Al menos un carácter especial (ej. `@`, `#`, `$`, `!`, `%`, `*`).
- **Almacenamiento cifrado:** La contraseña nunca se guarda en texto plano; se utiliza **Argon2id** (`argon2-jvm`).

---

## 🛠️ Tecnologías Utilizadas

- **Lenguaje:** Java 17+
- **GUI:** Java Swing
- **Gestor de Dependencias:** Apache Maven
- **Base de Datos:** SQLite (JDBC `sqlite-jdbc`)
- **Seguridad:** Argon2id (`argon2-jvm`)
- **Pruebas Unitarias:** JUnit 5 (Jupiter)

---

## 🚀 Compilación y Ejecución

### 1. Clonar el repositorio
```bash
git clone https://github.com/DuvanDT/LISWII_T04_G06
cd LISWII_T4_G06
```

### 2. Compilar el proyecto
```bash
mvn compile
```

### 3. Ejecutar las Pruebas Unitarias Automatizadas (JUnit 5)
```bash
mvn test
```

### 4. Ejecutar la Aplicación
```bash
mvn exec:java
```

---

## 👥 Usuarios de Prueba Sembrados Inicialmente

Si la base de datos `users.db` está vacía, la aplicación sembrará automáticamente los siguientes usuarios de prueba:

| Login | Contraseña | Rol | Estado |
|---|---|---|---|
| `admin` | `Admin123!` | Administrador | Activo |
| `autor1` | `Autor123!` | Autor de preguntas | Activo |
| `revisor1` | `Revis123!` | Revisor | Activo |
| `docente1` | `Docen123!` | Docente | Activo |
| `estudiante1` | `Estud123!` | Estudiante | Activo |

---

## 🧭 Vista del tablero por rol

El tablero muestra opciones distintas según el rol autenticado:
- Administrador → Banco de preguntas + Asignar revisores.
- Autor de preguntas → Banco de preguntas + Mis preguntas.
- Revisor → Banco de preguntas.
- Docente → mensaje informativo (reportes/seguimiento pendiente).
- Estudiante → mensaje informativo (simulacros pendiente).
