package com.provafacil.prova_facil.service

import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import com.provafacil.prova_facil.controller.ProvaController
import com.provafacil.prova_facil.exceptions.ControllerAdvice
import com.provafacil.prova_facil.exceptions.NotFoundException
import com.provafacil.prova_facil.model.Assunto
import com.provafacil.prova_facil.model.Disciplina
import com.provafacil.prova_facil.model.Pergunta
import com.provafacil.prova_facil.model.ProvaVersao
import com.provafacil.prova_facil.model.Serie
import com.provafacil.prova_facil.model.TextoBase
import com.provafacil.prova_facil.model.Usuario
import com.provafacil.prova_facil.model.enums.NivelDificuldade
import com.provafacil.prova_facil.model.enums.NivelDificuldade.*
import com.provafacil.prova_facil.model.enums.TipoPergunta
import com.provafacil.prova_facil.model.enums.UsuarioTipo
import com.provafacil.prova_facil.model.request.ProvaRequest
import com.provafacil.prova_facil.repository.PerguntaRepository
import com.provafacil.prova_facil.repository.ProvaVersaoRepository
import net.sf.jasperreports.engine.JRPrintElement
import net.sf.jasperreports.engine.JRPrintFrame
import net.sf.jasperreports.engine.JRPrintText
import net.sf.jasperreports.engine.JasperCompileManager
import net.sf.jasperreports.engine.JasperExportManager
import net.sf.jasperreports.engine.JasperFillManager
import net.sf.jasperreports.engine.data.JRBeanCollectionDataSource
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import org.mockito.Mockito.*
import org.springframework.core.io.DefaultResourceLoader
import org.springframework.data.repository.query.parser.PartTree
import org.springframework.http.MediaType
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.*
import org.springframework.test.web.servlet.setup.MockMvcBuilders

class ProvaSorteioTest {
    private val professor = Usuario(id = 1, nome = "Ana", email = "ana@example.com", senha = "", tipo = UsuarioTipo.PROFESSOR)
    private val serie = Serie(id = 2, nome = "6º ano")
    private val disciplina = Disciplina(id = 3, nome = "Matemática")
    private val fracoes = Assunto(id = 4, nome = "Frações", disciplina = disciplina)
    private val geometria = Assunto(id = 5, nome = "Geometria", disciplina = disciplina)
    private val perguntas = mock(PerguntaRepository::class.java)
    private val series = mock(SerieService::class.java)
    private val disciplinas = mock(DisciplinaService::class.java)
    private val assuntos = mock(AssuntoService::class.java)
    private val prova = ProvaService(perguntas, series, assuntos, disciplinas)
    private val mapper = jacksonObjectMapper().findAndRegisterModules()
    private val versoes = mock(ProvaVersaoRepository::class.java)
    private val mvc = MockMvcBuilders.standaloneSetup(
        ProvaController(ProvaVersaoService(prova, versoes, mapper, DefaultResourceLoader()))
    )
        .setControllerAdvice(ControllerAdvice())
        .setMessageConverters(MappingJackson2HttpMessageConverter(mapper))
        .build()

    @BeforeEach
    fun configurarVinculos() {
        `when`(versoes.save(any(ProvaVersao::class.java)))
            .thenAnswer { it.getArgument(0) }
        `when`(series.buscarSerieVinculada(serie.id, professor.id)).thenReturn(serie)
        `when`(disciplinas.buscarDisciplinaVinculada(disciplina.id, professor.id)).thenReturn(disciplina)
        `when`(disciplinas.buscarDisciplinaPorId(disciplina.id)).thenReturn(disciplina)
        `when`(assuntos.buscarAssuntoPorId(fracoes.id, professor.id)).thenReturn(fracoes)
        `when`(assuntos.buscarAssuntoPorId(geometria.id, professor.id)).thenReturn(geometria)
    }

