package com.medvet.modules.subject.infrastructure.mapper;

import com.medvet.modules.subject.domain.entity.Subject;
import com.medvet.modules.subject.dto.request.SubjectRequestDTO;
import com.medvet.modules.subject.dto.response.SubjectResponseDTO;
import com.medvet.shared.utils.IMapper;

public interface ISubjectMapper extends IMapper<Subject, SubjectRequestDTO, SubjectResponseDTO>{

}
