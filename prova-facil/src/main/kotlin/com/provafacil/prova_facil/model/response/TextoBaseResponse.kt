package com.provafacil.prova_facil.model.response

data class TextoBaseResumoResponse(val id: Long, val titulo: String, val totalQuestoes: Long)

data class TextoBaseResponse(val id: Long, val titulo: String, val texto: String, val questaoIds: List<Long>)

data class QuestaoVinculavelResponse(
    val id: Long,
    val enunciado: String,
    val serie: String,
    val assunto: String,
    val textoBaseId: Long?
)
