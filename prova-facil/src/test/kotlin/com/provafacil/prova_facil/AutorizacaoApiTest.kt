package com.provafacil.prova_facil

import com.fasterxml.jackson.databind.ObjectMapper
import com.provafacil.prova_facil.model.*
import com.provafacil.prova_facil.model.enums.NivelDificuldade
import com.provafacil.prova_facil.model.enums.Roles
import com.provafacil.prova_facil.model.enums.TipoPergunta
import com.provafacil.prova_facil.model.enums.UsuarioTipo
import com.provafacil.prova_facil.repository.*
import com.provafacil.prova_facil.security.JwtUtil
import com.provafacil.prova_facil.service.RedefinicaoSenhaService
import jakarta.persistence.EntityManager
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.http.HttpMethod
import org.springframework.http.MediaType
import org.springframework.mock.web.MockMultipartFile
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import org.springframework.transaction.annotation.Transactional
import org.springframework.transaction.PlatformTransactionManager
import org.springframework.transaction.TransactionDefinition
import org.springframework.transaction.support.TransactionTemplate
import org.springframework.security.crypto.password.PasswordEncoder
import java.time.Instant
import java.util.UUID
import java.util.concurrent.Callable
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue

@SpringBootTest(properties = [
    "spring.datasource.url=jdbc:h2:mem:autorizacao;MODE=PostgreSQL;DB_CLOSE_DELAY=-1;INIT=CREATE SCHEMA IF NOT EXISTS provas_db",
    "spring.datasource.driver-class-name=org.h2.Driver",
    "spring.datasource.username=sa",
    "spring.datasource.password=",
    "spring.jpa.hibernate.ddl-auto=create-drop",
    "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect",
    "spring.sql.init.mode=never",
    "spring.mail.host=localhost",
    "email.log-only=true",
    "jwt.secret="
])
@AutoConfigureMockMvc
@Transactional
class AutorizacaoApiTest {
    @Autowired private lateinit var mvc: MockMvc
    @Autowired private lateinit var json: ObjectMapper
    @Autowired private lateinit var jwt: JwtUtil
    @Autowired private lateinit var redefinicao: RedefinicaoSenhaService
    @Autowired private lateinit var entityManager: EntityManager
    @Autowired private lateinit var passwordEncoder: PasswordEncoder
    @Autowired private lateinit var transactionManager: PlatformTransactionManager
    @Autowired private lateinit var escolas: EscolaRepository
    @Autowired private lateinit var usuarios: UsuarioRepository
    @Autowired private lateinit var series: SerieRepository
    @Autowired private lateinit var disciplinas: DisciplinaRepository
    @Autowired private lateinit var assuntos: AssuntoRepository
    @Autowired private lateinit var perguntas: PerguntaRepository
    @Autowired private lateinit var alternativas: AlternativaErradaRepository

    private lateinit var admin: Usuario
    private lateinit var escolaA: Escola
    private lateinit var escolaB: Escola
    private lateinit var contaA: Usuario
    private lateinit var contaB: Usuario
    private lateinit var professorA: Usuario
    private lateinit var professorB: Usuario
    private lateinit var serieA: Serie
    private lateinit var serieB: Serie
    private lateinit var disciplina: Disciplina
    private lateinit var assuntoA: Assunto
    private lateinit var assuntoB: Assunto
    private lateinit var perguntaA: Pergunta
    private lateinit var perguntaB: Pergunta
    private lateinit var alternativaB: AlternativaErrada

    @BeforeEach
    fun preparar() {
        escolaA = escolas.save(Escola(nome = "Escola A", email = "escola-a@example.test", estado = "DF"))
        escolaB = escolas.save(Escola(nome = "Escola B", email = "escola-b@example.test", estado = "GO"))
        contaA = usuario("escola-a", Roles.ESCOLA, escolaA)
        contaB = usuario("escola-b", Roles.ESCOLA, escolaB)
        admin = usuario("admin", Roles.ADMIN)
        serieA = series.save(Serie(nome = "Série A"))
        serieB = series.save(Serie(nome = "Série B"))
        disciplina = disciplinas.save(Disciplina(id = 0, nome = "Matemática"))
        professorA = usuario("professor-a", Roles.USER, escolaA, serieA)
        professorB = usuario("professor-b", Roles.USER, escolaB, serieB)
        assuntoA = assuntos.save(Assunto(nome = "Assunto A", disciplina = disciplina, proprietario = professorA))
        assuntoB = assuntos.save(Assunto(nome = "Assunto B", disciplina = disciplina, proprietario = professorB))
        perguntaA = pergunta(professorA, serieA, assuntoA)
        perguntaB = pergunta(professorB, serieB, assuntoB)
        alternativaB = alternativas.save(AlternativaErrada(texto = "Alternativa B", pergunta = perguntaB))
    }

