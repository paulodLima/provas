package com.provafacil.prova_facil.service

import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.module.kotlin.readValue
import com.provafacil.prova_facil.exceptions.BadRequestException
import com.provafacil.prova_facil.exceptions.NotFoundException
import com.provafacil.prova_facil.model.ProvaVersao
import com.provafacil.prova_facil.model.dto.ProvaDTO
import com.provafacil.prova_facil.model.enums.TipoPergunta
import com.provafacil.prova_facil.model.request.PerguntasRequest
import com.provafacil.prova_facil.model.request.ProvaRequest
import com.provafacil.prova_facil.model.response.ProvaHistoricoResponse
import com.provafacil.prova_facil.model.response.ProvaVersaoDetalhe
import com.provafacil.prova_facil.model.response.ProvaVersaoResumo
import com.provafacil.prova_facil.model.response.QuestaoDaProva
import com.provafacil.prova_facil.repository.ProvaVersaoRepository
import net.sf.jasperreports.engine.JasperCompileManager
import net.sf.jasperreports.engine.JasperExportManager
import net.sf.jasperreports.engine.JasperFillManager
import net.sf.jasperreports.engine.data.JRBeanCollectionDataSource
import org.springframework.core.io.ResourceLoader
import org.springframework.data.domain.PageRequest
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Service
class ProvaVersaoService(
    private val sorteio: ProvaService,
    private val repository: ProvaVersaoRepository,
    private val mapper: ObjectMapper,
    resourceLoader: ResourceLoader
) {
    private val modeloProva by lazy {
        resourceLoader.getResource("classpath:relatoriosjasper/prova.jrxml").inputStream.use {
            JasperCompileManager.compileReport(it)
        }
    }
    private val formato = DateTimeFormatter.ofPattern("dd/MM/yyyy, HH:mm").withZone(ZoneId.systemDefault())
    private val tamanhoPagina = 20

    fun gerar(professorId: Int, request: ProvaRequest): ProvaGerada {
        val (prova, perguntasLegadas) = sorteio.sortearProva(professorId, request)
        val criadaEm = Instant.now()
        val questoes = prova.perguntas.mapIndexed { indice, pergunta ->
            QuestaoDaProva(
                numero = indice + 1,
                perguntaId = pergunta.id,
                enunciado = pergunta.enunciado,
                tipo = pergunta.tipo,
                grupoImpressao = pergunta.grupoImpressao,
                textoBase = pergunta.textoBase?.takeIf {
                    prova.perguntas.getOrNull(indice - 1)?.grupoImpressao != pergunta.grupoImpressao
                },
                alternativas = if (pergunta.tipo == TipoPergunta.MULTIPLAESCOLHA.name) {
                    pergunta.alternativas.map { it.texto }
                } else emptyList(),
                alternativaCorreta = pergunta.alternativaCorreta,
                respostaCorreta = pergunta.respostaCorreta
            )
        }
        val pdf = renderizar(prova, request.nota, criadaEm)
        val versao = repository.save(
            ProvaVersao(
                professorId = professorId,
                criadaEm = criadaEm,
                disciplina = prova.disciplina,
                serie = prova.serie,
                totalQuestoes = questoes.size,
                questoesJson = mapper.writeValueAsString(questoes),
                pdf = pdf
            )
        )
        return ProvaGerada(versao.id, perguntasLegadas, pdf)
    }

    @Transactional(readOnly = true)
    fun listar(professorId: Int, pagina: Int): ProvaHistoricoResponse {
        if (pagina < 0 || pagina > Int.MAX_VALUE / tamanhoPagina) throw BadRequestException("Página inválida.", "400")
        val resultado = repository.findAllByProfessorIdOrderByCriadaEmDescIdDesc(professorId, PageRequest.of(pagina, tamanhoPagina))
        return ProvaHistoricoResponse(resultado.content, resultado.hasNext())
    }

    @Transactional(readOnly = true)
    fun buscar(professorId: Int, id: Long): ProvaVersaoDetalhe {
        val versao = repository.findByIdAndProfessorId(id, professorId) ?: throw versaoNaoEncontrada()
        return ProvaVersaoDetalhe(
            ProvaVersaoResumo(versao.id, versao.criadaEm, versao.disciplina, versao.serie, versao.totalQuestoes),
            mapper.readValue(versao.questoesJson)
        )
    }

    @Transactional(readOnly = true)
    fun buscarPdf(professorId: Int, id: Long): ByteArray =
        repository.buscarPdf(id, professorId) ?: throw versaoNaoEncontrada()

    private fun versaoNaoEncontrada() = NotFoundException("Versão da prova não encontrada.", "404")

    private fun renderizar(prova: ProvaDTO, nota: Long, criadaEm: Instant): ByteArray {
        val parametros = mutableMapOf<String, Any>(
            "nomeEscola" to prova.nomeEscola,
            "estado" to prova.estado,
            "serie" to prova.serie,
            "nota" to nota,
            "professor" to prova.professor,
            "disciplina" to prova.disciplina,
            "dataHora" to formato.format(criadaEm)
        )
        prova.logoSecretaria?.let { parametros["logoSecretaria"] = it }
        prova.logoEscola?.let { parametros["logoEscola"] = it }
        val impressao = JasperFillManager.fillReport(modeloProva, parametros, JRBeanCollectionDataSource(prova.perguntas))
        return JasperExportManager.exportReportToPdf(impressao)
    }
}

data class ProvaGerada(val id: Long, val perguntasLegadas: List<PerguntasRequest>, val pdf: ByteArray)
