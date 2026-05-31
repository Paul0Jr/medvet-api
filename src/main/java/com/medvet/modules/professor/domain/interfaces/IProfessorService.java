package com.medvet.modules.professor.domain.interfaces;

import java.util.List;

import com.medvet.modules.professor.dto.request.ProfessorRequestDTO;
import com.medvet.modules.professor.dto.response.ProfessorResponseDTO;

public interface IProfessorService {

    ProfessorResponseDTO create(ProfessorRequestDTO dto);

    ProfessorResponseDTO findById(Long id);

    List<ProfessorResponseDTO> findByName(String name);

    List<ProfessorResponseDTO> findBySubjectId(Long subjectId);

    List<ProfessorResponseDTO> findAllWithSubjects();

    ProfessorResponseDTO update(Long id, ProfessorRequestDTO dto);

    void delete(Long id);

}
