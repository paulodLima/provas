package com.provafacil.prova_facil.controller

import com.provafacil.prova_facil.model.request.PostAlternativaErradaRequest
import com.provafacil.prova_facil.model.request.PutAlternativaErradaRequest
import com.provafacil.prova_facil.service.AlternativaErradaService
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.*
import java.security.Principal

@RestController
@RequestMapping("/api/alternativa-errada")
class AlternativaErradaController(private val service: AlternativaErradaService) {
    @PutMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun atualizar(@PathVariable id: Long, @RequestBody request: PutAlternativaErradaRequest, principal: Principal) =
        service.atualizar(id, request.texto, principal.name.toInt())

    @DeleteMapping("/{id}")
    fun excluir(@PathVariable id: Long, principal: Principal) =
        service.excluir(id, principal.name.toInt())

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    fun criar(@RequestBody request: PostAlternativaErradaRequest, principal: Principal) =
        service.adicionar(request, principal.name.toInt())
}
