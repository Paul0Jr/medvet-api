package com.medvet.modules.student.infrastructure.mapper;

import com.medvet.modules.student.domain.entity.Student;
import com.medvet.modules.student.dto.request.StudentRequestDTO;
import com.medvet.modules.student.dto.response.StudentResponseDTO;
import com.medvet.shared.utils.IMapper;

public interface IStudentMapper extends IMapper<Student, StudentRequestDTO, StudentResponseDTO> {

}
