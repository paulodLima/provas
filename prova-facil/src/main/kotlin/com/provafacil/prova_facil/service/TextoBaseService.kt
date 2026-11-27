package com.provafacil.prova_facil.service

import com.provafacil.prova_facil.exceptions.BadRequestException
import com.provafacil.prova_facil.exceptions.NotFoundException
import com.provafacil.prova_facil.model.TextoBase
import com.provafacil.prova_facil.model.request.TextoBaseRequest
import com.provafacil.prova_facil.model.response.TextoBaseResponse
import com.provafacil.prova_facil.repository.PerguntaRepository
import com.provafacil.prova_facil.repository.TextoBaseRepository
import com.provafacil.prova_facil.repository.UsuarioRepository
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.server.ResponseStatusException

@Service
class TextoBaseService(
    private val textos: TextoBaseRepository,
    private val perguntas: PerguntaRepository,
    private val usuarios: UsuarioRepository
) {
    fun listar(professorId: Int) = textos.buscarResumos(professorId)

    fun listarQuestoes(professorId: Int) = perguntas.buscarQuestoesParaTextoBase(professorId)

    @Transactional(readOnly = true)
    fun buscar(id: Long, professorId: Int): TextoBaseResponse {
        val textoBase = textoProprio(id, professorId)
        val ids = perguntas.findAllByUsuarioIdAndTextoBaseIdOrderByOrdemNoTextoBaseAscIdAsc(professorId, id)
            .map { it.id }
        return TextoBaseResponse(id, textoBase.titulo, textoBase.texto, ids)
    }

    @Transactional
    fun salvar(id: Long?, request: TextoBaseRequest, professorId: Int): TextoBaseResponse {
        // Textos distintos do mesmo professor não podem vincular a mesma questão simultaneamente.
        val professor = usuarios.bloquearPorId(professorId)
            ?: throw NotFoundException("Professor não encontrado", "404")
        val existente = id?.let { textoProprio(it, professorId) }
        val ids = request.questaoIds
        val idsUnicos = ids.toSet()
        if (ids.size != idsUnicos.size) throw BadRequestException("Uma questão só pode aparecer uma vez.", "400")

        val selecionadas = if (ids.isEmpty()) emptyMap() else
            perguntas.findAllByUsuarioIdAndIdIn(professorId, idsUnicos).associateBy { it.id }
        if (selecionadas.size != ids.size) throw NotFoundException("Questão não encontrada", "404")
        if (selecionadas.values.any { it.textoBase != null && it.textoBase?.id != id }) {
            throw ResponseStatusException(HttpStatus.CONFLICT, "Uma questão já está vinculada a outro texto-base.")
        }

        val textoBase = existente ?: textos.save(TextoBase(
            titulo = request.titulo.trim(), texto = request.texto.trim(), professor = professor
        ))
        textoBase.titulo = request.titulo.trim()
        textoBase.texto = request.texto.trim()

        if (existente != null) {
            perguntas.findAllByUsuarioIdAndTextoBaseIdOrderByOrdemNoTextoBaseAscIdAsc(professorId, textoBase.id)
                .filterNot { it.id in idsUnicos }
                .forEach {
                    it.textoBase = null
                    it.ordemNoTextoBase = null
                }
        }
        ids.forEachIndexed { index, questaoId ->
            selecionadas.getValue(questaoId).apply {
                this.textoBase = textoBase
                ordemNoTextoBase = index
            }
        }
        return TextoBaseResponse(textoBase.id, textoBase.titulo, textoBase.texto, ids)
    }

    private fun textoProprio(id: Long, professorId: Int) =
        textos.findByIdAndProfessorId(id, professorId)
            ?: throw NotFoundException("Texto-base não encontrado", "404")
}
