package com.medvet.modules.professor.application;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.medvet.modules.professor.dto.request.ProfessorRequestDTO;
import com.medvet.modules.professor.dto.response.ProfessorResponseDTO;

public interface IProfessorService {

    ProfessorResponseDTO create(ProfessorRequestDTO dto);

    ProfessorResponseDTO findById(Long id);

    Page<ProfessorResponseDTO> findAll(Pageable pageable);

    List<ProfessorResponseDTO> findByName (String name);

    List<ProfessorResponseDTO> findBySubjectId(Long subjectId);

    List<ProfessorResponseDTO> findAllWithSubjects();

    ProfessorResponseDTO findByCode(Integer code);

    ProfessorResponseDTO update(Long id, ProfessorRequestDTO dto);

    void delete(Long id);

    java.time.LocalDateTime findMaxDataModificacao();
}
