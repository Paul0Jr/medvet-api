package com.medvet.modules.professor.infrastructure.mapper;

import com.medvet.modules.professor.domain.entity.Professor;
import com.medvet.modules.professor.dto.request.ProfessorRequestDTO;
import com.medvet.modules.professor.dto.response.ProfessorResponseDTO;
import com.medvet.shared.utils.IMapper;

public interface IProfessorMapper extends IMapper <Professor, ProfessorRequestDTO, ProfessorResponseDTO>{

}
