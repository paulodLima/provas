package com.provafacil.prova_facil.security

import com.provafacil.prova_facil.exceptions.NotFoundException
import com.provafacil.prova_facil.model.Usuario
import com.provafacil.prova_facil.model.enums.Roles
import com.provafacil.prova_facil.model.enums.UsuarioTipo
import org.springframework.stereotype.Component

@Component
class AcessoEscola {
    fun validarEscola(autor: Usuario, escolaId: Int) {
        if (Roles.ADMIN !in autor.roles &&
            (Roles.ESCOLA !in autor.roles || autor.escola?.id != escolaId)
        ) throw NotFoundException("Escola não encontrada", "404")
    }

    fun validarProfessor(autor: Usuario, professor: Usuario) {
        if (!podeAdministrarProfessor(autor, professor))
            throw NotFoundException("Professor não encontrado", "404")
    }

    fun podeAdministrarProfessor(autor: Usuario, professor: Usuario): Boolean =
        professor.tipo == UsuarioTipo.PROFESSOR && Roles.USER in professor.roles &&
            Roles.ADMIN !in professor.roles && Roles.ESCOLA !in professor.roles &&
            (Roles.ADMIN in autor.roles || (Roles.ESCOLA in autor.roles &&
                professor.escola != null && autor.escola?.id == professor.escola?.id))
}
