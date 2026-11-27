package com.provafacil.prova_facil.model.request

import com.provafacil.prova_facil.model.Disciplina
import com.provafacil.prova_facil.model.enums.UsuarioTipo
import jakarta.validation.constraints.NotNull

data class PutProfessorRequest(
    val nome: String? = null,
    val email: String? = null,
    val senha: String? = null,
    val disciplinaId: Disciplina? = null,
    val tipo: UsuarioTipo? = null,
    val disciplinaIds: List<Long>? = null,
    val serieIds: List<Long>? = null,
)

data class PutAcessoProfessorRequest(@field:NotNull val ativo: Boolean? = null)
