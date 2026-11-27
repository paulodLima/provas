package com.provafacil.prova_facil.model.response

import com.provafacil.prova_facil.model.Assunto

data class AssuntoResponse(val nome: String, val id: Long, val disciplinaId: Long, val editavel: Boolean = true) {
    constructor(assunto: Assunto) : this(
        nome = assunto.nome,
        id = assunto.id,
        disciplinaId = assunto.disciplina.id,
        editavel = assunto.proprietario != null
    )
    fun toAssuntoModel(assunto: Assunto): Assunto {
        return Assunto(
            id = assunto.id,
            nome = this.nome,
            disciplina = assunto.disciplina,
            proprietario = assunto.proprietario
        )
    }
}
