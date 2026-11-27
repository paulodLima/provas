package com.provafacil.prova_facil.service

import com.provafacil.prova_facil.exceptions.NotFoundException
import com.provafacil.prova_facil.exceptions.BadRequestException
import com.provafacil.prova_facil.model.Usuario
import com.provafacil.prova_facil.model.enums.Roles
import com.provafacil.prova_facil.model.enums.UsuarioTipo
import com.provafacil.prova_facil.model.request.PostProfessorResponse
import com.provafacil.prova_facil.model.request.PutProfessorRequest
import com.provafacil.prova_facil.model.response.ProfessorGestaoResponse
import com.provafacil.prova_facil.repository.UsuarioRepository
import com.provafacil.prova_facil.util.ProfessorRelacionamentoUtil
import com.provafacil.prova_facil.security.AcessoEscola
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service
import java.util.*
import java.time.Instant
import org.springframework.transaction.annotation.Transactional

@Service
class UsuarioService(
    private val repository: UsuarioRepository,
    private val disciplinaService: DisciplinaService,
    private val passwordEncoder: PasswordEncoder,
    private val emailService: EmailService,
    private val escolaService: EscolaService,
    private val relacionamentoUtil: ProfessorRelacionamentoUtil,
    private val acesso: AcessoEscola
) {
    fun listarProfessorByEmail(autorId: Int, email: String): Usuario =
        repository.findByEmailEqualsIgnoreCase(email).orElseThrow { NotFoundException("Professor não encontrado", "404") }
            .also { acesso.validarProfessor(buscarPorId(autorId), it) }

    @Transactional(readOnly = true)
    fun listarTodos(autorId: Int): List<ProfessorGestaoResponse> {
        val autor = buscarPorId(autorId)
        val professores = if (Roles.ADMIN in autor.roles) repository.findAllByTipo(UsuarioTipo.PROFESSOR)
        else autor.escola?.id?.let { repository.findAllByEscolaIdAndTipo(it, UsuarioTipo.PROFESSOR) }.orEmpty()
        return professores.filter { acesso.podeAdministrarProfessor(autor, it) }
            .sortedBy { it.nome }
            .map(::ProfessorGestaoResponse)
    }

    fun atualizar(usuario: Usuario) {
        repository.save(usuario)
    }

    fun buscarPorId(id: Int): Usuario =
        repository.findById(id).orElseThrow { NotFoundException("O professor de [$id] não existe", "0001") }

    @Transactional
    fun atualizarProfessor(autorId: Int, id: Int, request: PutProfessorRequest) {
        val professor = bloquearProfessorParaAlteracao(autorId, id)
        if (request.tipo != null && request.tipo != UsuarioTipo.PROFESSOR)
            throw BadRequestException("O perfil do professor não pode ser alterado", "400")

        request.nome?.let { professor.nome = it }
        request.email?.let { professor.email = it }
        request.senha?.let {
            if (it.length < 8) throw BadRequestException("A senha deve ter pelo menos oito caracteres", "400")
            professor.senha = passwordEncoder.encode(it)
        }
        request.disciplinaId?.let {
            professor.disciplinas.add(disciplinaService.buscarDisciplinaPorId(it.id))
        }
        relacionamentoUtil.substituirVinculos(professor, request.disciplinaIds, request.serieIds)
    }

    @Transactional
    fun alterarAcesso(autorId: Int, id: Int, ativo: Boolean) {
        val professor = bloquearProfessorParaAlteracao(autorId, id)
        if (ativo == (professor.acessoBloqueadoEm == null)) return
        if (ativo) {
            professor.acessoBloqueadoEm = null
            return
        }
        professor.acessoBloqueadoEm = Instant.now()
        professor.versaoAcesso = UUID.randomUUID().toString()
        professor.resetTokenHash = null
        professor.resetTokenExpiresAt = null
    }

    private fun bloquearProfessorParaAlteracao(autorId: Int, id: Int): Usuario {
        val autor = buscarPorId(autorId)
        val professor = repository.bloquearPorId(id) ?: throw NotFoundException("Professor não encontrado", "404")
        acesso.validarProfessor(autor, professor)
        return professor
    }

    @Transactional
    fun deletarProfessor(autorId: Int, id: Int) {
        val professor = buscarPorId(id)
        acesso.validarProfessor(buscarPorId(autorId), professor)
        repository.delete(professor)
    }

    fun emailAvailable(email: String): Boolean {
        return !repository.existsByEmail(email);
    }

    fun findById(id: Int): Optional<Usuario> {
        return repository.findById(id);
    }

    @Transactional
    fun adicionarUsuario(autorId: Int, professor: PostProfessorResponse) {
        val escolaId = professor.escola.toIntOrNull()
            ?: throw BadRequestException("Informe a escola do professor", "400")
        acesso.validarEscola(buscarPorId(autorId), escolaId)
        val professorComRoleUser = professor.toProfessorModel().copy(
            roles = mutableSetOf(Roles.USER),
            senha = passwordEncoder.encode(UUID.randomUUID().toString())
        )
        val escola = escolaService.buscarEscolaParaAlteracao(escolaId)
        professorComRoleUser.escola = escola
        val professorSalvo = repository.save(professorComRoleUser)

        relacionamentoUtil.atribuirDisciplinas(professorSalvo.id, professor.disciplina)
        relacionamentoUtil.atribuirSeries(professorSalvo.id, professor.serie)

        emailService.enviarMensagemParaCriarSenha(
            professorSalvo.id,
            professor.email,
            professor.nome,
            false
        )
    }

    fun recuperarSenha (email: String) {
        val professor = repository.findByEmailIgnoreCase(email) ?: return
        emailService.enviarMensagemParaCriarSenha(professor.id, professor.email, professor.nome,true)
    }

}
