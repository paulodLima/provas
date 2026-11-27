package com.provafacil.prova_facil.service

import com.provafacil.prova_facil.exceptions.NotFoundException
import com.provafacil.prova_facil.model.Assunto
import com.provafacil.prova_facil.model.request.PostAssuntoRequest
import com.provafacil.prova_facil.model.request.PutAssuntoRequest
import com.provafacil.prova_facil.repository.AssuntoRepository
import com.provafacil.prova_facil.repository.PerguntaRepository
import com.provafacil.prova_facil.repository.UsuarioRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class AssuntoService(
    private val repository: AssuntoRepository,
    private val perguntas: PerguntaRepository,
    private val disciplinas: DisciplinaService,
    private val usuarios: UsuarioRepository
) {
    fun buscarTodosAssuntos(professorId: Int): List<Assunto> =
        repository.findAllByProfessorId(professorId).sortedBy { it.id }

    fun buscarAssuntoPorId(id: Long, professorId: Int): Assunto {
        val assunto = repository.findById(id).orElseThrow(::naoEncontrado)
        if (assunto.proprietario?.id == professorId) return assunto
        if (assunto.proprietario == null && perguntas.existsByUsuarioIdAndAssuntoId(professorId, id)) return assunto
        throw naoEncontrado()
    }

    @Transactional
    fun atualizarAssunto(id: Long, request: PutAssuntoRequest, professorId: Int) {
        val assunto = assuntoProprio(id, professorId)
        val disciplina = disciplinas.buscarDisciplinaVinculada(request.disciplinaId, professorId)
        repository.save(assunto.copy(nome = request.nome, disciplina = disciplina))
    }

    @Transactional
    fun adicionarAssunto(request: PostAssuntoRequest, professorId: Int) {
        val disciplina = disciplinas.buscarDisciplinaVinculada(request.disciplina, professorId)
        repository.save(Assunto(nome = request.nome, disciplina = disciplina, proprietario = usuarios.getReferenceById(professorId)))
    }

    @Transactional
    fun excluirAssunto(id: Long, professorId: Int) {
        repository.delete(assuntoProprio(id, professorId))
    }

    private fun assuntoProprio(id: Long, professorId: Int): Assunto =
        repository.findByIdAndProprietarioId(id, professorId) ?: throw naoEncontrado()

    private fun naoEncontrado() = NotFoundException("Assunto não encontrado", "404")
}
