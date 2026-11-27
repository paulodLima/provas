package com.provafacil.prova_facil.controller

import com.provafacil.prova_facil.model.request.PostProfessorResponse
import com.provafacil.prova_facil.model.request.PutAcessoProfessorRequest
import com.provafacil.prova_facil.model.request.PutProfessorRequest
import com.provafacil.prova_facil.model.request.ResetSenhaRequest
import com.provafacil.prova_facil.model.response.ProfessorResponse
import com.provafacil.prova_facil.model.response.ProfessorGestaoResponse
import com.provafacil.prova_facil.service.RedefinicaoSenhaService
import com.provafacil.prova_facil.service.UsuarioService
import java.security.Principal
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("api/professor", produces = [MediaType.APPLICATION_JSON_VALUE])
class UsuarioController(val service: UsuarioService, private val redefinicao: RedefinicaoSenhaService) {

    @GetMapping("/email/{email}")
    fun buscarProfessorPorEmail(@PathVariable email: String, principal: Principal): ProfessorResponse =
        ProfessorResponse(service.listarProfessorByEmail(principal.name.toInt(), email))

    @GetMapping
    fun listarTodosProfessores(principal: Principal): List<ProfessorGestaoResponse> =
        service.listarTodos(principal.name.toInt())

    @PutMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun atualizarProfessor(@PathVariable id: Int, @RequestBody put: PutProfessorRequest, principal: Principal) =
        service.atualizarProfessor(principal.name.toInt(), id, put)

    @PutMapping("/{id}/acesso")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun alterarAcesso(@PathVariable id: Int, @RequestBody @Valid put: PutAcessoProfessorRequest, principal: Principal) =
        service.alterarAcesso(principal.name.toInt(), id, requireNotNull(put.ativo))

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun deletarProfessor(@PathVariable id: Int, principal: Principal) =
        service.deletarProfessor(principal.name.toInt(), id)

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    fun adicionarProfessor(@RequestBody @Valid professor: PostProfessorResponse, principal: Principal) =
        service.adicionarUsuario(principal.name.toInt(), professor)

    @PostMapping("/reset/{token}")
    @ResponseStatus(HttpStatus.OK)
    fun resetarSenha(
        @PathVariable token: String,
        @RequestBody @Valid reset: ResetSenhaRequest
    ) {
        redefinicao.redefinir(token, reset.senha)
    }

    @GetMapping("/reset/{email}")
    @ResponseStatus(HttpStatus.OK)
    fun recuperSenha(
       @PathVariable email: String,
    ) {
        service.recuperarSenha(email)
    }
}
