"""
Prueba de punta a punta del corte 3 contra el API Gateway (http://localhost:8080).

  python pruebas-e2e/e2e.py --keycloak        pide los tokens a Keycloak (docker compose up -d --build)
  python pruebas-e2e/e2e.py <carpeta-tokens>  usa tokens ya generados (ver EmisorTokens.java)

Recorre: seguridad JWT (401/403), HU-1 a HU-6, correccion T11.1, notificaciones y auditoria.
"""
import json, sys, time, urllib.request, urllib.error, urllib.parse, os
GW = "http://localhost:8080/api"
USUARIOS = ["admin", "autor", "revisor1", "revisor2", "estudiante"]

def token_keycloak(usuario):
    datos = urllib.parse.urlencode({"grant_type": "password", "client_id": "banco-frontend",
                                    "username": usuario, "password": "Demo#2026", "scope": "openid"}).encode()
    req = urllib.request.Request("http://localhost:8180/realms/banco-preguntas/protocol/openid-connect/token", data=datos)
    try:
        with urllib.request.urlopen(req, timeout=15) as r:
            return json.loads(r.read())["access_token"]
    except urllib.error.HTTPError:
        return None

if len(sys.argv) > 1 and sys.argv[1] == "--keycloak":
    T = {u: token_keycloak(u) for u in USUARIOS}
else:
    D = sys.argv[1] if len(sys.argv) > 1 else "."
    T = {u: open(os.path.join(D, f"token-{u}.txt")).read().strip() for u in USUARIOS
         if os.path.exists(os.path.join(D, f"token-{u}.txt"))}
faltan = [u for u in ["admin", "autor", "revisor1", "revisor2"] if not T.get(u)]
if faltan:
    sys.exit("No hay token para: " + ", ".join(faltan))
ok = 0; fallas = []
def pedir(metodo, ruta, quien=None, cuerpo=None, origen=None):
    h = {"Content-Type": "application/json"}
    if quien: h["Authorization"] = "Bearer " + T[quien]
    if origen: h["Origin"] = origen
    req = urllib.request.Request(GW + ruta, method=metodo, headers=h, data=json.dumps(cuerpo).encode() if cuerpo is not None else None)
    try:
        with urllib.request.urlopen(req, timeout=15) as r:
            t = r.read().decode(); return r.status, (json.loads(t) if t else None), dict(r.headers)
    except urllib.error.HTTPError as e:
        t = e.read().decode(); 
        try: return e.code, json.loads(t) if t else None, dict(e.headers)
        except Exception: return e.code, t, dict(e.headers)
def check(nombre, cond, extra=""):
    global ok
    if cond: ok += 1; print("  OK ", nombre)
    else: fallas.append(nombre); print("  FALLA", nombre, extra)
def esperar_estado(pid, estado, quien="autor", seg=10):
    fin = time.time() + seg
    while time.time() < fin:
        s, p, _ = pedir("GET", f"/preguntas/{pid}", quien)
        if s == 200 and p["estado"] == estado: return True
        time.sleep(0.4)
    return False
pregunta = {"titulo":"Lectura de graficas E2E","contexto":"La grafica muestra la produccion de cafe del Cauca entre 2018 y 2023.",
  "enunciado":"Segun la grafica, ¿en que ano se produjo el mayor crecimiento?","opcionA":"2019","opcionB":"2020","opcionC":"2021","opcionD":"2022",
  "respuestaCorrecta":"C","justificacion":"Entre 2020 y 2021 la produccion paso de 40 a 65 toneladas.","bibliografia":"DANE (2024).",
  "competencia":"Razonamiento cuantitativo","tema":"Estadistica","subtema":"Interpretacion de graficas","dificultad":"MEDIA"}

print("1. Seguridad (Keycloak/JWT)")
s,_,_ = pedir("GET","/preguntas"); check("sin token -> 401", s==401, s)
s,_,_ = pedir("POST","/preguntas","revisor1",pregunta); check("revisor no crea preguntas -> 403", s==403, s)
s,_,_ = pedir("POST","/fachada/preguntas/1/revisores","autor",{"revisorIds":[3]}); check("autor no asigna revisores -> 403 (gateway)", s==403, s)
s,_,_ = pedir("POST","/usuarios","autor",{"login":"x","nombreCompleto":"X Y","rol":"AUTOR","password":"Clave#1"}); check("registro de usuarios solo admin -> 403", s==403, s)
s,yo,_ = pedir("GET","/usuarios/yo","autor"); check("GET /usuarios/yo con el token del autor", s==200 and yo["login"]=="autor", (s,yo))
AUTOR_ID = yo["id"]
s,_,h = pedir("OPTIONS","/preguntas",origen="http://localhost:3000")
req = urllib.request.Request(GW+"/preguntas", method="OPTIONS", headers={"Origin":"http://localhost:3000","Access-Control-Request-Method":"GET"})
try:
    with urllib.request.urlopen(req) as r: cors = r.headers.get("Access-Control-Allow-Origin")
