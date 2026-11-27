package com.provafacil.prova_facil.model.response

import com.fasterxml.jackson.annotation.JsonInclude
import java.time.Instant

data class ProvaVersaoResumo(
    val id: Long,
    val criadaEm: Instant,
    val disciplina: String,
    val serie: String,
    val totalQuestoes: Int
)

data class ProvaHistoricoResponse(val versoes: List<ProvaVersaoResumo>, val temProxima: Boolean)

data class ProvaVersaoDetalhe(val versao: ProvaVersaoResumo, val questoes: List<QuestaoDaProva>)

@JsonInclude(JsonInclude.Include.ALWAYS)
data class QuestaoDaProva(
    val numero: Int,
    val perguntaId: Long,
    val enunciado: String,
    val tipo: String,
    val grupoImpressao: String,
    val textoBase: String?,
    val alternativas: List<String>,
    val alternativaCorreta: Int?,
    val respostaCorreta: String?
)
