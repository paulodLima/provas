package com.provafacil.prova_facil.controller

import com.provafacil.prova_facil.model.request.PostAssuntoRequest
import com.provafacil.prova_facil.model.request.PutAssuntoRequest
import com.provafacil.prova_facil.model.response.AssuntoResponse
import com.provafacil.prova_facil.service.AssuntoService
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.*
import java.security.Principal

@RestController
@RequestMapping("/api/assunto")
class AssuntoController(private val service: AssuntoService) {
    @GetMapping
    fun listar(principal: Principal): List<AssuntoResponse> =
        service.buscarTodosAssuntos(principal.name.toInt()).map(::AssuntoResponse)

    @GetMapping("/{id}")
    fun buscar(@PathVariable id: Long, principal: Principal): AssuntoResponse =
        AssuntoResponse(service.buscarAssuntoPorId(id, principal.name.toInt()))

    @PutMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun atualizar(@PathVariable id: Long, @RequestBody request: PutAssuntoRequest, principal: Principal) =
        service.atualizarAssunto(id, request, principal.name.toInt())

    @DeleteMapping("/{id}")
    fun excluir(@PathVariable id: Long, principal: Principal) =
        service.excluirAssunto(id, principal.name.toInt())

    @PostMapping("", "/professor")
    @ResponseStatus(HttpStatus.CREATED)
    fun criar(@RequestBody request: PostAssuntoRequest, principal: Principal) =
        service.adicionarAssunto(request, principal.name.toInt())
}