    @Test
    fun `escolas veem e editam a propria escola e administram apenas professores vinculados`() {
        requisicao(HttpMethod.GET, "/api/escola", statusEsperado = 401)
        requisicao(HttpMethod.GET, "/api/escola", professorA, 403)
        requisicao(HttpMethod.GET, "/api/escola", contaA)
            .andExpect(jsonPath("$.length()").value(1)).andExpect(jsonPath("$[0].id").value(escolaA.id))
        requisicao(HttpMethod.GET, "/api/escola/${contaA.id}", contaA)
        requisicao(HttpMethod.GET, "/api/escola/${contaB.id}", contaA, 404)
        requisicao(HttpMethod.GET, "/api/escola/dados/${escolaA.id}", contaB, 404)
        editarEscola(contaA, escolaA, 200)
        editarEscola(contaA, escolaB, 404)
        editarEscola(contaB, escolaA, 404)
        requisicao(HttpMethod.DELETE, "/api/escola/${escolaA.id}", contaA, 403)
        requisicao(HttpMethod.DELETE, "/api/escola/${escolaA.id}", admin, 409)
        requisicao(HttpMethod.GET, "/api/escola", admin).andExpect(jsonPath("$.length()").value(2))

        requisicao(HttpMethod.GET, "/api/professor", contaA)
            .andExpect(jsonPath("$.length()").value(1)).andExpect(jsonPath("$[0].email").value(professorA.email))
        requisicao(HttpMethod.GET, "/api/professor", contaB)
            .andExpect(jsonPath("$.length()").value(1)).andExpect(jsonPath("$[0].email").value(professorB.email))
        requisicao(HttpMethod.GET, "/api/professor/email/${professorB.email}", contaA, 404)
        requisicao(HttpMethod.PUT, "/api/professor/${professorA.id}", contaA, 204, mapOf("nome" to "Atualizado"))
        requisicao(HttpMethod.PUT, "/api/professor/${professorB.id}", contaA, 404, mapOf("nome" to "Atualizado"))
        requisicao(HttpMethod.DELETE, "/api/professor/${professorA.id}", contaB, 404)
        requisicao(HttpMethod.DELETE, "/api/professor/${admin.id}", contaA, 404)
        requisicao(HttpMethod.GET, "/api/professor", professorA, 403)
        requisicao(HttpMethod.GET, "/api/professor", admin).andExpect(jsonPath("$.length()").value(2))

        val cadastro = mapOf("nome" to "Novo professor", "email" to "novo@example.test", "senha" to "temporaria",
            "disciplina" to listOf(disciplina.id), "serie" to listOf(serieA.id), "escola" to escolaA.id.toString())
        requisicao(HttpMethod.POST, "/api/professor", statusEsperado = 401, body = cadastro)
        requisicao(HttpMethod.POST, "/api/professor", professorA, 403, cadastro)
        requisicao(HttpMethod.POST, "/api/professor", contaB, 404, cadastro)
        requisicao(HttpMethod.POST, "/api/professor", contaA, 201, cadastro)
        val novo = usuarios.findByEmailIgnoreCase("novo@example.test")!!
        requisicao(HttpMethod.DELETE, "/api/professor/${novo.id}", contaA, 204)
    }

