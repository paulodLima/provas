package com.provafacil.prova_facil.model.response

import com.provafacil.prova_facil.model.Usuario
import com.provafacil.prova_facil.model.enums.Roles

data class ProfessorGestaoResponse(
    val id: Int,
    val nome: String,
    val email: String,
    val roles: Set<Roles>,
    val escolaNome: String?,
    val ativo: Boolean,
    val disciplinas: List<DisciplinaResponse>,
    val series: List<SerieResponse>
) {
    constructor(professor: Usuario) : this(
        id = professor.id,
        nome = professor.nome,
        email = professor.email,
        roles = professor.roles.toSet(),
        escolaNome = professor.escola?.nome,
        ativo = professor.acessoBloqueadoEm == null,
        disciplinas = professor.disciplinas.sortedBy { it.nome }.map { DisciplinaResponse(it) },
        series = professor.series.sortedBy { it.nome }.map(::SerieResponse)
    )
}
