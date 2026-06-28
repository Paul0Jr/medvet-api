package com.medvet.modules.subject.application;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.medvet.modules.subject.dto.request.SubjectRequestDTO;
import com.medvet.modules.subject.dto.response.SubjectResponseDTO;

public interface ISubjectService {

    SubjectResponseDTO create(SubjectRequestDTO dto);

    SubjectResponseDTO findById(Long id);

    SubjectResponseDTO findByCode(Integer code);

    Page<SubjectResponseDTO> findAll(Pageable pageable);

    List<SubjectResponseDTO> findAll();

    List<SubjectResponseDTO> findBySemester(Integer semester);

    List<SubjectResponseDTO> findByName(String name);

    SubjectResponseDTO findByProfessorId(Long professorId);

    List<SubjectResponseDTO> findAllRequired();

    SubjectResponseDTO update(Long id, SubjectRequestDTO dto);

    void delete(Long id);

    java.time.LocalDateTime findMaxDataModificacao();
}