    @Test
    fun `professores isolam questoes alternativas e assuntos mesmo com disciplina em comum`() {
        requisicao(HttpMethod.GET, "/api/perguntas", professorA)
            .andExpect(jsonPath("$.length()").value(1))
            .andExpect(jsonPath("$[0].serie.professores").doesNotExist())
        requisicao(HttpMethod.GET, "/api/perguntas/${perguntaA.id}", professorA)
        requisicao(HttpMethod.GET, "/api/perguntas/${perguntaA.id}", professorB, 404)
        requisicao(HttpMethod.GET, "/api/perguntas/${perguntaA.id}", contaA, 403)
        requisicao(HttpMethod.PUT, "/api/perguntas", professorA, 404, edicao(perguntaB, serieB, assuntoB))
        requisicao(HttpMethod.PUT, "/api/perguntas", professorA, 404, edicao(perguntaA, serieB, assuntoA))
        requisicao(HttpMethod.PUT, "/api/perguntas", professorA, 404, edicao(perguntaA, serieA, assuntoB))
        requisicao(HttpMethod.PUT, "/api/perguntas", professorA, 200, edicao(perguntaA, serieA, assuntoA))
        requisicao(HttpMethod.DELETE, "/api/perguntas/${perguntaB.id}", professorA, 404)
        requisicao(HttpMethod.DELETE, "/api/perguntas/${perguntaA.id}", professorA)

        val alternativa = mapOf("id" to alternativaB.id, "idPergunta" to perguntaB.id, "texto" to "Alteração")
        requisicao(HttpMethod.PUT, "/api/alternativa-errada/${alternativaB.id}", professorA, 404, alternativa)
        requisicao(HttpMethod.PUT, "/api/alternativa-errada/${alternativaB.id}", professorB, 204, alternativa)
        requisicao(HttpMethod.DELETE, "/api/alternativa-errada/${alternativaB.id}", professorA, 404)
        requisicao(HttpMethod.POST, "/api/alternativa-errada", professorA, 404, alternativa)

        requisicao(HttpMethod.GET, "/api/assunto", professorA)
            .andExpect(jsonPath("$.length()").value(1)).andExpect(jsonPath("$[0].nome").value(assuntoA.nome))
        requisicao(HttpMethod.GET, "/api/disciplina")
            .andExpect(jsonPath("$[0].assuntos.length()").value(0))
        requisicao(HttpMethod.GET, "/api/disciplina/professor", professorB)
            .andExpect(jsonPath("$[0].assuntos.length()").value(1))
            .andExpect(jsonPath("$[0].assuntos[0].nome").value(assuntoB.nome))
        requisicao(HttpMethod.GET, "/api/assunto/${assuntoB.id}", professorA, 404)
        val edicaoAssunto = mapOf("nome" to "Editado", "disciplinaId" to disciplina.id)
        requisicao(HttpMethod.PUT, "/api/assunto/${assuntoB.id}", professorA, 404, edicaoAssunto)
        requisicao(HttpMethod.PUT, "/api/assunto/${assuntoA.id}", professorA, 204, edicaoAssunto)
        requisicao(HttpMethod.DELETE, "/api/assunto/${assuntoA.id}", professorB, 404)
        requisicao(HttpMethod.DELETE, "/api/assunto/${assuntoA.id}", professorA)
    }

    @Test
    fun `catalogo de series e publico mas alteracao global e somente administrativa`() {
        requisicao(HttpMethod.GET, "/api/serie").andExpect(jsonPath("$.length()").value(2))
        requisicao(HttpMethod.GET, "/api/serie/professor", statusEsperado = 401)
        requisicao(HttpMethod.GET, "/api/serie/professor", contaA, 403)
        requisicao(HttpMethod.GET, "/api/serie/professor", professorA)
            .andExpect(jsonPath("$.length()").value(1)).andExpect(jsonPath("$[0].nome").value(serieA.nome))
        requisicao(HttpMethod.GET, "/api/serie/${serieB.id}", professorA, 404)
        requisicao(HttpMethod.PUT, "/api/serie/${serieA.id}", professorA, 403, mapOf("nome" to "Editada"))
        requisicao(HttpMethod.DELETE, "/api/serie/${serieB.id}", professorB, 403)
        requisicao(HttpMethod.POST, "/api/serie/professor", professorA, 201, mapOf("serie" to listOf(serieB.id)))
        requisicao(HttpMethod.GET, "/api/serie/${serieB.id}", professorA)
        requisicao(HttpMethod.POST, "/api/serie", admin, 201, mapOf("nome" to "Série do catálogo"))
        requisicao(HttpMethod.GET, "/api/serie/${serieA.id}", admin)
    }

