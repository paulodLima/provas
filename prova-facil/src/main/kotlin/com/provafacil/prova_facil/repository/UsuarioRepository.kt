package com.provafacil.prova_facil.repository

import com.provafacil.prova_facil.model.Usuario
import com.provafacil.prova_facil.model.enums.UsuarioTipo
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Lock
import jakarta.persistence.LockModeType
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import org.springframework.stereotype.Repository
import java.time.Instant
import java.util.Optional

@Repository
interface UsuarioRepository : JpaRepository<Usuario, Int> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from Usuario u where u.id = :id")
    fun bloquearPorId(@Param("id") id: Int): Usuario?
    fun findByEmailEqualsIgnoreCase(email: String): Optional<Usuario>
    fun existsByEmail(email: String): Boolean
    fun findByEmailIgnoreCase(email: String): Usuario?
    fun findByEscolaIdAndTipo(id: Int, tipo: UsuarioTipo): Usuario?
    fun findAllByTipo(tipo: UsuarioTipo): List<Usuario>
    fun findAllByEscolaIdAndTipo(escolaId: Int, tipo: UsuarioTipo): List<Usuario>
    fun existsByEscolaIdAndTipoNot(escolaId: Int, tipo: UsuarioTipo): Boolean

    @Modifying(flushAutomatically = true)
    @Query("""
        update Usuario u set u.resetTokenHash = :hash, u.resetTokenExpiresAt = :expiresAt
        where u.id = :id and u.acessoBloqueadoEm is null
    """)
    fun registrarTokenDeSenha(@Param("id") id: Int, @Param("hash") hash: String, @Param("expiresAt") expiresAt: Instant): Int

    fun existsByResetTokenHashAndResetTokenExpiresAtAfter(hash: String, agora: Instant): Boolean

    @Modifying
    @Query("""
        update Usuario u set u.senha = :senha, u.resetTokenHash = null, u.resetTokenExpiresAt = null
        where u.resetTokenHash = :hash and u.resetTokenExpiresAt > :agora and u.acessoBloqueadoEm is null
    """)
    fun consumirTokenDeSenha(@Param("hash") hash: String, @Param("agora") agora: Instant, @Param("senha") senha: String): Int
}
