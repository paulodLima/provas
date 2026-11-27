package com.provafacil.prova_facil.security

import com.provafacil.prova_facil.exceptions.AuthenticationException
import com.provafacil.prova_facil.service.UserDetailsCustomService
import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.security.authentication.AuthenticationManager
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.security.web.authentication.www.BasicAuthenticationFilter

class AuthorizationFilter(
    authenticationManager: AuthenticationManager,
    private val jwtUtil: JwtUtil,
    private val userCustomDetails: UserDetailsCustomService
) : BasicAuthenticationFilter(authenticationManager) {

    override fun doFilterInternal(
        request: HttpServletRequest,
        response: HttpServletResponse,
        chain: FilterChain
    ) {
        val authHeader = request.getHeader("Authorization")

        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            val token = authHeader.substring(7)

            val userDetails = try {
                val claims = jwtUtil.getClaims(token)
                val user = userCustomDetails.loadUserByUsername(jwtUtil.getSubject(claims))
                if (!user.isEnabled || claims["access_version"] != user.usuarioModel.versaoAcesso) {
                    throw AuthenticationException("Token inválido", "999")
                }
                user
            } catch (_: AuthenticationException) {
                SecurityContextHolder.clearContext()
                response.status = HttpServletResponse.SC_UNAUTHORIZED
                return
            }

            val authentication = UsernamePasswordAuthenticationToken(userDetails.username, null, userDetails.authorities)
            SecurityContextHolder.getContext().authentication = authentication

            if (jwtUtil.isTokenExpiringSoon(token)) {
                val newToken = jwtUtil.generateToken(userDetails.id, userDetails.usuarioModel.versaoAcesso)
                response.setHeader("Authorization", "Bearer $newToken")
            }
        }

        chain.doFilter(request, response)
    }
}
