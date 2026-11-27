package com.provafacil.prova_facil.repository

import com.provafacil.prova_facil.model.Assunto
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import org.springframework.stereotype.Repository

@Repository
interface AssuntoRepository : JpaRepository<Assunto, Long> {
    @Query("""
        select distinct a
        from Assunto a
        left join a.proprietario p
        where p.id = :professorId
           or (p.id is null and exists (
               select 1 from Pergunta q where q.assunto = a and q.usuario.id = :professorId
           ))
    """)
    fun findAllByProfessorId(@Param("professorId") professorId: Int): List<Assunto>

    fun findByIdAndProprietarioId(id: Long, proprietarioId: Int): Assunto?
}
