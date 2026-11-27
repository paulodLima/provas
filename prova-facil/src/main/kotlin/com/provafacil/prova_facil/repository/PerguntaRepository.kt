package com.provafacil.prova_facil.repository

import com.provafacil.prova_facil.model.Pergunta
import com.provafacil.prova_facil.model.enums.NivelDificuldade
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import com.provafacil.prova_facil.model.response.QuestaoVinculavelResponse
import org.springframework.stereotype.Repository

@Repository
interface PerguntaRepository : JpaRepository<Pergunta, Long> {
    fun findByUsuarioId(professorId: Int): List<Pergunta>
    fun findByIdAndUsuarioId(id: Long, usuarioId: Int): Pergunta?
    fun findAllByUsuarioIdAndIdIn(usuarioId: Int, ids: Collection<Long>): List<Pergunta>
    fun findAllByUsuarioIdAndTextoBaseIdOrderByOrdemNoTextoBaseAscIdAsc(usuarioId: Int, textoBaseId: Long): List<Pergunta>
    fun findAllByUsuarioIdAndTextoBaseIdIn(usuarioId: Int, textoBaseIds: Collection<Long>): List<Pergunta>

    @Query("""
        select new com.provafacil.prova_facil.model.response.QuestaoVinculavelResponse(
            p.id, p.enunciado, s.nome, a.nome, t.id
        )
        from Pergunta p join p.serie s join p.assunto a left join p.textoBase t
        where p.usuario.id = :professorId order by p.id desc
    """)
    fun buscarQuestoesParaTextoBase(@Param("professorId") professorId: Int): List<QuestaoVinculavelResponse>
    fun existsByUsuarioIdAndAssuntoId(usuarioId: Int, assuntoId: Long): Boolean
    fun findByUsuarioIdAndNivel(professorId: Int, nivel: NivelDificuldade): List<Pergunta>
    fun findByUsuarioIdAndSerieIdAndAssuntoDisciplinaIdAndAssuntoIdIn(
        professorId: Int, serieId: Long, disciplinaId: Long, assuntoIds: Collection<Long>
    ): List<Pergunta>
}
