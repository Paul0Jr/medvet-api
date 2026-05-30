package com.medvet.domain.interfaces;

import java.util.List;

import com.medvet.domain.dto.request.StudentRequestDTO;
import com.medvet.domain.dto.response.StudentResponseDTO;

public interface IStudentService {
    StudentResponseDTO create(StudentRequestDTO dto);

    StudentResponseDTO findById(Long id);

    StudentResponseDTO findByEmail(String email);

    List<StudentResponseDTO> findAll();

    StudentResponseDTO update(Long id, StudentRequestDTO dto);

    void delete(Long id);
}
