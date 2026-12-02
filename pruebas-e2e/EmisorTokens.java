import com.nimbusds.jose.*; import com.nimbusds.jose.crypto.*; import com.nimbusds.jose.jwk.*; import com.nimbusds.jose.jwk.gen.*; import com.nimbusds.jwt.*;
import java.nio.file.*; import java.util.*;
/** Emisor de tokens SOLO para la prueba local de punta a punta: imita los claims de Keycloak. */
public class EmisorTokens { public static void main(String[] a) throws Exception {
  Path dir = Path.of(a[0]);
  RSAKey llave = new RSAKeyGenerator(2048).keyID("prueba-e2e").generate();
  Files.writeString(dir.resolve("kc/realms/banco-preguntas/protocol/openid-connect/certs"), new JWKSet(llave.toPublicJWK()).toString());
  String[][] usuarios = {{"admin","1","ADMINISTRADOR"},{"autor","2","AUTOR"},{"revisor1","3","REVISOR"},{"revisor2","4","REVISOR"},{"estudiante","9","ESTUDIANTE"}};
  for (String[] u : usuarios) {
    JWTClaimsSet c = new JWTClaimsSet.Builder().issuer("http://localhost:8180/realms/banco-preguntas").subject("sub-"+u[0])
      .claim("preferred_username", u[0]).claim("usuario_id", Long.parseLong(u[1])).claim("azp","banco-frontend")
      .claim("realm_access", Map.of("roles", List.of(u[2], "offline_access")))
      .issueTime(new Date()).expirationTime(new Date(System.currentTimeMillis()+3*3600_000)).build();
    SignedJWT jwt = new SignedJWT(new JWSHeader.Builder(JWSAlgorithm.RS256).keyID(llave.getKeyID()).type(JOSEObjectType.JWT).build(), c);
    jwt.sign(new RSASSASigner(llave));
    Files.writeString(dir.resolve("token-"+u[0]+".txt"), jwt.serialize());
  }
  System.out.println("JWKS y tokens listos");
}}