    @Test
    fun `sorteia o total e as cotas sobre os assuntos sem repetir IDs`() {
        val primeira = pergunta(1, FACIL, fracoes)
        definirQuestoes(primeira, primeira, pergunta(2, FACIL, geometria), pergunta(3, MEDIO, geometria),
            pergunta(4, MEDIO, fracoes), pergunta(5, DIFICIL, fracoes))

        val resposta = chamar("/gerar", corpo(), MediaType.APPLICATION_JSON)
            .andExpect(status().isOk)
            .andReturn().response.contentAsByteArray
        val questoes = mapper.readTree(resposta).toList()

        assertEquals(4, questoes.size)
        assertEquals(4, questoes.map { it["id"].asLong() }.toSet().size)
        assertEquals(mapOf("FACIL" to 2, "MEDIO" to 1, "DIFICIL" to 1), questoes.groupingBy { it["nivel"].asText() }.eachCount())
        assertEquals(setOf(fracoes.id, geometria.id), questoes.map { it["assunto"]["id"].asLong() }.toSet())
        verify(assuntos).buscarAssuntoPorId(fracoes.id, professor.id)
        verify(perguntas).findByUsuarioIdAndSerieIdAndAssuntoDisciplinaIdAndAssuntoIdIn(
            professor.id, serie.id, disciplina.id, setOf(fracoes.id, geometria.id)
        )
    }

    @Test
    fun `entrega ao PDF somente as questoes das dificuldades solicitadas`() {
        definirQuestoes(pergunta(1, FACIL, fracoes), pergunta(2, FACIL, geometria), pergunta(3, MEDIO, geometria))
        val requisicao = mapper.readValue(corpo(total = "2", medio = "0", dificil = "0"), ProvaRequest::class.java)

        val questoes = prova.sortearProva(professor.id, requisicao).prova.perguntas

        assertEquals(2, questoes.size)
        assertEquals(setOf("Questão 1", "Questão 2"), questoes.map { it.enunciado }.toSet())
    }

    @Test
    fun `sorteia bloco misto em tres vagas e completa com questao avulsa`() {
        val bloco = blocoMisto()
        val avulsa = pergunta(4, FACIL, geometria)
        definirQuestoes(bloco[1], avulsa, bloco[2], bloco[0])
        definirBlocos(bloco)

        val resposta = chamar("/gerar", corpo(), MediaType.APPLICATION_JSON)
            .andExpect(status().isOk)
            .andReturn().response.contentAsByteArray
        val questoes = mapper.readTree(resposta).toList()
        val ids = questoes.map { it["id"].asLong() }

        assertEquals(setOf(1L, 2L, 3L, 4L), ids.toSet())
        assertEquals(4, ids.size)
        assertTrue(ids.windowed(3).contains(listOf(1L, 2L, 3L)))
        assertEquals(mapOf("FACIL" to 2, "MEDIO" to 1, "DIFICIL" to 1), questoes.groupingBy { it["nivel"].asText() }.eachCount())
    }

    @Test
    fun `descarta bloco quando parte das questoes esta fora dos filtros`() {
        val bloco = blocoMisto()
        definirQuestoes(bloco[0], bloco[1])
        definirBlocos(bloco)

        chamar("/gerar", corpo(total = "2", facil = "1", medio = "1", dificil = "0"), MediaType.APPLICATION_JSON)
            .andExpect(status().isBadRequest)
            .andExpect(jsonPath("$.internalCode").value("QUESTOES_INSUFICIENTES"))
    }

    @Test
    fun `rejeita cotas que so seriam possiveis fracionando um bloco`() {
        val bloco = blocoMisto()
        definirQuestoes(*bloco.toTypedArray())
        definirBlocos(bloco)

        chamar("/gerar", corpo(total = "2", facil = "1", medio = "1", dificil = "0"), MediaType.APPLICATION_JSON)
            .andExpect(status().isBadRequest)
            .andExpect(jsonPath("$.internalCode").value("COTAS_INCOMPATIVEIS_COM_BLOCOS"))
    }

