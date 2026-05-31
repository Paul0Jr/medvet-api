package com.medvet.modules.subject.application;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.medvet.modules.subject.domain.entity.Subject;
import com.medvet.modules.subject.dto.request.SubjectRequestDTO;
import com.medvet.modules.subject.dto.response.SubjectResponseDTO;
import com.medvet.modules.subject.infrastructure.mapper.ISubjectMapper;
import com.medvet.modules.subject.infrastructure.repository.SubjectRepository;
import com.medvet.shared.exception.DuplicateEntityException;
import com.medvet.shared.exception.EntityNotFoundException;
import com.medvet.shared.exception.InvalidOperationException;
import com.medvet.shared.utils.AbstractService;

@Service
@Transactional
public class SubjectService extends AbstractService<Subject, SubjectResponseDTO, SubjectRepository>
        implements ISubjectService {

    private final ISubjectMapper mapper;

    public SubjectService(SubjectRepository subjectRepository, ISubjectMapper mapper) {
        super(subjectRepository, "Subject");
        this.mapper = mapper;
    }

    @Override
    protected SubjectResponseDTO toResponseDTO(Subject subject) {
        return mapper.toResponseDTO(subject);
    }

    @Override
    public SubjectResponseDTO findById(Long id) {
        return toResponseDTO(findEntityById(id));
    }

    @Override
    public SubjectResponseDTO create(SubjectRequestDTO dto) {
        if (repository.findByCode(dto.code()).isPresent()) {
            throw new DuplicateEntityException("Disciplina com código " + dto.code() + " já existe");
        }
        return toResponseDTO(repository.save((mapper.toEntity(dto))));

    }

    @Override
    public SubjectResponseDTO update(Long id, SubjectRequestDTO dto) {
        repository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Disciplina com ID " + id + " não encontrada"));

        Subject subject = findEntityById(id);
        mapper.updateEntity(dto, subject);
        return toResponseDTO(repository.save(subject));
    }

    @Override
    public void delete(Long id) {
        Subject subject = repository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Disciplina com ID " + id + " não encontrada"));

        if (repository.isUsedAsPrerequisite(subject)) {
            throw new InvalidOperationException(
                    "Não é possível remover essa disciplina pois é pré-requisito de outra");
        }
    }

    @Override
    public SubjectResponseDTO findByCode(Integer code) {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'findByCode'");
    }

    @Override
    public List<SubjectResponseDTO> findBySemester(Integer semester) {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'findBySemester'");
    }

    @Override
    public List<SubjectResponseDTO> findByName(String name) {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'findByName'");
    }

    @Override
    public List<SubjectResponseDTO> findByProfessorId(Long professorId) {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'findByProfessorId'");
    }

    @Override
    public List<SubjectResponseDTO> findAllRequired() {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'findAllRequired'");
    }

}
