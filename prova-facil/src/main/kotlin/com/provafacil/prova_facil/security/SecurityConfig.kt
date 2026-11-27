package com.provafacil.prova_facil.security

import com.provafacil.prova_facil.repository.UsuarioRepository
import com.provafacil.prova_facil.service.UserDetailsCustomService
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.context.annotation.Lazy
import org.springframework.http.HttpMethod
import org.springframework.http.HttpStatus
import org.springframework.security.authentication.AuthenticationManager
import org.springframework.security.authentication.dao.DaoAuthenticationProvider
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.config.http.SessionCreationPolicy
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.security.web.SecurityFilterChain
import org.springframework.security.web.authentication.HttpStatusEntryPoint
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter
import org.springframework.web.servlet.config.annotation.CorsRegistry
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer

@Configuration
class SecurityConfig(
    @Lazy private val userDetails: UserDetailsCustomService,
    private val usuarioRepository: UsuarioRepository,
    private val jwtUtil: JwtUtil
) {
    private val admin = "ADMIN_ROLE"
    private val escola = "ESCOLA_ROLE"
    private val professor = "USER_ROLE"

    @Bean
    fun corsConfigurer(): WebMvcConfigurer {
        return object : WebMvcConfigurer {
            override fun addCorsMappings(registry: CorsRegistry) {
                registry.addMapping("/**")
                    .allowedOrigins("http://localhost:4200")
                    .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
                    .allowedHeaders("*")
                    .exposedHeaders("Authorization", "X-Prova-Versao")
                    .allowCredentials(true)
            }
        }
    }

    @Bean
    fun securityFilterChain(http: HttpSecurity, authConfig: AuthenticationConfiguration): SecurityFilterChain {
        val authManager = authConfig.authenticationManager

        val authFilter = AuthenticationFilter(authManager, usuarioRepository,jwtUtil)

        http
            .csrf { it.disable() }
            .cors { }
            .sessionManagement {
                it.sessionCreationPolicy(SessionCreationPolicy.STATELESS)
            }
            .authorizeHttpRequests {
                it
                    .requestMatchers(HttpMethod.POST, "/login", "/api/escola", "/api/professor/reset/{token}").permitAll()
                    .requestMatchers(HttpMethod.GET, "/api/disciplina", "/api/serie", "/api/professor/reset/{email}").permitAll()
                    .requestMatchers(HttpMethod.DELETE, "/api/escola/{id}").hasAuthority(admin)
                    .requestMatchers("/api/escola", "/api/escola/**", "/api/professor", "/api/professor/**").hasAnyAuthority(admin, escola)
                    .requestMatchers(HttpMethod.GET, "/api/serie/professor", "/api/serie/{id}").hasAnyAuthority(admin, professor)
                    .requestMatchers(HttpMethod.POST, "/api/serie/professor").hasAnyAuthority(admin, professor)
                    .requestMatchers("/api/serie", "/api/serie/**").hasAuthority(admin)
                    .requestMatchers("/api/disciplina/professor", "/api/assunto", "/api/assunto/**",
                        "/api/perguntas", "/api/perguntas/**", "/api/alternativa-errada", "/api/alternativa-errada/**",
                        "/api/prova/**").hasAnyAuthority(admin, professor)
                    .anyRequest().denyAll()
            }
            .exceptionHandling { it.authenticationEntryPoint(HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)) }
            .addFilterBefore(authFilter, UsernamePasswordAuthenticationFilter::class.java)
            .addFilter(AuthorizationFilter(authManager,jwtUtil,userDetails))

        return http.build()
    }

    @Bean
    fun passwordEncoder(): PasswordEncoder {
        return BCryptPasswordEncoder()
    }

    @Bean
    fun authenticationManager(authConfig: AuthenticationConfiguration): AuthenticationManager {
        return authConfig.authenticationManager
    }

    @Bean
    fun authenticationProvider(): DaoAuthenticationProvider {
        val provider = DaoAuthenticationProvider()
        provider.setUserDetailsService(userDetails)
        provider.setPasswordEncoder(passwordEncoder())
        return provider
    }
}
