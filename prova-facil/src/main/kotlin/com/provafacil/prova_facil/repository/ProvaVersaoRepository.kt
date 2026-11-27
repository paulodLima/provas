package com.provafacil.prova_facil.repository

import com.provafacil.prova_facil.model.ProvaVersao
import com.provafacil.prova_facil.model.response.ProvaVersaoResumo
import org.springframework.data.domain.Pageable
import org.springframework.data.domain.Slice
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.time.Instant

interface ProvaVersaoRepository : JpaRepository<ProvaVersao, Long> {
    fun findAllByProfessorIdOrderByCriadaEmDescIdDesc(professorId: Int, pagina: Pageable): Slice<ProvaVersaoResumo>

    fun findByIdAndProfessorId(id: Long, professorId: Int): ProvaVersaoConteudo?

    @Query("select v.pdf from ProvaVersao v where v.id = :id and v.professorId = :professorId")
    fun buscarPdf(@Param("id") id: Long, @Param("professorId") professorId: Int): ByteArray?
}

interface ProvaVersaoConteudo {
    val id: Long
    val criadaEm: Instant
    val disciplina: String
    val serie: String
    val totalQuestoes: Int
    val questoesJson: String
}
