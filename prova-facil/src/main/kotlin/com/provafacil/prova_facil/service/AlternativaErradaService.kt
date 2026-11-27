package com.provafacil.prova_facil.service

import com.provafacil.prova_facil.exceptions.NotFoundException
import com.provafacil.prova_facil.model.AlternativaErrada
import com.provafacil.prova_facil.model.request.PostAlternativaErradaRequest
import com.provafacil.prova_facil.repository.AlternativaErradaRepository
import com.provafacil.prova_facil.repository.PerguntaRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class AlternativaErradaService(
    private val repository: AlternativaErradaRepository,
    private val perguntas: PerguntaRepository
) {
    @Transactional
    fun atualizar(id: Long, texto: String, professorId: Int) {
        buscarPropria(id, professorId).texto = texto
    }

    @Transactional
    fun adicionar(request: PostAlternativaErradaRequest, professorId: Int) {
        val pergunta = perguntas.findByIdAndUsuarioId(request.idPergunta, professorId)
            ?: throw NotFoundException("Pergunta não encontrada", "404")
        repository.save(AlternativaErrada(texto = request.texto, pergunta = pergunta))
    }

    @Transactional
    fun excluir(id: Long, professorId: Int) {
        repository.delete(buscarPropria(id, professorId))
    }

    private fun buscarPropria(id: Long, professorId: Int): AlternativaErrada =
        repository.findByIdAndPerguntaUsuarioId(id, professorId)
            ?: throw NotFoundException("Alternativa não encontrada", "404")
}
