package com.provafacil.prova_facil.controller

import com.provafacil.prova_facil.model.request.PostEscolaRequest
import com.provafacil.prova_facil.model.response.EscolaResponse
import com.provafacil.prova_facil.service.EscolaService
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.*
import org.springframework.web.multipart.MultipartFile
import java.security.Principal

@RestController
@RequestMapping("/api/escola")
class EscolaController(private val service: EscolaService) {
    @GetMapping
    fun listar(principal: Principal): List<EscolaResponse> =
        service.buscarTodasEscolas(principal.name.toInt()).map(::EscolaResponse)

    // Compatibilidade com a navegação existente, que usa o ID da conta.
    @GetMapping("/{id}")
    fun buscarPorUsuario(@PathVariable id: Int, principal: Principal): EscolaResponse =
        EscolaResponse(service.buscarEscolaPorUsuario(principal.name.toInt(), id))

    @GetMapping("/dados/{id}")
    fun buscar(@PathVariable id: Int, principal: Principal): EscolaResponse =
        EscolaResponse(service.buscarEscolaPorId(principal.name.toInt(), id))

    @PostMapping
    fun criar(
        @RequestPart("request") request: PostEscolaRequest,
        @RequestPart("arquivos", required = false) arquivos: List<MultipartFile>?
    ): EscolaResponse = EscolaResponse(service.criarEscola(request, arquivos))

    @PostMapping("/{id}")
    fun atualizar(
        @PathVariable id: Int,
        @RequestPart("request") request: PostEscolaRequest,
        @RequestPart("arquivos", required = false) arquivos: List<MultipartFile>?,
        principal: Principal
    ): EscolaResponse = EscolaResponse(service.atualizarEscola(principal.name.toInt(), id, request, arquivos))

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun excluir(@PathVariable id: Int, principal: Principal) =
        service.excluirEscola(principal.name.toInt(), id)
}