except urllib.error.HTTPError as e: cors = None
check("preflight CORS sin token", cors=="http://localhost:3000", cors)

print("2. HU-1/HU-2: crear y enviar a revision (el autor sale del token, no del cuerpo)")
s,p,_ = pedir("POST","/preguntas","autor",{**pregunta,"usuarioId":99}); check("crear -> 201 en Borrador v1", s==201 and p["estado"]=="BORRADOR" and p["version"]==1 and p["autorId"]==AUTOR_ID, (s,p))
v1 = p["id"]
s,p,_ = pedir("POST","/preguntas","autor",{**pregunta,"opcionB":"Todas las anteriores"}); check("validacion estructural -> 400 con errores", s==400 and any("RF-12" in e for e in p["errores"]), (s,p))
s,p,_ = pedir("PATCH",f"/preguntas/{v1}/estado","autor",{"estado":"PENDIENTE_REVISION"}); check("enviar a revision", s==200 and p["estado"]=="PENDIENTE_REVISION", (s,p))
s,p,_ = pedir("PATCH",f"/preguntas/{v1}/estado","autor",{"estado":"PUBLICADA"}); check("autor no publica -> 403", s==403, s)

print("3. HU-4/HU-5: asignar y rechazar")
s,a,_ = pedir("POST",f"/fachada/preguntas/{v1}/revisores","admin",{"revisorIds":[3]}); check("admin asigna revisor1", s==201, (s,a))
check("pregunta pasa a En revision (evento)", esperar_estado(v1,"EN_REVISION"))
s,items,_ = pedir("GET","/fachada/revisores/3/asignaciones","revisor1"); check("bandeja del revisor por la fachada (token relay)", s==200 and any(i["revision"]["preguntaId"]==v1 for i in items), (s,items))
rev = [i["revision"]["id"] for i in items if i["revision"]["preguntaId"]==v1][0]
s,_,_ = pedir("GET","/fachada/revisores/4/asignaciones","revisor1"); check("un revisor no ve la bandeja de otro -> 403", s==403, s)
s,r,_ = pedir("POST",f"/revisiones/{rev}/iniciar","revisor1"); check("iniciar revision", s==200 and r["estado"]=="EN_REVISION", (s,r))
s,e,_ = pedir("POST",f"/revisiones/{rev}/evaluar","revisor2",{"resultado":"APROBADA"}); check("otro revisor no evalua una revision ajena -> 409", s==409, (s,e))
s,e,_ = pedir("POST",f"/revisiones/{rev}/evaluar","revisor1",{"resultado":"RECHAZADA","observaciones":"El distractor A es poco plausible y falta contexto."})
check("rechazar: la respuesta trae el dictamen final (T11.1)", s==200 and e["progreso"]["completa"] and e["progreso"]["dictamenFinal"]=="RECHAZADA", (s,e))
check("la pregunta queda Rechazada", esperar_estado(v1,"RECHAZADA"))

print("4. HU-6: historial y version mejorada")
s,h,_ = pedir("GET",f"/fachada/preguntas/{v1}/historial","autor")
check("historial con observaciones y nombre del revisor", s==200 and h["versiones"][0]["revisiones"][0]["observaciones"].startswith("El distractor") and h["versiones"][0]["revisiones"][0]["revisorNombre"]=="Revisor Uno", (s,h))
s,n,_ = pedir("POST",f"/preguntas/{v1}/versiones","revisor1",{"enviarARevision":True}); check("un revisor no versiona -> 403", s==403, s)
mejorada = {**pregunta, "opcionA":"2018", "contexto": pregunta["contexto"]+" Valores en toneladas."}
s,n,_ = pedir("POST",f"/preguntas/{v1}/versiones","autor",{"contenido":mejorada,"enviarARevision":True})
check("version mejorada v2 en Pendiente de revision", s==201 and n["version"]==2 and n["versionAnteriorId"]==v1 and n["estado"]=="PENDIENTE_REVISION" and n["opcionA"]=="2018", (s,n))
v2 = n["id"]
s,p,_ = pedir("GET",f"/preguntas/{v1}","autor"); check("la v1 queda Archivada (no se borra)", p["estado"]=="ARCHIVADA", p)
s,vs,_ = pedir("GET",f"/preguntas/{v1}/versiones","autor"); check("cadena de versiones [1,2]", [x["version"] for x in vs]==[1,2], vs)
s,p,_ = pedir("POST",f"/preguntas/{v1}/versiones","autor",{"enviarARevision":False}); check("no se versiona una archivada -> 409", s==409, s)

