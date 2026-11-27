package com.provafacil.prova_facil.service

import com.provafacil.prova_facil.exceptions.NotFoundException
import com.provafacil.prova_facil.model.Escola
import com.provafacil.prova_facil.model.Usuario
import com.provafacil.prova_facil.model.enums.Roles
import com.provafacil.prova_facil.model.enums.UsuarioTipo
import com.provafacil.prova_facil.model.request.PostEscolaRequest
import com.provafacil.prova_facil.repository.EscolaRepository
import com.provafacil.prova_facil.repository.UsuarioRepository
import com.provafacil.prova_facil.security.AcessoEscola
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.security.access.AccessDeniedException
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.multipart.MultipartFile
import java.util.UUID

@Service
class EscolaService(
    private val repository: EscolaRepository,
    private val usuarioRepository: UsuarioRepository,
    private val emailService: EmailService,
    private val acesso: AcessoEscola,
    private val passwordEncoder: PasswordEncoder,
) {
    fun buscarTodasEscolas(autorId: Int): List<Escola> {
        val autor = buscarUsuario(autorId)
        return if (Roles.ADMIN in autor.roles) repository.findAll().sortedBy { it.id }
        else listOfNotNull(autor.escola)
    }

    fun buscarEscolaParaAlteracao(id: Int): Escola =
        repository.buscarParaAlteracao(id) ?: throw NotFoundException("Escola não encontrada", "404")

    fun buscarEscolaPorUsuario(autorId: Int, idUsuario: Int): Escola {
        val autor = buscarUsuario(autorId)
        val escola = buscarUsuario(idUsuario).escola ?: throw NotFoundException("Escola não encontrada", "404")
        acesso.validarEscola(autor, escola.id)
        return escola
    }

    fun buscarEscolaPorId(autorId: Int, id: Int): Escola {
        acesso.validarEscola(buscarUsuario(autorId), id)
        return repository.findById(id).orElseThrow { NotFoundException("Escola não encontrada", "404") }
    }

    @Transactional
    fun atualizarEscola(autorId: Int, id: Int, request: PostEscolaRequest, imagens: List<MultipartFile>?): Escola {
        acesso.validarEscola(buscarUsuario(autorId), id)
        val escola = buscarEscolaParaAlteracao(id)

        if (request.nome.isNotBlank() && request.nome != escola.nome) {
            escola.nome = request.nome
        }

        if (request.email.isNotBlank() && request.email != escola.email) {
            escola.email = request.email
        }

        if (request.estado.isNotBlank() && request.estado != escola.estado) {
            escola.estado = request.estado
        }

        imagens?.forEach { imagem ->
            imagem.originalFilename?.let {
                val bytes = imagem.bytes

                if (it.contains("logoEscola", ignoreCase = true)) {
                    if (bytes.isNotEmpty() && !bytes.contentEquals(escola.logoEscola)) {
                        escola.logoEscola = bytes
                    }
                } else if (it.contains("logoSecretaria", ignoreCase = true)) {
                    if (bytes.isNotEmpty() && !bytes.contentEquals(escola.logoSecretaria)) {
                        escola.logoSecretaria = bytes
                    }
                }
            }
        }

        val response = repository.save(escola)

        val usuarioExistente = usuarioRepository.findByEscolaIdAndTipo(response.id, UsuarioTipo.ESCOLA)
        usuarioExistente?.apply {
            nome = response.nome
            email = response.email
        }?.let { usuarioRepository.save(it) }

        return response
    }

    @Transactional
    fun criarEscola(request: PostEscolaRequest, imagens: List<MultipartFile>?): Escola {
        val escola = request.toEscolaModel()

        imagens?.forEach { imagem ->
            imagem.originalFilename?.let {
                if (it.contains("logoEscola", ignoreCase = true)) {
                    escola.logoEscola = imagem.bytes
                } else {
                    escola.logoSecretaria = imagem.bytes
                }
            }
        }
        var response = repository.save(escola)

        val usuarioEscola = Usuario(
            nome = response.nome,
            email = response.email,
            senha = passwordEncoder.encode(UUID.randomUUID().toString()),
            roles = mutableSetOf(Roles.ESCOLA),
            tipo = UsuarioTipo.ESCOLA,
            escola = response
        )
        val usuario = usuarioRepository.save(usuarioEscola)
        emailService.enviarMensagemParaCriarSenha(
            usuario.id,
            usuario.email,
            usuario.nome,
            false
        )
        return response
    }

    @Transactional
    fun excluirEscola(autorId: Int, id: Int) {
        if (Roles.ADMIN !in buscarUsuario(autorId).roles) throw AccessDeniedException("Acesso negado")
        val escola = buscarEscolaParaAlteracao(id)
        if (usuarioRepository.existsByEscolaIdAndTipoNot(id, UsuarioTipo.ESCOLA)) {
            throw DataIntegrityViolationException("Escola possui professores")
        }
        repository.delete(escola)
    }

    private fun buscarUsuario(id: Int): Usuario = usuarioRepository.findById(id)
        .orElseThrow { NotFoundException("Escola não encontrada", "404") }
}
