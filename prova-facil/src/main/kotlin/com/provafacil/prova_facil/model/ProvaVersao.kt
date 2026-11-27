package com.provafacil.prova_facil.model

import jakarta.persistence.*
import java.time.Instant

@Entity
@Table(
    name = "prova_versao", schema = "provas_db",
    indexes = [Index(name = "ix_prova_versao_professor", columnList = "professor_id, criada_em, id")]
)
class ProvaVersao(
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,
    @Column(name = "professor_id", nullable = false, updatable = false)
    val professorId: Int,
    @Column(name = "criada_em", nullable = false, updatable = false)
    val criadaEm: Instant,
    @Column(nullable = false, updatable = false)
    val disciplina: String,
    @Column(nullable = false, updatable = false)
    val serie: String,
    @Column(nullable = false, updatable = false)
    val totalQuestoes: Int,
    @Column(nullable = false, updatable = false, columnDefinition = "text")
    val questoesJson: String,
    @Column(nullable = false, updatable = false, columnDefinition = "bytea")
    val pdf: ByteArray
)
