package com.provafacil.prova_facil.controller

import com.provafacil.prova_facil.model.response.DisciplinaResponse
import com.provafacil.prova_facil.service.DisciplinaService
import com.provafacil.prova_facil.service.AssuntoService
import org.springframework.web.bind.annotation.*
import java.security.Principal

@RestController
@RequestMapping("/api/disciplina")
class DisciplinaController (
    private val service: DisciplinaService,
    private val assuntos: AssuntoService
){
    @GetMapping
    fun buscarTodasSerie(): List<DisciplinaResponse> {
        return service.buscarTodasDisciplinas().map { disciplina -> DisciplinaResponse(disciplina) }
    }

    @GetMapping("/professor")
    fun buscarTodasSerie(principal: Principal):List<DisciplinaResponse>{
        val profId = principal.name.toInt()
        val porDisciplina = assuntos.buscarTodosAssuntos(profId).groupBy { it.disciplina.id }
        return service.buscarTodasDisciplinasPorProfessor(profId)
            .map { DisciplinaResponse(it, porDisciplina[it.id].orEmpty()) }
    }
}
