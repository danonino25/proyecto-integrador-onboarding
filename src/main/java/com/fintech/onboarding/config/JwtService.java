package com.fintech.onboarding.config;

import com.fintech.onboarding.model.enums.Plataforma;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;
import java.util.Optional;

/** Emisión y validación de JWT firmados con HS256. */
@Service
public class JwtService {

    private static final String CLAIM_SESION = "sid";
    private static final String CLAIM_PLATAFORMA = "plataforma";
    private static final String CLAIM_EMAIL = "email";

    private final SecretKey clave;

    public JwtService(@Value("${app.jwt.secret}") String secreto) {
        this.clave = Keys.hmacShaKeyFor(secreto.getBytes(StandardCharsets.UTF_8));
    }

    public String generarToken(Long idUsuario, String email, String idSesion, Plataforma plataforma, LocalDateTime expiracion) {
        return Jwts.builder()
                .setSubject(String.valueOf(idUsuario))
                .claim(CLAIM_EMAIL, email)
                .claim(CLAIM_SESION, idSesion)
                .claim(CLAIM_PLATAFORMA, plataforma.name())
                .setIssuedAt(new Date())
                .setExpiration(Date.from(expiracion.atZone(ZoneId.systemDefault()).toInstant()))
                .signWith(clave, SignatureAlgorithm.HS256)
                .compact();
    }

    /** Devuelve la identidad contenida en el token, o vacío si la firma o la vigencia no son válidas. */
    public Optional<UsuarioAutenticado> leerToken(String token) {
        try {
            Claims claims = Jwts.parserBuilder().setSigningKey(clave).build()
                    .parseClaimsJws(token).getBody();
            return Optional.of(new UsuarioAutenticado(
                    Long.valueOf(claims.getSubject()),
                    claims.get(CLAIM_EMAIL, String.class),
                    claims.get(CLAIM_SESION, String.class),
                    Plataforma.valueOf(claims.get(CLAIM_PLATAFORMA, String.class))
            ));
        } catch (JwtException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }
}