print("5. T11.1 con dos revisores: el estado final es Aprobada")
s,_,_ = pedir("POST",f"/fachada/preguntas/{v2}/revisores","admin",{"revisorIds":[3,4]}); check("asignar 2 revisores a la v2", s==201)
check("v2 En revision", esperar_estado(v2,"EN_REVISION"))
revs = {}
for quien,uid in (("revisor1",3),("revisor2",4)):
    s,items,_ = pedir("GET",f"/fachada/revisores/{uid}/asignaciones",quien)
    revs[quien] = [i["revision"]["id"] for i in items if i["revision"]["preguntaId"]==v2][0]
s,e,_ = pedir("POST",f"/revisiones/{revs['revisor1']}/evaluar","revisor1",{"resultado":"APROBADA"})
check("primer dictamen: falta 1 revisor", s==200 and not e["progreso"]["completa"] and e["progreso"]["pendientes"]==1, (s,e))
time.sleep(1.5); s,p,_ = pedir("GET",f"/preguntas/{v2}","autor"); check("sigue En revision mientras falte un revisor", p["estado"]=="EN_REVISION", p)
s,e,_ = pedir("POST",f"/revisiones/{revs['revisor2']}/evaluar","revisor2",{"resultado":"APROBADA","observaciones":"Muy bien corregida"})
check("segundo dictamen: completa y APROBADA", s==200 and e["progreso"]["dictamenFinal"]=="APROBADA", (s,e))
check("la v2 queda Aprobada", esperar_estado(v2,"APROBADA"))
s,p,_ = pedir("PATCH",f"/preguntas/{v2}/estado","admin",{"estado":"PUBLICADA"}); check("admin publica", s==200 and p["estado"]=="PUBLICADA", (s,p))
if T.get("estudiante"):
    s,lst,_ = pedir("GET","/preguntas?estado=BORRADOR","estudiante"); check("el estudiante solo ve publicadas", s==200 and all(x["estado"]=="PUBLICADA" for x in lst["contenido"]) and lst["totalElementos"]>=1, (s,lst))

print("6. Notificaciones y auditoria (eventos)")
time.sleep(1.5)
s,ns,_ = pedir("GET","/notificaciones","revisor1"); check("revisor1 recibe aviso de la version mejorada", s==200 and any(n["tipoEvento"]=="PreguntaVersionada" for n in ns), [n["tipoEvento"] for n in ns] if s==200 else s)
s,ns,_ = pedir("GET","/notificaciones","autor"); check("el autor recibe el rechazo con invitacion a mejorar", any("version mejorada" in n["mensaje"] for n in ns), [n["mensaje"][:60] for n in ns])
nid = ns[0]["id"]
s,_,_ = pedir("PATCH",f"/notificaciones/{nid}/leida","revisor2"); check("nadie marca como leida una notificacion ajena -> 403", s==403, s)
s,_,_ = pedir("PATCH",f"/notificaciones/{nid}/leida","autor"); check("el autor marca la suya", s==200, s)
s,tr,_ = pedir("GET",f"/auditoria/preguntas/{v1}","autor"); tipos=[x["tipoEvento"] for x in tr] if s==200 else []
check("traza v1: creada, cambios de estado, asignacion, evaluacion", s==200 and {"PreguntaCreada","PreguntaCambioDeEstado","RevisoresAsignados","PreguntaEvaluada"} <= set(tipos), tipos)
check("cambio de estado del sistema sin usuario y del autor con usuario", any(x["usuarioId"] is None and x["tipoEvento"]=="PreguntaCambioDeEstado" for x in tr) and any(x["usuarioId"]==2 and x["tipoEvento"]=="PreguntaCambioDeEstado" for x in tr), tr)
s,tr2,_ = pedir("GET",f"/auditoria/preguntas/{v2}","admin"); check("traza v2 incluye PreguntaVersionada", s==200 and any(x["tipoEvento"]=="PreguntaVersionada" for x in tr2), [x["tipoEvento"] for x in tr2] if s==200 else s)
s,_,_ = pedir("GET","/auditoria","autor"); check("traza general solo admin -> 403", s==403, s)
s,pg,_ = pedir("GET","/auditoria?tipo=PreguntaEvaluada","admin"); check("admin filtra la traza por tipo", s==200 and pg["totalElementos"]>=3, (s,pg and pg.get("totalElementos")))

print(f"\nRESULTADO: {ok} verificaciones OK, {len(fallas)} fallas")
for f in fallas: print("  -", f)