    @Test
    fun `encontra cotas exatas mesmo quando um bloco elegivel torna a combinacao inviavel`() {
        val bloco = blocoMisto()
        val outroTexto = TextoBase(11, "Outro texto", "Conteúdo", professor)
        val distrator = bloco.take(2).mapIndexed { indice, pergunta ->
            pergunta.copy(id = 10L + indice, textoBase = outroTexto)
        }
        val avulsa = pergunta(4, FACIL, geometria)
        definirQuestoes(*(bloco + distrator + avulsa).toTypedArray())
        definirBlocos(bloco, distrator)

        val requisicao = mapper.readValue(corpo(), ProvaRequest::class.java)
        val sorteadas = prova.sortearProva(professor.id, requisicao).prova.perguntas

        assertEquals(setOf(1L, 2L, 3L, 4L), sorteadas.map { it.id }.toSet())
    }

    @Test
    fun `imprime texto uma vez seguido das questoes numeradas e em ordem`() {
        val bloco = blocoMisto()
        definirQuestoes(*(bloco + pergunta(4, FACIL, geometria).copy(enunciado = "Enunciado avulso")).toTypedArray())
        definirBlocos(bloco)
        val requisicao = mapper.readValue(corpo(), ProvaRequest::class.java)
        val provaGerada = prova.sortearProva(professor.id, requisicao).prova
        val modelo = javaClass.getResourceAsStream("/relatoriosjasper/prova.jrxml")!!.use {
            JasperCompileManager.compileReport(it)
        }
        val impressao = JasperFillManager.fillReport(modelo, mutableMapOf<String, Any>(), JRBeanCollectionDataSource(provaGerada.perguntas))
        val pdf = JasperExportManager.exportReportToPdf(impressao)
        val textos = impressao.pages.flatMap { textosImpressos(it.elements) }
        val inicioDoBloco = textos.indexOfFirst { it.contains("Texto para leitura") }
        val marcadores = textos.filter { it.startsWith("Questão ") }
        val enunciados = textos.drop(inicioDoBloco + 1).filter { it.startsWith("Enunciado ") }

        assertEquals("%PDF-", pdf.copyOf(5).toString(Charsets.US_ASCII))
        assertEquals(1, textos.count { it.contains("Texto para leitura") })
        assertEquals(1, textos.count { it.contains("Conteúdo compartilhado") })
        assertEquals((1..4).map { "Questão $it" }, marcadores)
        assertEquals(listOf("Enunciado A", "Enunciado B", "Enunciado C"), enunciados.take(3))
        assertTrue(textos.getOrNull(inicioDoBloco + 1)?.startsWith("Questão ") == true)
    }

    @Test
    fun `rota de PDF retorna falta por dificuldade mesmo com excesso em outro nivel`() {
        val unicaFacil = pergunta(1, FACIL, fracoes)
        definirQuestoes(unicaFacil, unicaFacil, pergunta(2, MEDIO, geometria),
            pergunta(3, MEDIO, fracoes), pergunta(4, MEDIO, fracoes))

        chamar("/avaliacao/pdf", corpo(), MediaType.APPLICATION_PDF)
            .andExpect(status().isBadRequest)
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
            .andExpect(jsonPath("$.internalCode").value("QUESTOES_INSUFICIENTES"))
            .andExpect { resultado ->
                val mensagem = mapper.readTree(resultado.response.contentAsByteArray)["message"].asText()
                assertTrue(mensagem.contains("pedido de 2, disponibilidade de 1"))
                assertTrue(mensagem.contains("pedido de 1, disponibilidade de 0"))
            }
    }

    @ParameterizedTest
    @ValueSource(strings = ["3,2,1,1", "4,4,-1,1", "0,0,0,0", "4,1.5,1.5,1", "1,2147483647,2147483647,3"])
    fun `rejeita cotas invalidas antes da consulta`(valores: String) {
        val (total, facil, medio, dificil) = valores.split(",")
        chamar("/gerar", corpo(total, facil, medio, dificil), MediaType.APPLICATION_JSON)
            .andExpect(status().isBadRequest)
            .andExpect(jsonPath("$.internalCode").value("COTAS_INVALIDAS"))
        verifyNoInteractions(perguntas)
    }

