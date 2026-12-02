// Direcciones que usa el navegador. Son las mismas al correr local o con Docker Compose, porque
// el gateway y Keycloak se publican en esos puertos de localhost.
window.CONFIG = {
  API: 'http://localhost:8080/api',
  TAMANO_PAGINA: 8,
  KEYCLOAK: {
    url: 'http://localhost:8180',
    realm: 'banco-preguntas',
    clientId: 'banco-frontend'
  }
};
