package com.glumine.backend.security;

import java.time.Instant;

import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import com.glumine.backend.model.Usuario;

/** Creates the login tokens. Spring Security checks them in every request (see SecurityConfig). */
@Service
public class JwtService {

	public static final String ISSUER = "glumine";

	private final JwtEncoder encoder;
	private final JwtProperties properties;

	public JwtService(JwtEncoder encoder, JwtProperties properties) {
		this.encoder = encoder;
		this.properties = properties;
	}

	public TokenGenerado generarToken(Usuario usuario) {
		Instant ahora = Instant.now();
		Instant expiraEn = ahora.plus(properties.expiration());
		JwtClaimsSet claims = JwtClaimsSet.builder()
				.issuer(ISSUER)
				.subject(usuario.getId().toString())
				.claim("email", usuario.getEmail())
				.issuedAt(ahora)
				.expiresAt(expiraEn)
				.build();
		JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
		String token = encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
		return new TokenGenerado(token, expiraEn);
	}

	public record TokenGenerado(String token, Instant expiraEn) {
	}
}
