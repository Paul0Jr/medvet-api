package com.medvet.domain.interfaces;

import java.util.List;

import com.medvet.domain.dto.request.ProfessorRequestDTO;
import com.medvet.domain.dto.response.ProfessorResponseDTO;

public interface IProfessorService {

    ProfessorResponseDTO create(ProfessorRequestDTO dto);

    ProfessorResponseDTO findById(Long id);

    List<ProfessorResponseDTO> findByName(String name);

    List<ProfessorResponseDTO> findBySubjectId(Long subjectId);

    List<ProfessorResponseDTO> findAllWithSubjects();

    ProfessorResponseDTO update(Long id, ProfessorRequestDTO dto);

    void delete(Long id);

    void assignSubject(Long professorId, Long subjectId);

    void unassignSubject(Long professorId, Long subjectId);
}
