package com.provafacil.prova_facil.service

import com.provafacil.prova_facil.model.Disciplina
import com.provafacil.prova_facil.exceptions.NotFoundException
import com.provafacil.prova_facil.repository.DisciplinaRepository
import org.springframework.stereotype.Service

@Service
class DisciplinaService(
    private val repository: DisciplinaRepository
) {
    fun buscarTodasDisciplinas(): List<Disciplina> = repository.findAll().sortedBy { it.id };

    fun buscarTodasDisciplinasPorProfessor(profId: Int): List<Disciplina> = repository.buscarTodasDisciplinasPorProfessor(profId).sortedBy { it.id };

    fun buscarDisciplinaPorId(id: Long): Disciplina =
        repository.findById(id).orElseThrow { NotFoundException("Disciplina não encontrada", "404") }

    fun buscarDisciplinaVinculada(id: Long, professorId: Int): Disciplina {
        if (!repository.existsByIdAndProfessoresId(id, professorId))
            throw NotFoundException("Disciplina não encontrada", "404")
        return buscarDisciplinaPorId(id)
    }

    fun atualizarDisciplina(disciplina: Disciplina) {
        repository.save(disciplina);
    }
    fun adicionarDisciplina(disciplina: Disciplina) {
        repository.save(disciplina);
    }

    fun excluirDisciplina(id: Long) {
        repository.deleteById(id);
    }

}
