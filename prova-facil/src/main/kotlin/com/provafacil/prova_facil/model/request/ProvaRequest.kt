package com.provafacil.prova_facil.model.request

import java.math.BigDecimal

data class ProvaRequest(
    val totalQuestoes: BigDecimal,
    val facil: BigDecimal,
    val medio: BigDecimal,
    val dificil: BigDecimal,
    val nota: Long,
    val serie: Long,
    val disciplina: Long,
    val assunto: List<Long>
)
