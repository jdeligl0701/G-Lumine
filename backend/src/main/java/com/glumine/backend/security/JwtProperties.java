package com.glumine.backend.security;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * JWT settings from application.properties.
 *
 * @param secret     key used to sign the tokens (at least 32 characters); if empty, a random one is generated
 * @param expiration how long a token is valid
 */
@ConfigurationProperties(prefix = "glumine.jwt")
public record JwtProperties(String secret, Duration expiration) {

	public JwtProperties {
		if (expiration == null) {
			expiration = Duration.ofHours(24);
		}
	}
}