    @Test
    fun `recusa filtros fora dos vinculos do professor ou da disciplina`() {
        `when`(series.buscarSerieVinculada(9, professor.id))
            .thenAnswer { throw NotFoundException("Série não encontrada", "404") }
        `when`(disciplinas.buscarDisciplinaVinculada(9, professor.id))
            .thenAnswer { throw NotFoundException("Disciplina não encontrada", "404") }
        `when`(assuntos.buscarAssuntoPorId(geometria.id, professor.id))
            .thenReturn(geometria.copy(disciplina = Disciplina(9, "História")))

        chamar("/gerar", corpo(serieId = 9), MediaType.APPLICATION_JSON).andExpect(status().isNotFound)
        chamar("/gerar", corpo(disciplinaId = 9), MediaType.APPLICATION_JSON).andExpect(status().isNotFound)
        chamar("/gerar", corpo(), MediaType.APPLICATION_JSON).andExpect(status().isNotFound)
        chamar("/gerar", corpo(assuntoIds = "[]"), MediaType.APPLICATION_JSON).andExpect(status().isBadRequest)
        verifyNoInteractions(perguntas)
    }

    @Test
    fun `consulta de elegibilidade filtra professor, serie, disciplina e assuntos`() {
        val metodo = PerguntaRepository::findByUsuarioIdAndSerieIdAndAssuntoDisciplinaIdAndAssuntoIdIn
        val filtros = PartTree(metodo.name, Pergunta::class.java).parts.toList()
        assertEquals(
            listOf("usuario.id", "serie.id", "assunto.disciplina.id", "assunto.id"),
            filtros.map { it.property.toDotPath() }
        )
    }

    private fun chamar(rota: String, dados: String, formato: MediaType) =
        mvc.perform(post("/api/prova$rota")
            .principal { professor.id.toString() }
            .contentType(MediaType.APPLICATION_JSON)
            .accept(formato)
            .content(dados))

    private fun corpo(
        total: String = "4", facil: String = "2", medio: String = "1", dificil: String = "1",
        serieId: Long = serie.id, disciplinaId: Long = disciplina.id,
        assuntoIds: String = "[${fracoes.id},${geometria.id},${fracoes.id}]"
    ) = """{"totalQuestoes":$total,"facil":$facil,"medio":$medio,"dificil":$dificil,
        "nota":10,"serie":$serieId,"disciplina":$disciplinaId,"assunto":$assuntoIds}"""

    private fun definirQuestoes(vararg elegiveis: Pergunta) {
        `when`(perguntas.findByUsuarioIdAndSerieIdAndAssuntoDisciplinaIdAndAssuntoIdIn(
            professor.id, serie.id, disciplina.id, setOf(fracoes.id, geometria.id)
        )).thenReturn(elegiveis.toList())
    }

    private fun blocoMisto(): List<Pergunta> {
        val texto = TextoBase(10, "Texto para leitura", "Conteúdo compartilhado", professor)
        return listOf(pergunta(1, FACIL, fracoes), pergunta(2, MEDIO, geometria), pergunta(3, DIFICIL, fracoes))
            .mapIndexed { indice, pergunta ->
                pergunta.copy(enunciado = "Enunciado ${'A' + indice}", textoBase = texto, ordemNoTextoBase = indice + 1)
            }
    }

    private fun definirBlocos(vararg blocos: List<Pergunta>) {
        val ids = blocos.map { it.first().textoBase!!.id }.toSet()
        `when`(perguntas.findAllByUsuarioIdAndTextoBaseIdIn(professor.id, ids))
            .thenReturn(blocos.toList().flatten().reversed())
    }

    private fun textosImpressos(elementos: List<JRPrintElement>): List<String> =
        elementos.flatMap {
            when (it) {
                is JRPrintFrame -> textosImpressos(it.elements)
                is JRPrintText -> listOf(it.fullText.trim())
                else -> emptyList()
            }
        }

    private fun pergunta(id: Long, nivel: NivelDificuldade, assunto: Assunto) =
        Pergunta(id = id, enunciado = "Questão $id", tipo = TipoPergunta.DISSERTATIVA,
            nivel = nivel, serie = serie, assunto = assunto, usuario = professor)
}
