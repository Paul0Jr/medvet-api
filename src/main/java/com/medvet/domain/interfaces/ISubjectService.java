package com.medvet.domain.interfaces;

import java.util.List;

import com.medvet.domain.dto.request.SubjectRequestDTO;
import com.medvet.domain.dto.response.SubjectResponseDTO;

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

    void addPrerequisite(Long subjectId, Long prerequisiteId);

    void removePrerequisite(Long subjectId, Long prerequisiteId);
}
