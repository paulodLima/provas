package com.provafacil.prova_facil.repository

import com.provafacil.prova_facil.model.Escola
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.jpa.repository.Lock
import jakarta.persistence.LockModeType
import org.springframework.data.repository.query.Param
import org.springframework.stereotype.Repository

@Repository
interface EscolaRepository : JpaRepository<Escola, Int> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from Escola e where e.id = :id")
    fun buscarParaAlteracao(@Param("id") id: Int): Escola?

    @Query("""
        select e
        from Escola e
        join e.professores p
        where p.id = :professorId
    """)
    fun findByProfessorId(@Param("professorId") professorId: Int): Escola?
}
