package com.hayan.ecommerseapp.service;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.util.Date;
import java.util.function.Function;

@Service // Tells Spring to auto-create and manage one instance of this class
public class JwtService {

    // Pulled from application.properties — the secret key used to sign/verify tokens
    @Value("${jwt.secret}")
    private String secretKey;

    // How long (in ms) an ACCESS token stays valid — short-lived, 15 minutes
    @Value("${jwt.access-expiration}")
    private long accessExpiration;

    // How long (in ms) a REFRESH token stays valid — long-lived, 7 days
    @Value("${jwt.refresh-expiration}")
    private long refreshExpiration;



    // Creates a short-lived token used for regular API requests
    public String generateAccessToken(UserDetails userDetails) {
        return Jwts.builder()
                .claim("type", "access")
                .subject(userDetails.getUsername())
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + accessExpiration))
                .signWith(getSignInKey())
                .compact();
    }

    // Creates a long-lived token used ONLY to request new access tokens
    public String generateRefreshToken(UserDetails userDetails) {
        return Jwts.builder()
                .claim("type", "refresh")
                .subject(userDetails.getUsername())
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + refreshExpiration))
                .signWith(getSignInKey())
                .compact();
    }


    // Given a token, extracts who it belongs to (their email)
    // Given a token, extracts who it belongs to (their email)
    public String extractUsername(String token) {
        return extractClaim(token, Claims::getSubject);
    }

    // Given a token, extracts whether it's an "access" or "refresh" token
    public String extractTokenType(String token) {
        return extractClaim(token, claims -> claims.get("type", String.class));
    }

    // Checks: does this token belong to this user, AND has it not expired?
    public boolean isTokenValid(String token, UserDetails userDetails) {
        final String username = extractUsername(token);
        return username.equals(userDetails.getUsername()) && !isTokenExpired(token);
    }

    // Checks if the token's expiration date has already passed
    private boolean isTokenExpired(String token) {
        return extractClaim(token, Claims::getExpiration).before(new Date());
    }

    // Generic helper: decodes the token and pulls out any specific piece of data from it
    private <T> T extractClaim(String token, Function<Claims, T> resolver) {
        Claims claims = Jwts.parser().verifyWith(getSignInKey()).build()
                .parseSignedClaims(token).getPayload();
        return resolver.apply(claims);
    }

    // Converts the secret string from application.properties into the actual
    // cryptographic key format the JWT library needs for signing/verifying
    private SecretKey getSignInKey() {
        byte[] keyBytes = Decoders.BASE64.decode(secretKey);
        return Keys.hmacShaKeyFor(keyBytes);
    }
}