// Cliente REST: todas las peticiones pasan por el API Gateway con el token JWT de Keycloak.
const Api = (() => {
  async function pedir(metodo, ruta, cuerpo, reintento = true) {
    let respuesta;
    const token = await Auth.token();
    const headers = {};
    if (cuerpo) headers['Content-Type'] = 'application/json';
    if (token) headers.Authorization = 'Bearer ' + token;
    try {
      respuesta = await fetch(CONFIG.API + ruta, {
        method: metodo,
        headers,
        body: cuerpo ? JSON.stringify(cuerpo) : undefined
      });
    } catch (e) {
      throw new Error('No hay conexión con el servidor. ¿Están corriendo el gateway y los servicios?');
    }
    if (respuesta.status === 401 && reintento) {
      Auth.cerrarLocal();
      Auth.iniciarSesion();
      throw new Error('La sesión expiró. Vuelva a iniciar sesión.');
    }
    const texto = await respuesta.text();
    const datos = texto ? JSON.parse(texto) : null;
    if (!respuesta.ok) {
      const mensaje = respuesta.status === 403
        ? 'No tiene permiso para esta acción.' + (datos && datos.detail ? ' ' + datos.detail : '')
        : (datos && (datos.detail || datos.message)) || `Error ${respuesta.status}`;
      const error = new Error(mensaje);
      error.errores = datos && datos.errores;
      error.estado = respuesta.status;
      throw error;
    }
    return datos;
  }

  const qs = (params) => {
    const p = new URLSearchParams();
    Object.entries(params).forEach(([k, v]) => { if (v !== undefined && v !== null && v !== '') p.append(k, v); });
    const s = p.toString();
    return s ? '?' + s : '';
  };

  return {
    // usuarios-service
    yo: () => pedir('GET', '/usuarios/yo'),
    usuarios: (rol) => pedir('GET', '/usuarios' + qs({ rol })),

    // preguntas-service
    preguntas: (filtros) => pedir('GET', '/preguntas' + qs(filtros)),
    pregunta: (id) => pedir('GET', `/preguntas/${id}`),
    crearPregunta: (datos) => pedir('POST', '/preguntas', datos),
    editarPregunta: (id, datos) => pedir('PUT', `/preguntas/${id}`, datos),
    cambiarEstado: (id, estado) => pedir('PATCH', `/preguntas/${id}/estado`, { estado }),
    crearVersion: (id, contenido, enviarARevision) =>
      pedir('POST', `/preguntas/${id}/versiones`, { contenido, enviarARevision }),

    // revision-service
    iniciarRevision: (id) => pedir('POST', `/revisiones/${id}/iniciar`),
    evaluar: (id, resultado, observaciones) => pedir('POST', `/revisiones/${id}/evaluar`, { resultado, observaciones }),

    // notificaciones-service (la bandeja es la del usuario del token)
    notificaciones: () => pedir('GET', '/notificaciones'),
    marcarLeida: (id) => pedir('PATCH', `/notificaciones/${id}/leida`),

    // auditoria-service
    auditoria: (filtros) => pedir('GET', '/auditoria' + qs(filtros)),
    trazaPregunta: (id) => pedir('GET', `/auditoria/preguntas/${id}`),

    // fachada del gateway (operaciones que combinan varios servicios)
    asignacionesRevisor: (revisorId) => pedir('GET', `/fachada/revisores/${revisorId}/asignaciones`),
    detallePregunta: (id) => pedir('GET', `/fachada/preguntas/${id}/detalle`),
    historial: (id) => pedir('GET', `/fachada/preguntas/${id}/historial`),
    asignarRevisores: (id, revisorIds) => pedir('POST', `/fachada/preguntas/${id}/revisores`, { revisorIds })
  };
})();
