package com.provafacil.prova_facil.repository

import com.provafacil.prova_facil.model.TextoBase
import com.provafacil.prova_facil.model.response.TextoBaseResumoResponse
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param

interface TextoBaseRepository : JpaRepository<TextoBase, Long> {
    fun findByIdAndProfessorId(id: Long, professorId: Int): TextoBase?

    @Query("""
        select new com.provafacil.prova_facil.model.response.TextoBaseResumoResponse(
            t.id, t.titulo, count(p.id)
        )
        from TextoBase t left join Pergunta p on p.textoBase = t and p.usuario.id = :professorId
        where t.professor.id = :professorId
        group by t.id, t.titulo
        order by t.id desc
    """)
    fun buscarResumos(@Param("professorId") professorId: Int): List<TextoBaseResumoResponse>
}
