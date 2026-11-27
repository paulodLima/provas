package com.provafacil.prova_facil.controller

import com.provafacil.prova_facil.model.request.PostSerieProfessorRequest
import com.provafacil.prova_facil.model.request.PostSerieRequest
import com.provafacil.prova_facil.model.request.PutSerieRequest
import com.provafacil.prova_facil.model.response.SerieResponse
import com.provafacil.prova_facil.service.SerieService
import org.springframework.http.HttpStatus
import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.*
import java.security.Principal

@RestController
@RequestMapping("/api/serie")
class SerieController (
    private val service: SerieService
){
    @GetMapping
    fun buscarTodasSerie(): List<SerieResponse> = service.buscarTodasSeries().map(::SerieResponse)

    @GetMapping("/professor")
    fun buscarSeriesPorProfessor(principal: Principal):List<SerieResponse>{
        val professorId = principal.name.toInt()
        return service.buscarSeriesPorProfessor(professorId).map(::SerieResponse)
    }

    @GetMapping("/{id}")
    fun buscarSerie(@PathVariable id: Long, autor: Authentication): SerieResponse =
        SerieResponse(if (autor.authorities.any { it.authority == "ADMIN_ROLE" }) service.buscarSeriePorId(id)
            else service.buscarSerieVinculada(id, autor.name.toInt()))

    @PutMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun atualizarSerie(@PathVariable id: Long, @RequestBody put : PutSerieRequest){
        val serie = service.buscarSeriePorId(id);
        service.atualizarSerie(put.toSerieModel(serie));
    }
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.OK)
    fun excluirSerie(@PathVariable id: Long){
        service.excluirSerie(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    fun criarSerie(@RequestBody post: PostSerieRequest) {
        service.adicionarSerie(post)
    }

    @PostMapping("/professor")
    @ResponseStatus(HttpStatus.CREATED)
    fun criarSerie(@RequestBody post: PostSerieProfessorRequest, principal: Principal) {
        val profId = principal.name.toInt()
        service.adicionarSerieComProfessor(post,profId)
    }
}
