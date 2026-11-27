package com.provafacil.prova_facil.security

import com.provafacil.prova_facil.exceptions.AuthenticationException
import io.jsonwebtoken.Claims
import io.jsonwebtoken.Jwts
import io.jsonwebtoken.SignatureAlgorithm
import io.jsonwebtoken.security.Keys
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Component
import java.util.*
import javax.crypto.SecretKey

@Component
class JwtUtil(
    @Value("\${jwt.secret}") secret: String,
    @Value("\${jwt.expiration}") private val expiration: Long
) {
    private val signingKey: SecretKey = if (secret.isBlank()) {
        Keys.secretKeyFor(SignatureAlgorithm.HS512)
    } else {
        Keys.hmacShaKeyFor(secret.toByteArray())
    }

    fun generateToken(id: Int, versaoAcesso: String? = null): String {
        val expiry = Date(System.currentTimeMillis() + expiration)
        return Jwts.builder()
            .setSubject(id.toString())
            .claim("purpose", "access")
            .claim("access_version", versaoAcesso)
            .setExpiration(expiry)
            .signWith(signingKey, SignatureAlgorithm.HS512)
            .compact()
    }

    fun getClaims(token: String): Claims {
        return try {
            Jwts.parser()
                .setSigningKey(signingKey)
                .build()
                .parseClaimsJws(token)
                .body
        } catch (_: Exception) {
            throw AuthenticationException("Token inválido", "999")
        }
    }

    fun isTokenExpiringSoon(token: String): Boolean {
        val expiration = getClaims(token).expiration.time
        val remaining = expiration - System.currentTimeMillis()
        return remaining < 60_000
    }

    fun getSubject(claims: Claims): String {
        if (claims["purpose"] != "access" || claims.subject?.toIntOrNull() == null) {
            throw AuthenticationException("Token inválido", "999")
        }
        return claims.subject
    }

    fun getSubject(token: String): String = getSubject(getClaims(token))
}
