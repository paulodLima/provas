package com.provafacil.prova_facil.controller

import com.provafacil.prova_facil.model.request.PerguntasRequest
import com.provafacil.prova_facil.model.request.PostPerguntaRequest
import com.provafacil.prova_facil.model.response.PerguntasResponse
import com.provafacil.prova_facil.service.PerguntaService
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*
import org.springframework.web.multipart.MultipartFile
import java.security.Principal

@RestController
@RequestMapping("api/perguntas", produces = [MediaType.APPLICATION_JSON_VALUE])
class PerguntasController(val service: PerguntaService) {

    @GetMapping
    @ResponseStatus(HttpStatus.OK)
    fun buscarTodasPerguntas(
        principal: Principal
    ): List<PerguntasRequest> {
        val userId = principal.name.toInt();
        return service.listarPorProfessor(userId);
    }

    @GetMapping("/{id}")
    @ResponseStatus(HttpStatus.OK)
    fun buscarPerguntasPorId(@PathVariable id: Long, principal: Principal): PerguntasRequest {
        return service.buscarPorId(id, principal.name.toInt());
    }

    @PutMapping
    @ResponseStatus(HttpStatus.OK)
    fun atualizarPergunta(@RequestBody post: PerguntasResponse, principal: Principal) {
        service.atualizarPergunta(post, principal.name.toInt());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.OK)
    fun excluirPergunta(@PathVariable id: Long, principal: Principal) {
        service.excluirPergunta(id, principal.name.toInt());
    }


    @PostMapping()
    @ResponseStatus(HttpStatus.OK)
    fun criarPergunta(
        @RequestPart("request") request: PostPerguntaRequest,
        @RequestPart("arquivo", required = false) arquivo: MultipartFile?,
        principal: Principal
    ) {
        var imagem: ByteArray? = null
        if (arquivo != null && !arquivo.isEmpty) {
            imagem = arquivo.bytes
        }
        service.criarPergunta(request, imagem, principal.name.toInt())

    }

}