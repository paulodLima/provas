package com.provafacil.prova_facil.model.request

import com.provafacil.prova_facil.model.Serie

data class PutSerieRequest(
    val nome: String
) {
    fun toSerieModel(serie: Serie): Serie {
        return Serie(
            id = serie.id,
            nome = this.nome ?: serie.nome,
        )
    }
}
