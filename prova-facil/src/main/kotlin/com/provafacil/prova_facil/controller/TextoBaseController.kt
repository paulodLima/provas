package com.provafacil.prova_facil.controller

import com.provafacil.prova_facil.model.request.TextoBaseRequest
import com.provafacil.prova_facil.service.TextoBaseService
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.*
import java.security.Principal

@RestController
@RequestMapping("/api/perguntas/textos-base")
class TextoBaseController(private val service: TextoBaseService) {
    @GetMapping
    fun listar(principal: Principal) = service.listar(principal.name.toInt())

    @GetMapping("/questoes")
    fun listarQuestoes(principal: Principal) = service.listarQuestoes(principal.name.toInt())

    @GetMapping("/{id}")
    fun buscar(@PathVariable id: Long, principal: Principal) = service.buscar(id, principal.name.toInt())

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    fun criar(@RequestBody @Valid request: TextoBaseRequest, principal: Principal) =
        service.salvar(null, request, principal.name.toInt())

    @PutMapping("/{id}")
    fun atualizar(@PathVariable id: Long, @RequestBody @Valid request: TextoBaseRequest, principal: Principal) =
        service.salvar(id, request, principal.name.toInt())
}
