package com.medvet.modules.subject.application;

import java.util.List;

import com.medvet.modules.subject.dto.request.SubjectRequestDTO;
import com.medvet.modules.subject.dto.response.SubjectResponseDTO;

public interface ISubjectService {

    SubjectResponseDTO create(SubjectRequestDTO dto);

    SubjectResponseDTO findById(Long id);

    SubjectResponseDTO findByCode(Integer code);

    List<SubjectResponseDTO> findBySemester(Integer semester);

    List<SubjectResponseDTO> findByName(String name);

    List<SubjectResponseDTO> findByProfessorId(Long professorId);

    List<SubjectResponseDTO> findAllRequired();

    SubjectResponseDTO update(Long id, SubjectRequestDTO dto);

    void delete(Long id);
}
