package com.provafacil.prova_facil.controller

import com.provafacil.prova_facil.model.request.PerguntasRequest
import com.provafacil.prova_facil.model.request.ProvaRequest
import com.provafacil.prova_facil.service.ProvaVersaoService
import org.springframework.http.HttpHeaders
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*
import java.security.Principal

@RestController
@RequestMapping("api/prova")
class ProvaController(private val versoes: ProvaVersaoService) {

    @PostMapping("/gerar")
    fun gerarProva(@RequestBody request: ProvaRequest, principal: Principal): ResponseEntity<List<PerguntasRequest>> {
        val gerada = versoes.gerar(principal.name.toInt(), request)
        return ResponseEntity.ok().header("X-Prova-Versao", gerada.id.toString()).body(gerada.perguntasLegadas)
    }

    @PostMapping("/avaliacao/pdf", produces = [MediaType.APPLICATION_PDF_VALUE])
    fun gerarPdf(@RequestBody request: ProvaRequest, principal: Principal): ResponseEntity<ByteArray> {
        val gerada = versoes.gerar(principal.name.toInt(), request)
        return respostaPdf(gerada.id, gerada.pdf)
    }

    @GetMapping("/versoes")
    fun listar(@RequestParam(defaultValue = "0") pagina: Int, principal: Principal) =
        versoes.listar(principal.name.toInt(), pagina)

    @GetMapping("/versoes/{id}")
    fun buscar(@PathVariable id: Long, principal: Principal) = versoes.buscar(principal.name.toInt(), id)

    @GetMapping("/versoes/{id}/pdf", produces = [MediaType.APPLICATION_PDF_VALUE])
    fun buscarPdf(@PathVariable id: Long, principal: Principal) =
        respostaPdf(id, versoes.buscarPdf(principal.name.toInt(), id))

    private fun respostaPdf(id: Long, bytes: ByteArray): ResponseEntity<ByteArray> =
        ResponseEntity.ok()
            .contentType(MediaType.APPLICATION_PDF)
            .header("X-Prova-Versao", id.toString())
            .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=prova-$id.pdf")
            .body(bytes)
}
