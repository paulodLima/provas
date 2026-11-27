package com.provafacil.prova_facil.model

import jakarta.persistence.*

@Entity
@Table(name = "texto_base", schema = "provas_db")
class TextoBase(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,

    @Column(nullable = false, length = 150)
    var titulo: String,

    @Column(nullable = false, columnDefinition = "text")
    var texto: String,

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "professor_id", nullable = false)
    val professor: Usuario
)
