// Autenticacion con Keycloak mediante OpenID Connect: flujo Authorization Code con PKCE para un
// cliente publico (el navegador nunca ve ni guarda la contrasena; solo los tokens). Sin librerias.
const Auth = (() => {
  const kc = () => CONFIG.KEYCLOAK;
  const base = () => `${kc().url}/realms/${kc().realm}/protocol/openid-connect`;
  const redireccion = () => location.origin + location.pathname;
  const CLAVE = 'tokens';

  let tokens = JSON.parse(sessionStorage.getItem(CLAVE) || 'null');
  let renovando = null;

  const base64url = (bytes) => btoa(String.fromCharCode(...new Uint8Array(bytes)))
    .replace(/\+/g, '-').replace(/\//g, '_').replace(/=+$/, '');
  const aleatorio = (n = 32) => base64url(crypto.getRandomValues(new Uint8Array(n)));

  function decodificar(jwt) {
    const parte = jwt.split('.')[1].replace(/-/g, '+').replace(/_/g, '/');
    const json = decodeURIComponent(atob(parte).split('').map((c) => '%' + ('00' + c.charCodeAt(0).toString(16)).slice(-2)).join(''));
    return JSON.parse(json);
  }

  function guardar(respuesta) {
    const datos = decodificar(respuesta.access_token);
    tokens = {
      access: respuesta.access_token,
      refresh: respuesta.refresh_token,
      id: respuesta.id_token || (tokens && tokens.id),
      expira: datos.exp * 1000
    };
    sessionStorage.setItem(CLAVE, JSON.stringify(tokens));
  }

  async function pedirToken(parametros) {
    const r = await fetch(`${base()}/token`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
      body: new URLSearchParams({ client_id: kc().clientId, ...parametros })
    });
    if (!r.ok) throw new Error('Keycloak rechazó la solicitud de token (' + r.status + ').');
    guardar(await r.json());
  }

  /** Redirige a la pantalla de inicio de sesion de Keycloak. */
  async function iniciarSesion() {
    const verificador = aleatorio(48);
    const reto = base64url(await crypto.subtle.digest('SHA-256', new TextEncoder().encode(verificador)));
    const estado = aleatorio(16);
    sessionStorage.setItem('pkce', JSON.stringify({ verificador, estado }));
    location.assign(`${base()}/auth?` + new URLSearchParams({
      client_id: kc().clientId,
      redirect_uri: redireccion(),
      response_type: 'code',
      scope: 'openid profile email',
      code_challenge: reto,
      code_challenge_method: 'S256',
      state: estado
    }));
  }

  /** Si Keycloak acaba de redirigir con ?code=..., cambia el codigo por los tokens. */
  async function procesarRetorno() {
    const params = new URLSearchParams(location.search);
    if (!params.has('code')) return false;
    const pkce = JSON.parse(sessionStorage.getItem('pkce') || 'null');
    sessionStorage.removeItem('pkce');
    history.replaceState(null, '', redireccion());
    if (!pkce || pkce.estado !== params.get('state')) throw new Error('Respuesta de inicio de sesión no válida.');
    await pedirToken({
      grant_type: 'authorization_code',
      code: params.get('code'),
      redirect_uri: redireccion(),
      code_verifier: pkce.verificador
    });
    return true;
  }

  /** Token vigente; lo renueva con el refresh token si esta por vencer. */
  async function token() {
    if (!tokens) return null;
    if (Date.now() < tokens.expira - 30000) return tokens.access;
    if (!renovando) {
      renovando = pedirToken({ grant_type: 'refresh_token', refresh_token: tokens.refresh })
        .catch((e) => { cerrarLocal(); throw e; })
        .finally(() => { renovando = null; });
    }
    await renovando;
    return tokens.access;
  }

  function cerrarLocal() {
    tokens = null;
    sessionStorage.removeItem(CLAVE);
  }

  function cerrarSesion() {
    const id = tokens && tokens.id;
    cerrarLocal();
    sessionStorage.removeItem('usuario');
    location.assign(`${base()}/logout?` + new URLSearchParams({
      client_id: kc().clientId,
      post_logout_redirect_uri: redireccion(),
      ...(id ? { id_token_hint: id } : {})
    }));
  }

  /** Datos del token: roles de realm, usuario_id y nombre. */
  function datos() {
    if (!tokens) return null;
    const t = decodificar(tokens.access);
    return {
      usuarioId: t.usuario_id,
      login: t.preferred_username,
      nombre: t.name,
      roles: (t.realm_access && t.realm_access.roles) || []
    };
  }

  return { iniciarSesion, procesarRetorno, token, cerrarSesion, cerrarLocal, datos, autenticado: () => !!tokens };
})();
