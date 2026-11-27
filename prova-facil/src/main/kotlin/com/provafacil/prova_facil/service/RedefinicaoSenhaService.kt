package com.provafacil.prova_facil.service

import com.provafacil.prova_facil.exceptions.AuthenticationException
import com.provafacil.prova_facil.exceptions.BadRequestException
import com.provafacil.prova_facil.repository.UsuarioRepository
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.security.MessageDigest
import java.security.SecureRandom
import java.time.Instant
import java.time.Duration
import java.util.Base64
import java.util.HexFormat

@Service
class RedefinicaoSenhaService(
    private val usuarios: UsuarioRepository,
    private val passwordEncoder: PasswordEncoder
) {
    private val random = SecureRandom()
    private val formatoToken = Regex("[A-Za-z0-9_-]{43}")
    private val validade = Duration.ofMinutes(10)

    @Transactional
    fun emitir(usuarioId: Int): String? {
        val bytes = ByteArray(32).also(random::nextBytes)
        val token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
        return token.takeIf {
            usuarios.registrarTokenDeSenha(usuarioId, digest(token), Instant.now().plus(validade)) == 1
        }
    }

    @Transactional
    fun redefinir(token: String, senha: String) {
        if (!formatoToken.matches(token)) throw tokenInvalido()
        if (senha.length < 8 || senha.toByteArray(Charsets.UTF_8).size > 72) {
            throw BadRequestException("Use uma senha com pelo menos 8 caracteres e até 72 bytes.", "400")
        }

        val hash = digest(token)
        if (!usuarios.existsByResetTokenHashAndResetTokenExpiresAtAfter(hash, Instant.now())) throw tokenInvalido()

        // A mesma atualização consome o token e altera a senha, inclusive sob concorrência.
        val novaSenha = passwordEncoder.encode(senha)
        if (usuarios.consumirTokenDeSenha(hash, Instant.now(), novaSenha) != 1) throw tokenInvalido()
    }

    private fun digest(token: String): String = HexFormat.of().formatHex(
        MessageDigest.getInstance("SHA-256").digest(token.toByteArray(Charsets.US_ASCII))
    )

    private fun tokenInvalido() = AuthenticationException("Link de redefinição inválido ou expirado", "401")
}
