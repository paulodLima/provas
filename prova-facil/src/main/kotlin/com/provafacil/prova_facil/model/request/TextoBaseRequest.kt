package com.provafacil.prova_facil.model.request

import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size

data class TextoBaseRequest(
    @field:NotBlank @field:Size(max = 150)
    val titulo: String,
    @field:NotBlank @field:Size(max = 20_000)
    val texto: String,
    val questaoIds: List<Long> = emptyList()
)
