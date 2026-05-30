package com.medvet.mapper;

import java.time.LocalDate;
import java.time.LocalDateTime;

import org.springframework.stereotype.Component;

import com.medvet.domain.dto.request.StudentRequestDTO;
import com.medvet.domain.dto.response.StudentResponseDTO;
import com.medvet.domain.entity.Student;

@Component
public class StudentMapper {

    public StudentResponseDTO toResponseDTO(Student student) {
        return new StudentResponseDTO(
            student.getId(),
            student.getName(),
            student.getEmail(),
            student.getCreated_at()
        );
    }

    public Student toStudent(StudentRequestDTO dto) {
        return new Student(
            dto.name(),
            dto.email(),
            dto.password(),
            LocalDate.now(),
            LocalDateTime.now()
        );
    }
}
