package com.provafacil.prova_facil.service

import com.provafacil.prova_facil.model.AlternativaErrada
import com.provafacil.prova_facil.model.Pergunta
import com.provafacil.prova_facil.model.enums.NivelDificuldade
import com.provafacil.prova_facil.model.enums.TipoPergunta
import com.provafacil.prova_facil.model.request.PerguntasRequest
import com.provafacil.prova_facil.model.request.PostPerguntaRequest
import com.provafacil.prova_facil.model.response.PerguntasResponse
import com.provafacil.prova_facil.repository.*
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import com.provafacil.prova_facil.exceptions.NotFoundException

@Service
class PerguntaService (
    private val repository: PerguntaRepository,
    private val series: SerieService,
    private val assuntos: AssuntoService,
    private val usuarioRepository: UsuarioRepository,
    private val alternativaErradaRepository: AlternativaErradaRepository
){
    fun listarPorProfessor(userId: Int): List<PerguntasRequest> =
        repository.findByUsuarioId(userId).map(::PerguntasRequest)

    fun buscarPorId(id: Long, professorId: Int): PerguntasRequest =
        PerguntasRequest(perguntaPropria(id, professorId))

    @Transactional
    fun atualizarPergunta(put: PerguntasResponse, professorId: Int) {
        val pergunta = perguntaPropria(put.id, professorId)
        val serie = if (pergunta.serie.id == put.serie) pergunta.serie
            else series.buscarSerieVinculada(put.serie, professorId)
        val assunto = if (pergunta.assunto.id == put.assunto) pergunta.assunto
            else assuntos.buscarAssuntoPorId(put.assunto, professorId)

        pergunta.enunciado = put.enunciado
        pergunta.tipo = put.tipo.let { TipoPergunta.fromCodigo(it) }
        pergunta.nivel = put.nivel.let { NivelDificuldade.valueOf(it) }
        pergunta.respostaCorreta = put.respostaCorreta ?: pergunta.respostaCorreta

        pergunta.serie = serie
        pergunta.assunto = assunto

        if(put.tipo == TipoPergunta.DISSERTATIVA.codigo){
            alternativaErradaRepository.findByPerguntaId(put.id).forEach {
                alternativaErradaRepository.delete(it)
            }
        }
        repository.save(pergunta)
    }

    @Transactional
    fun criarPergunta(dto: PostPerguntaRequest, imagem: ByteArray?, professorId: Int) {
        val serie = series.buscarSerieVinculada(dto.serie, professorId)
        val assunto = assuntos.buscarAssuntoPorId(dto.assunto, professorId)
        val professor = usuarioRepository.findById(professorId)
            .orElseThrow { NotFoundException("Professor não encontrado", "404") }

        val pergunta = Pergunta (
            enunciado = dto.enunciado,
            tipo = when (dto.tipo) {
                1L -> TipoPergunta.MULTIPLAESCOLHA
                2L -> TipoPergunta.DISSERTATIVA
                else -> throw IllegalArgumentException("Tipo inválido")
            },
            respostaCorreta = dto.respostaCorreta,
            nivel = NivelDificuldade.valueOf(dto.dificuldade),
            serie = serie,
            assunto = assunto,
            usuario = professor,
            imagem = imagem
        )

        dto.alternativasErradas.forEach {
            pergunta.alternativasErradas.add(
                AlternativaErrada(
                    texto = it.texto,
                    pergunta = pergunta
                )
            )
        }
        repository.save(pergunta)
    }

    @Transactional
    fun excluirPergunta(id: Long, professorId: Int) {
        repository.delete(perguntaPropria(id, professorId))
    }

    private fun perguntaPropria(id: Long, professorId: Int): Pergunta =
        repository.findByIdAndUsuarioId(id, professorId)
            ?: throw NotFoundException("Pergunta não encontrada", "404")
}
