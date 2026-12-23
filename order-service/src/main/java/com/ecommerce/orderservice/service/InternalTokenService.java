package com.ecommerce.orderservice.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Service;

import javax.crypto.spec.SecretKeySpec;
import java.time.Instant;
import java.util.Base64;

@Service
public class InternalTokenService {

    private final JwtEncoder jwtEncoder;

    public InternalTokenService(
            @Value("${jwt.secret}") String secret) {

        SecretKeySpec key = new SecretKeySpec(
                Base64.getDecoder().decode(secret),
                "HmacSHA256"
        );

        this.jwtEncoder = NimbusJwtEncoder
                .withSecretKey(key)
                .build();
    }

    public String generateToken() {

        Instant now = Instant.now();

        JwtClaimsSet claims = JwtClaimsSet.builder()

                .issuer("ecommerce-auth")

                .subject("order-service")

                .issuedAt(now)

                .expiresAt(now.plusSeconds(60))

                .claim("role", "ORDER_SERVICE")

                .build();

        JwsHeader header = JwsHeader
                .with(MacAlgorithm.HS256)
                .build();

        return jwtEncoder.encode(
                JwtEncoderParameters.from(header, claims)
        ).getTokenValue();
    }
}