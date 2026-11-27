package com.provafacil.prova_facil.model.response

import com.provafacil.prova_facil.model.Usuario
import com.provafacil.prova_facil.model.enums.Roles

data class ProfessorResponse(
    val nome: String,
    val email: String,
    val roles: Set<Roles>?,
    val id: Int? = null
) {
    constructor(usuario: Usuario) : this(
        nome = usuario.nome,
        email = usuario.email,
        roles = usuario.roles,
        id = usuario.id,
    )
}
