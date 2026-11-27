package com.provafacil.prova_facil.util

import com.provafacil.prova_facil.model.Assunto
import com.provafacil.prova_facil.model.Disciplina
import com.provafacil.prova_facil.model.Usuario
import com.provafacil.prova_facil.exceptions.NotFoundException
import com.provafacil.prova_facil.repository.DisciplinaRepository
import com.provafacil.prova_facil.repository.UsuarioRepository
import com.provafacil.prova_facil.repository.SerieRepository
import org.springframework.stereotype.Component

@Component
class ProfessorRelacionamentoUtil(
    private val usuarioRepository: UsuarioRepository,
    private val disciplinaRepository: DisciplinaRepository,
    private val serieRepository: SerieRepository
) {

    fun atribuirDisciplinas(professorId: Int, disciplinaIds: List<Long>) {
        val professor = usuarioRepository.findById(professorId).orElseThrow()
        professor.disciplinas.addAll(disciplinaIds.distinct().map(::buscarDisciplina))
        usuarioRepository.save(professor)
    }

    fun atribuirSeries(professorId: Int, serieIds: List<Long>) {
        val professor = usuarioRepository.findById(professorId).orElseThrow()
        professor.series.addAll(serieIds.distinct().map(::buscarSerie))
        usuarioRepository.save(professor)
    }

    fun substituirVinculos(professor: Usuario, disciplinaIds: List<Long>?, serieIds: List<Long>?) {
        disciplinaIds?.distinct()?.map(::buscarDisciplina)?.let {
            professor.disciplinas.clear()
            professor.disciplinas.addAll(it)
        }
        serieIds?.distinct()?.map(::buscarSerie)?.let {
            professor.series.clear()
            professor.series.addAll(it)
        }
    }

    private fun buscarDisciplina(id: Long) = disciplinaRepository.findById(id)
        .orElseThrow { NotFoundException("Disciplina não encontrada", "404") }

    private fun buscarSerie(id: Long) = serieRepository.findById(id)
        .orElseThrow { NotFoundException("Série não encontrada", "404") }

    fun atribuirSeriesComProfessor(professorId: Int, serieIds: List<Int>) {
        val professor = usuarioRepository.findById(professorId).orElseThrow()

        val seriesSelecionadas = serieIds.distinct().map { buscarSerie(it.toLong()) }

        professor.series.clear()
        professor.series.addAll(seriesSelecionadas)

        usuarioRepository.save(professor)
    }
    fun atribuirAssuntoComProfessor(professorId: Int, serie: Assunto, disciplina: Disciplina) {
        val professor = usuarioRepository.findById(professorId).orElseThrow()
        professor.disciplinas.add(disciplina)
        usuarioRepository.save(professor)
    }
}
