# Prueba de punta a punta (corte 3)

`e2e.py` recorre el sistema completo por el API Gateway: seguridad JWT (401/403), HU-1 a HU-6, la
corrección del estado *Aprobada* con dos revisores, notificaciones y auditoría (41 verificaciones).
Solo usa la biblioteca estándar de Python 3.

## Con Docker Compose (tokens reales de Keycloak)

```powershell
docker compose up -d --build
python pruebas-e2e/e2e.py --keycloak
```

## Sin Keycloak (solo para pruebas locales)

`EmisorTokens.java` genera una llave RSA, escribe su JWKS en
`<carpeta>/kc/realms/banco-preguntas/protocol/openid-connect/certs` y firma tokens con los mismos
claims que pone Keycloak (`realm_access.roles`, `usuario_id`). Sirviendo esa carpeta en el puerto 8180,
los servicios validan las firmas igual que con Keycloak.

```powershell
$nimbus = (Get-ChildItem $env:USERPROFILE\.m2\repository\com\nimbusds\nimbus-jose-jwt -Recurse -Filter *.jar | Select-Object -Last 1).FullName
java -cp $nimbus pruebas-e2e\EmisorTokens.java C:\tmp\e2e
python -m http.server 8180 --bind 127.0.0.1 --directory C:\tmp\e2e\kc     # en otra terminal
$env:KEYCLOAK_ADMIN_HABILITADO = 'false'; .\iniciar.ps1 -SinKeycloak -SinNavegador
python pruebas-e2e\e2e.py C:\tmp\e2e
```

> El emisor de tokens es una herramienta de prueba: nunca se usa en producción.
