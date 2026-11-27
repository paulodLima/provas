package com.provafacil.prova_facil.service

import com.provafacil.prova_facil.exceptions.BadRequestException
import com.provafacil.prova_facil.exceptions.NotFoundException
import com.provafacil.prova_facil.model.Pergunta
import com.provafacil.prova_facil.model.dto.Alternativa
import com.provafacil.prova_facil.model.dto.PerguntaDTO
import com.provafacil.prova_facil.model.dto.ProvaDTO
import com.provafacil.prova_facil.model.enums.NivelDificuldade
import com.provafacil.prova_facil.model.enums.TipoPergunta
import com.provafacil.prova_facil.model.request.PerguntasRequest
import com.provafacil.prova_facil.model.request.ProvaRequest
import com.provafacil.prova_facil.model.response.AlternativaErradaResponse
import com.provafacil.prova_facil.repository.PerguntaRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal

@Service
class ProvaService(
    private val repository: PerguntaRepository,
    private val serieService: SerieService,
    private val assuntoService: AssuntoService,
    private val disciplinaService: DisciplinaService
) {

    private fun sortearPerguntas(userId: Int, request: ProvaRequest): List<Pergunta> {
        val total = quantidadeInteira(request.totalQuestoes)
        val cotas = Quantidades(
            quantidadeInteira(request.facil),
            quantidadeInteira(request.medio),
            quantidadeInteira(request.dificil)
        )
        if (total <= 0 || NivelDificuldade.entries.any { cotas[it] < 0 } || cotas.total != total.toLong()) {
            throw BadRequestException(
                "Informe um total positivo e distribua todas as questões entre as dificuldades, com cotas não negativas.",
                "COTAS_INVALIDAS"
            )
        }

        val assuntoIds = request.assunto.toSet()
        if (assuntoIds.isEmpty()) {
            throw BadRequestException("Selecione pelo menos um assunto.", "ASSUNTOS_OBRIGATORIOS")
        }
        val serie = serieService.buscarSerieVinculada(request.serie, userId)
        val disciplina = disciplinaService.buscarDisciplinaVinculada(request.disciplina, userId)
        assuntoIds.forEach { id ->
            val assunto = assuntoService.buscarAssuntoPorId(id, userId)
            if (assunto.disciplina.id != disciplina.id) {
                throw NotFoundException("Um dos assuntos selecionados não pertence à disciplina.", "404")
            }
        }

        val elegiveis = repository
            .findByUsuarioIdAndSerieIdAndAssuntoDisciplinaIdAndAssuntoIdIn(userId, serie.id, disciplina.id, assuntoIds)
            .distinctBy { it.id }
        val (avulsas, vinculadas) = elegiveis.partition { it.textoBase == null }
        val blocos = buscarBlocosCompletos(userId, vinculadas)
        val avulsasPorNivel = avulsas.groupBy { it.nivel }
        val disponiveisPorNivel = (avulsas + blocos.flatten()).groupingBy { it.nivel }.eachCount()

        val faltas = NivelDificuldade.entries.mapNotNull { nivel ->
            val cota = cotas[nivel]
            val disponiveis = disponiveisPorNivel[nivel] ?: 0
            if (disponiveis >= cota) return@mapNotNull null
            val dificuldade = when (nivel) {
                NivelDificuldade.FACIL -> "fácil"
                NivelDificuldade.MEDIO -> "média"
                NivelDificuldade.DIFICIL -> "difícil"
            }
            "Dificuldade $dificuldade (pedido de $cota, disponibilidade de $disponiveis)"
        }
        if (faltas.isNotEmpty()) {
            throw BadRequestException(
                "Questões elegíveis insuficientes para os filtros selecionados. ${faltas.joinToString(". ")}.",
                "QUESTOES_INSUFICIENTES"
            )
        }

        val (quantidadesDosBlocos, blocosSorteados) = sortearBlocos(blocos, cotas, contarPorNivel(avulsas))
        val restantes = cotas - quantidadesDosBlocos
        val avulsasSorteadas = NivelDificuldade.entries.flatMap { nivel ->
            avulsasPorNivel[nivel].orEmpty().shuffled().take(restantes[nivel]).map(::listOf)
        }
        return (blocosSorteados + avulsasSorteadas).shuffled().flatten()
    }

    private fun buscarBlocosCompletos(userId: Int, vinculadas: List<Pergunta>): List<List<Pergunta>> {
        if (vinculadas.isEmpty()) return emptyList()

        val idsElegiveis = vinculadas.map { it.id }.toSet()
        val idsDosTextos = vinculadas.map { it.textoBase!!.id }.toSet()
        return repository.findAllByUsuarioIdAndTextoBaseIdIn(userId, idsDosTextos)
            .groupBy { it.textoBase!!.id }
            .values
            .filter { bloco -> bloco.all { it.id in idsElegiveis } }
            .map { it.sortedWith(compareBy<Pergunta> { pergunta -> pergunta.ordemNoTextoBase }.thenBy { pergunta -> pergunta.id }) }
    }

    private fun sortearBlocos(
        blocos: List<List<Pergunta>>,
        cotas: Quantidades,
        avulsas: Quantidades
    ): Pair<Quantidades, List<List<Pergunta>>> {
        val zero = Quantidades(0, 0, 0)
        val combinacoes = mutableMapOf<Quantidades, EscolhaDeBloco?>(zero to null)
        for (bloco in blocos.shuffled()) {
            val quantidades = contarPorNivel(bloco)
            // Cada estado usa somente os blocos processados até a iteração anterior.
            for (anterior in combinacoes.keys.toList()) {
                val novo = anterior + quantidades
                if (novo.cabeEm(cotas) && novo !in combinacoes) {
                    combinacoes[novo] = EscolhaDeBloco(anterior, bloco)
                }
            }
        }
        val quantidadeSorteada = combinacoes.keys.filter { (cotas - it).cabeEm(avulsas) }.randomOrNull()
            ?: throw BadRequestException(
                "Não é possível preencher as cotas mantendo os blocos inteiros. Ajuste as cotas ou os assuntos selecionados.",
                "COTAS_INCOMPATIVEIS_COM_BLOCOS"
            )
        val sorteados = generateSequence(combinacoes[quantidadeSorteada]) { combinacoes[it.anterior] }
            .map { it.perguntas }
            .toList()
        return quantidadeSorteada to sorteados
    }

    private fun contarPorNivel(perguntas: List<Pergunta>): Quantidades {
        val quantidades = perguntas.groupingBy { it.nivel }.eachCount()
        return Quantidades(
            quantidades[NivelDificuldade.FACIL] ?: 0,
            quantidades[NivelDificuldade.MEDIO] ?: 0,
            quantidades[NivelDificuldade.DIFICIL] ?: 0
        )
    }

    private data class EscolhaDeBloco(val anterior: Quantidades, val perguntas: List<Pergunta>)

    private data class Quantidades(val facil: Int, val medio: Int, val dificil: Int) {
        val total: Long get() = facil.toLong() + medio + dificil

        operator fun get(nivel: NivelDificuldade): Int = when (nivel) {
            NivelDificuldade.FACIL -> facil
            NivelDificuldade.MEDIO -> medio
            NivelDificuldade.DIFICIL -> dificil
        }

        operator fun plus(outras: Quantidades) = Quantidades(facil + outras.facil, medio + outras.medio, dificil + outras.dificil)
        operator fun minus(outras: Quantidades) = Quantidades(facil - outras.facil, medio - outras.medio, dificil - outras.dificil)
        fun cabeEm(limite: Quantidades): Boolean = facil <= limite.facil && medio <= limite.medio && dificil <= limite.dificil
    }

    private fun quantidadeInteira(valor: BigDecimal): Int =
        try {
            valor.intValueExact()
        } catch (_: ArithmeticException) {
            throw BadRequestException("O total e as cotas devem ser números inteiros válidos.", "COTAS_INVALIDAS")
        }

    @Transactional(readOnly = true)
    fun sortearProva(userId: Int, request: ProvaRequest): ProvaSorteada {
        val perguntas = sortearPerguntas(userId, request)
        val sorteadas = perguntas.map { pergunta ->
            val opcoes = (listOf(pergunta.respostaCorreta.orEmpty()) + pergunta.alternativasErradas.map { it.texto })
                .withIndex().shuffled()
            val alternativaCorreta = if (pergunta.tipo == TipoPergunta.MULTIPLAESCOLHA && !pergunta.respostaCorreta.isNullOrBlank()) {
                opcoes.indexOfFirst { it.index == 0 } + 1
            } else null
            val dto = PerguntaDTO(
                id = pergunta.id,
                enunciado = pergunta.enunciado,
                respostaCorreta = pergunta.respostaCorreta,
                tipo = pergunta.tipo.name,
                alternativas = opcoes.map { Alternativa(it.value) },
                imagem = pergunta.imagem,
                grupoImpressao = pergunta.textoBase?.let { "texto-${it.id}" } ?: "questao-${pergunta.id}",
                textoBase = pergunta.textoBase?.let { "${it.titulo}\n\n${it.texto}" },
                alternativaCorreta = alternativaCorreta
            )
            val legado = PerguntasRequest(pergunta).copy(
                alternativasErradas = opcoes.map { AlternativaErradaResponse(it.value, 0, pergunta.id) }
            )
            dto to legado
        }
        val cabecalho = sorteadas.first().second
        val prova = ProvaDTO(
            serie = cabecalho.serie.nome,
            professor = cabecalho.professor.nome.lowercase().replaceFirstChar { it.uppercase() },
            disciplina = cabecalho.disciplina.descricao.lowercase()
                .replaceFirstChar { it.uppercase() },
            logoSecretaria = cabecalho.logoSecretaria,
            logoEscola = cabecalho.logoEscola,
            nomeEscola = cabecalho.nomeEscola.uppercase(),
            estado = cabecalho.estado.uppercase(),
            perguntas = sorteadas.map { it.first }
        )
        return ProvaSorteada(prova, sorteadas.map { it.second })
    }
}

data class ProvaSorteada(val prova: ProvaDTO, val perguntasLegadas: List<PerguntasRequest>)