    @Test
    fun `assunto legado permanece legivel apenas para quem ja o usa`() {
        val legado = assuntos.save(Assunto(nome = "Legado", disciplina = disciplina))
        pergunta(professorA, serieA, legado)
        requisicao(HttpMethod.GET, "/api/assunto/${legado.id}", professorA)
            .andExpect(jsonPath("$.editavel").value(false))
        requisicao(HttpMethod.GET, "/api/assunto/${legado.id}", professorB, 404)
        requisicao(HttpMethod.PUT, "/api/assunto/${legado.id}", professorA, 404,
            mapOf("nome" to "Alterado", "disciplinaId" to disciplina.id))
        requisicao(HttpMethod.DELETE, "/api/assunto/${legado.id}", professorA, 404)
    }

    @Test
    fun `credenciais de redefinicao nao autorizam acesso e prova valida seus vinculos`() {
        mvc.perform(request(HttpMethod.GET, "/api/professor")
            .header("Authorization", "Bearer ${redefinicao.emitir(contaA.id)}"))
            .andExpect(status().isUnauthorized)
        requisicao(HttpMethod.POST, "/api/professor/reset/${jwt.generateToken(professorA.id)}",
            statusEsperado = 401, body = mapOf("senha" to "SenhaLonga123!"))
        val prova = mapOf("totalQuestoes" to 1, "facil" to 1, "medio" to 0, "dificil" to 0,
            "nota" to 10, "serie" to serieA.id, "disciplina" to disciplina.id, "assunto" to listOf(assuntoB.id))
        requisicao(HttpMethod.POST, "/api/prova/gerar", professorA, 404, prova)
        requisicao(HttpMethod.POST, "/api/prova/avaliacao/pdf", professorA, 404, prova)
        requisicao(HttpMethod.POST, "/api/prova/gerar", professorA, 200, prova + ("assunto" to listOf(assuntoA.id)))
            .andExpect(jsonPath("$[0].id").value(perguntaA.id.toInt()))
    }

    @Test
    fun `link mais recente e consumido uma unica vez e a senha permanece depois de uma repeticao`() {
        val substituido = redefinicao.emitir(professorA.id)!!
        val token = redefinicao.emitir(professorA.id)!!
        entityManager.refresh(professorA)
        assertEquals(64, professorA.resetTokenHash?.length)
        assertFalse(token == professorA.resetTokenHash)
        assertTrue(professorA.resetTokenExpiresAt!!.isBefore(Instant.now().plusSeconds(601)))

        requisicao(HttpMethod.POST, "/api/professor/reset/$substituido",
            statusEsperado = 401, body = mapOf("senha" to "SenhaSubstituida123!"))
        requisicao(HttpMethod.POST, "/api/professor/reset/$token",
            statusEsperado = 400, body = mapOf("senha" to "curta"))
        requisicao(HttpMethod.POST, "/api/professor/reset/$token", body = mapOf("senha" to "SenhaValida123!"))
        requisicao(HttpMethod.POST, "/api/professor/reset/$token",
            statusEsperado = 401, body = mapOf("senha" to "SenhaRepeticao123!"))
        entityManager.refresh(professorA)
        assertTrue(passwordEncoder.matches("SenhaValida123!", professorA.senha))
        assertNull(professorA.resetTokenHash)
        assertNull(professorA.resetTokenExpiresAt)
    }

    @Test
    fun `link vencido nao altera a senha`() {
        val token = redefinicao.emitir(professorA.id)!!
        entityManager.refresh(professorA)
        usuarios.registrarTokenDeSenha(professorA.id, professorA.resetTokenHash!!, Instant.now().minusSeconds(1))
        requisicao(HttpMethod.POST, "/api/professor/reset/$token",
            statusEsperado = 401, body = mapOf("senha" to "SenhaExpirada123!"))
        entityManager.refresh(professorA)
        assertEquals("fixture", professorA.senha)
    }

