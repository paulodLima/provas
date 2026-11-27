package com.provafacil.prova_facil.model.dto

data class PerguntaDTO(
    val id: Long,
    val enunciado: String,
    val respostaCorreta: String?,
    val tipo: String,
    val alternativas: List<Alternativa>,
    val grupoImpressao: String,
    val imagem: ByteArray? = null,
    val textoBase: String? = null,
    val alternativaCorreta: Int? = null
)