    @Test
    fun `duas requisicoes simultaneas so permitem uma troca`() {
        // A conta exclusiva deste teste precisa estar gravada para ambas as requisições.
        val transacao = TransactionTemplate(transactionManager).apply {
            propagationBehavior = TransactionDefinition.PROPAGATION_REQUIRES_NEW
        }
        val id = transacao.execute { usuario("concorrencia-${UUID.randomUUID()}", Roles.USER).id }!!
        val token = transacao.execute { redefinicao.emitir(id) }!!
        val executor = Executors.newFixedThreadPool(2)
        val inicio = CountDownLatch(1)
        try {
            val tentativas = listOf("SenhaConcorrenteA123!", "SenhaConcorrenteB123!").map { senha ->
                executor.submit(Callable {
                    check(inicio.await(5, TimeUnit.SECONDS))
                    val resposta = mvc.perform(request(HttpMethod.POST, "/api/professor/reset/$token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsBytes(mapOf("senha" to senha)))).andReturn().response
                    senha to resposta.status
                })
            }
            inicio.countDown()
            val resultados = tentativas.map { it.get(10, TimeUnit.SECONDS) }
            assertEquals(listOf(200, 401), resultados.map { it.second }.sorted())
            val senhaVencedora = resultados.single { it.second == 200 }.first
            assertTrue(passwordEncoder.matches(senhaVencedora, usuarios.findById(id).orElseThrow().senha))
        } finally {
            executor.shutdownNow()
            transacao.executeWithoutResult { usuarios.deleteById(id) }
        }
    }

    @Test
    fun `texto base conserva tres questoes em ordem e pode ser reaberto e reordenado`() {
        val questoes = List(3) { pergunta(professorA, serieA, assuntoA).id }
        val rota = "/api/perguntas/textos-base"
        val cadastro = mapOf("titulo" to "Leitura", "texto" to "Texto compartilhado\nSegunda linha", "questaoIds" to questoes)
        val resposta = requisicao(HttpMethod.POST, rota, professorA, 201, cadastro).andReturn().response
        val id = json.readTree(resposta.contentAsByteArray)["id"].asLong()

        entityManager.flush()
        entityManager.clear()
        requisicao(HttpMethod.GET, "$rota/$id", professorA)
            .andExpect(jsonPath("$.questaoIds.length()").value(3))
            .andExpect(jsonPath("$.questaoIds[0]").value(questoes[0].toInt()))
            .andExpect(jsonPath("$.texto").value(cadastro["texto"]))
        requisicao(HttpMethod.GET, rota, professorA)
            .andExpect(jsonPath("$[0].totalQuestoes").value(3))
        requisicao(HttpMethod.GET, "$rota/$id", professorB, 404)
        requisicao(HttpMethod.PUT, "$rota/$id", professorB, 404, cadastro)
        requisicao(HttpMethod.GET, rota, professorB).andExpect(jsonPath("$.length()").value(0))

        val novaOrdem = listOf(questoes[2], questoes[0], questoes[1])
        requisicao(HttpMethod.PUT, "$rota/$id", professorA, 200, cadastro + ("questaoIds" to novaOrdem))
        entityManager.flush()
        entityManager.clear()
        val reaberto = requisicao(HttpMethod.GET, "$rota/$id", professorA).andReturn().response
        assertEquals(novaOrdem, json.readTree(reaberto.contentAsByteArray)["questaoIds"].map { it.asLong() })
        val banco = requisicao(HttpMethod.GET, "$rota/questoes", professorA).andReturn().response
        val questoesDoBanco = json.readTree(banco.contentAsByteArray)
        val avulsa = questoesDoBanco.first { it["id"].asLong() == perguntaA.id }.path("textoBaseId")
        assertTrue(avulsa.isMissingNode || avulsa.isNull)
        val vinculada = questoesDoBanco.first { it["id"].asLong() == questoes[0] }
        assertEquals(id, vinculada["textoBaseId"].asLong())
        requisicao(HttpMethod.GET, "/api/perguntas/${perguntaA.id}", professorA)
    }

    @Test
    fun `gera prova e exporta pdf com tres questoes vinculadas na ordem gravada`() {
        val ids = List(3) { pergunta(professorA, serieA, assuntoA).id }.reversed()
        requisicao(HttpMethod.POST, "/api/perguntas/textos-base", professorA, 201,
            mapOf("titulo" to "Leitura", "texto" to "Texto compartilhado", "questaoIds" to ids))
        entityManager.flush()
        entityManager.clear()

        val pedido = mapOf("totalQuestoes" to 3, "facil" to 3, "medio" to 0, "dificil" to 0,
            "nota" to 10, "serie" to serieA.id, "disciplina" to disciplina.id, "assunto" to listOf(assuntoA.id))
        val sorteio = requisicao(HttpMethod.POST, "/api/prova/gerar", professorA, body = pedido).andReturn().response
        assertEquals(ids, json.readTree(sorteio.contentAsByteArray).map { it["id"].asLong() })
        val versao = sorteio.getHeader("X-Prova-Versao")
        requisicao(HttpMethod.GET, "/api/prova/versoes/$versao", professorA)
            .andExpect(jsonPath("$.questoes.length()").value(3))

        val pdf = requisicao(HttpMethod.POST, "/api/prova/avaliacao/pdf", professorA, body = pedido).andReturn().response
        assertEquals(MediaType.APPLICATION_PDF_VALUE, pdf.contentType)
        assertEquals("%PDF-", pdf.contentAsByteArray.copyOf(5).toString(Charsets.US_ASCII))
    }

    @Test
    fun `reabre pdf e gabarito originais depois de editar o banco e gerar outra versao`() {
        val bloco = List(3) { pergunta(professorA, serieA, assuntoA) }
        bloco[0].respostaCorreta = "Resposta original"
        bloco[0].alternativasErradas.add(AlternativaErrada(texto = "Distrator original", pergunta = bloco[0]))
        bloco[2].tipo = TipoPergunta.DISSERTATIVA
        bloco[2].respostaCorreta = "Resposta discursiva"
        val ids = bloco.map { it.id }
        val rotaTextos = "/api/perguntas/textos-base"
        val texto = mapOf("titulo" to "Texto original", "texto" to "Primeiro texto", "questaoIds" to ids)
        val textoId = json.readTree(requisicao(HttpMethod.POST, rotaTextos, professorA, 201, texto)
            .andReturn().response.contentAsByteArray)["id"].asLong()
        entityManager.flush()
        entityManager.clear()

        val pedido = mapOf("totalQuestoes" to 3, "facil" to 3, "medio" to 0, "dificil" to 0,
            "nota" to 10, "serie" to serieA.id, "disciplina" to disciplina.id, "assunto" to listOf(assuntoA.id))
        val primeira = requisicao(HttpMethod.POST, "/api/prova/avaliacao/pdf", professorA, body = pedido).andReturn().response
        val versao1 = primeira.getHeader("X-Prova-Versao")!!.toLong()
        entityManager.clear()
        val historico = "/api/prova/versoes"
        val dadosOriginais = json.readTree(requisicao(HttpMethod.GET, "$historico/$versao1", professorA)
            .andReturn().response.contentAsByteArray)
        val questoes = dadosOriginais["questoes"]
        assertEquals(ids, questoes.map { it["perguntaId"].asLong() })
        assertEquals(listOf(1, 2, 3), questoes.map { it["numero"].asInt() })
        assertEquals(1, questoes.map { it["grupoImpressao"].asText() }.toSet().size)
        assertTrue(questoes[0]["textoBase"].asText().contains("Primeiro texto"))
        assertEquals(1, questoes.count { !it["textoBase"].isNull })
        val resposta = questoes[0]["alternativaCorreta"].asInt()
        assertEquals("Resposta original", questoes[0]["alternativas"][resposta - 1].asText())
        assertTrue(questoes[2]["alternativaCorreta"].isNull)
        assertEquals("Resposta discursiva", questoes[2]["respostaCorreta"].asText())

        requisicao(HttpMethod.PUT, "$rotaTextos/$textoId", professorA, body = texto + mapOf(
            "texto" to "Texto editado", "questaoIds" to ids.reversed()
        ))
        perguntas.findById(ids.first()).orElseThrow().respostaCorreta = "Resposta editada"
        entityManager.flush()
        entityManager.clear()
        val segunda = requisicao(HttpMethod.POST, "/api/prova/avaliacao/pdf", professorA, body = pedido).andReturn().response
        val versao2 = segunda.getHeader("X-Prova-Versao")!!.toLong()
        val novosDados = json.readTree(requisicao(HttpMethod.GET, "$historico/$versao2", professorA)
            .andReturn().response.contentAsByteArray)["questoes"]
        assertEquals(ids.reversed(), novosDados.map { it["perguntaId"].asLong() })
        assertTrue(novosDados[0]["textoBase"].asText().contains("Texto editado"))
        assertEquals("Resposta editada", novosDados[2]["respostaCorreta"].asText())

        val reaberta = requisicao(HttpMethod.GET, "$historico/$versao1", professorA).andReturn().response
        assertEquals(dadosOriginais, json.readTree(reaberta.contentAsByteArray))
        val pdfReaberto = requisicao(HttpMethod.GET, "$historico/$versao1/pdf", professorA).andReturn().response
        assertTrue(primeira.contentAsByteArray.contentEquals(pdfReaberto.contentAsByteArray))
        requisicao(HttpMethod.GET, historico, professorA)
            .andExpect(jsonPath("$.versoes.length()").value(2))
            .andExpect(jsonPath("$.versoes[0].id").value(versao2.toInt()))
            .andExpect(jsonPath("$.temProxima").value(false))
        requisicao(HttpMethod.GET, historico, professorB).andExpect(jsonPath("$.versoes.length()").value(0))
        requisicao(HttpMethod.GET, "$historico/$versao1", professorB, 404)
        requisicao(HttpMethod.GET, "$historico/$versao1/pdf", professorB, 404)
    }

    @Test
    fun `texto base rejeita questoes de outro professor repetidas ou ja vinculadas`() {
        val rota = "/api/perguntas/textos-base"
        val cadastro = mapOf("titulo" to "Leitura", "texto" to "Texto compartilhado")
        requisicao(HttpMethod.POST, rota, professorA, 404, cadastro + ("questaoIds" to listOf(perguntaB.id)))
        requisicao(HttpMethod.POST, rota, professorA, 400, cadastro + ("questaoIds" to listOf(perguntaA.id, perguntaA.id)))
        val resposta = requisicao(HttpMethod.POST, rota, professorA, 201,
            cadastro + ("questaoIds" to listOf(perguntaA.id))).andReturn().response
        val id = json.readTree(resposta.contentAsByteArray)["id"].asLong()
        requisicao(HttpMethod.POST, rota, professorA, 409, cadastro + ("questaoIds" to listOf(perguntaA.id)))

        requisicao(HttpMethod.PUT, "$rota/$id", professorA, 200, cadastro + ("questaoIds" to emptyList<Long>()))
        entityManager.flush()
        entityManager.clear()
        requisicao(HttpMethod.GET, "$rota/$id", professorA)
            .andExpect(jsonPath("$.questaoIds.length()").value(0))
        requisicao(HttpMethod.POST, rota, professorA, 201, cadastro + ("questaoIds" to listOf(perguntaA.id)))
    }

    @Test
    fun `escola substitui e remove vinculos apenas dos proprios professores`() {
        val novaDisciplina = disciplinas.save(Disciplina(id = 0, nome = "Ciências"))
        val rota = "/api/professor/${professorA.id}"
        val vinculos = mapOf("disciplinaIds" to listOf(novaDisciplina.id), "serieIds" to listOf(serieB.id))
        requisicao(HttpMethod.PUT, rota, professorA, 403, vinculos)
        requisicao(HttpMethod.PUT, rota, contaB, 404, vinculos)
        requisicao(HttpMethod.PUT, rota, contaA, 204, vinculos)
        entityManager.flush()
        entityManager.clear()

        requisicao(HttpMethod.GET, "/api/professor", contaA)
            .andExpect(jsonPath("$.length()").value(1))
            .andExpect(jsonPath("$[0].ativo").value(true))
            .andExpect(jsonPath("$[0].disciplinas.length()").value(1))
            .andExpect(jsonPath("$[0].disciplinas[0].codigo").value(novaDisciplina.id.toInt()))
            .andExpect(jsonPath("$[0].series.length()").value(1))
            .andExpect(jsonPath("$[0].series[0].id").value(serieB.id.toInt()))
        requisicao(HttpMethod.GET, "/api/professor", contaB)
            .andExpect(jsonPath("$[0].disciplinas[0].codigo").value(disciplina.id.toInt()))

        requisicao(HttpMethod.PUT, rota, contaA, 204, mapOf("disciplinaIds" to emptyList<Long>(), "serieIds" to emptyList<Long>()))
        entityManager.flush()
        entityManager.clear()
        requisicao(HttpMethod.GET, "/api/professor", contaA)
            .andExpect(jsonPath("$[0].disciplinas.length()").value(0))
            .andExpect(jsonPath("$[0].series.length()").value(0))
        requisicao(HttpMethod.PUT, rota, contaA, 404, mapOf("serieIds" to listOf(Long.MAX_VALUE)))
    }

    @Test
    fun `bloqueio revoga sessao e link de senha e reativacao exige novo login`() {
        val senha = "SenhaValida123!"
        professorA.senha = passwordEncoder.encode(senha)
        entityManager.flush()
        val login = mapOf("email" to professorA.email, "password" to senha)
        val tokenAntigo = requisicao(HttpMethod.POST, "/login", body = login)
            .andReturn().response.getHeader("Authorization")!!
        val linkAntigo = redefinicao.emitir(professorA.id)!!
        val rota = "/api/professor/${professorA.id}/acesso"
        val bloqueio = mapOf("ativo" to false)
        requisicao(HttpMethod.PUT, rota, contaB, 404, bloqueio)
        requisicao(HttpMethod.PUT, rota, professorA, 403, bloqueio)
        requisicao(HttpMethod.PUT, rota, contaA, 422, emptyMap<String, Boolean>())
        requisicao(HttpMethod.PUT, rota, contaA, 204, bloqueio)
        entityManager.flush()
        entityManager.clear()

        requisicao(HttpMethod.GET, "/api/professor", contaA).andExpect(jsonPath("$[0].ativo").value(false))
        requisicao(HttpMethod.POST, "/login", statusEsperado = 401, body = login)
        assertNull(redefinicao.emitir(professorA.id))
        requisicao(HttpMethod.POST, "/api/professor/reset/$linkAntigo", statusEsperado = 401, body = mapOf("senha" to senha))
        mvc.perform(request(HttpMethod.GET, "/api/perguntas").header("Authorization", tokenAntigo))
            .andExpect(status().isUnauthorized)
        requisicao(HttpMethod.GET, "/api/perguntas", professorB)

        requisicao(HttpMethod.PUT, rota, contaA, 204, mapOf("ativo" to true))
        entityManager.flush()
        entityManager.clear()
        requisicao(HttpMethod.GET, "/api/professor", contaA).andExpect(jsonPath("$[0].ativo").value(true))
        mvc.perform(request(HttpMethod.GET, "/api/perguntas").header("Authorization", tokenAntigo))
            .andExpect(status().isUnauthorized)
        val tokenNovo = requisicao(HttpMethod.POST, "/login", body = login)
            .andReturn().response.getHeader("Authorization")!!
        mvc.perform(request(HttpMethod.GET, "/api/perguntas").header("Authorization", tokenNovo))
            .andExpect(status().isOk)
    }

    private fun requisicao(metodo: HttpMethod, rota: String, autor: Usuario? = null,
                           statusEsperado: Int = 200, body: Any? = null) =
        mvc.perform(request(metodo, rota).apply {
            autor?.let { header("Authorization", "Bearer ${jwt.generateToken(it.id)}") }
            body?.let { contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsBytes(it)) }
        }).andExpect(status().`is`(statusEsperado))

    private fun editarEscola(autor: Usuario, escola: Escola, esperado: Int) =
        mvc.perform(multipart("/api/escola/${escola.id}")
            .file(MockMultipartFile("request", "", "application/json", json.writeValueAsBytes(
                mapOf("nome" to escola.nome, "email" to escola.email, "estado" to "SP"))))
            .header("Authorization", "Bearer ${jwt.generateToken(autor.id)}"))
            .andExpect(status().`is`(esperado))

    private fun edicao(pergunta: Pergunta, serie: Serie, assunto: Assunto) =
        mapOf("id" to pergunta.id, "enunciado" to "Editada", "tipo" to 1, "nivel" to "FACIL",
            "serie" to serie.id, "assunto" to assunto.id)

    private fun usuario(nome: String, papel: Roles, escola: Escola? = null, serie: Serie? = null): Usuario =
        usuarios.save(Usuario(nome = nome, email = "$nome@example.test", senha = "fixture",
            roles = mutableSetOf(papel), tipo = if (papel == Roles.ESCOLA) UsuarioTipo.ESCOLA else UsuarioTipo.PROFESSOR,
            escola = escola, series = listOfNotNull(serie).toMutableSet(),
            disciplinas = if (serie == null) mutableSetOf() else mutableSetOf(disciplina)))

    private fun pergunta(professor: Usuario, serie: Serie, assunto: Assunto): Pergunta =
        perguntas.save(Pergunta(enunciado = "Pergunta de ${professor.nome}", tipo = TipoPergunta.MULTIPLAESCOLHA,
            respostaCorreta = "Correta", nivel = NivelDificuldade.FACIL, serie = serie, assunto = assunto, usuario = professor))
}
