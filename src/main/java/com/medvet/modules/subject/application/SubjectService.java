package com.medvet.modules.subject.application;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.medvet.modules.subject.domain.entity.Subject;
import com.medvet.modules.subject.dto.request.SubjectRequestDTO;
import com.medvet.modules.subject.dto.response.SubjectResponseDTO;
import com.medvet.modules.subject.infrastructure.mapper.ISubjectMapper;
import com.medvet.modules.subject.infrastructure.repository.SubjectRepository;
import com.medvet.shared.exception.DuplicateEntityException;
import com.medvet.shared.exception.EntityNotFoundException;
import com.medvet.shared.utils.AbstractService;
import com.medvet.shared.service.ICacheVersionService;

@Service
@Transactional
@org.springframework.cache.annotation.CacheConfig(cacheNames = "subjects")
public class SubjectService extends AbstractService<Subject, SubjectResponseDTO, SubjectRepository>
        implements ISubjectService {

    private final ISubjectMapper mapper;
    private final ICacheVersionService cacheVersionService;

    public SubjectService(SubjectRepository subjectRepository, ISubjectMapper mapper, ICacheVersionService cacheVersionService) {
        super(subjectRepository, "Subject");
        this.mapper = mapper;
        this.cacheVersionService = cacheVersionService;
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
    @org.springframework.cache.annotation.CacheEvict(allEntries = true)
    public SubjectResponseDTO create(SubjectRequestDTO dto) {
        if (repository.findByCode(dto.code()).isPresent()) {
            throw new DuplicateEntityException("Disciplina com código " + dto.code() + " já existe");
        }
        SubjectResponseDTO response = toResponseDTO(repository.save((mapper.toEntity(dto))));
        cacheVersionService.updateVersion("subject");
        return response;
    }

    @Override
    @org.springframework.cache.annotation.CacheEvict(allEntries = true)
    public SubjectResponseDTO update(Long id, SubjectRequestDTO dto) {
        repository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Disciplina com ID " + id + " não encontrada"));
        Subject subject = findEntityById(id);
        mapper.updateEntity(dto, subject);
        SubjectResponseDTO response = toResponseDTO(repository.save(subject));
        cacheVersionService.updateVersion("subject");
        return response;
    }

    @Override
    public SubjectResponseDTO findByCode(Integer code) {
        Subject subject = repository.findByCode(code)
                .orElseThrow(() -> new EntityNotFoundException("Disciplina com código " + code + " não encontrada"));
        return mapper.toResponseDTO(subject);

    }

    @Override
    public List<SubjectResponseDTO> findBySemester(Integer semester) {
        return repository.findBySemester(semester)
                .stream()
                .map(mapper::toResponseDTO)
                .collect(Collectors.toList());
    }

    @Override
    public List<SubjectResponseDTO> findByName(String name) {
        return repository.findByName(name)
                .stream()
                .map(mapper::toResponseDTO)
                .collect(Collectors.toList());
    }

    @Override
    public SubjectResponseDTO findByProfessorId(Long professorId) {
        Subject subject = repository.findByProfessorId(professorId)
                .orElseThrow(
                        () -> new EntityNotFoundException("Disciplina com código de professor " + professorId + " não encontrada"));
        return mapper.toResponseDTO(subject);
    }

    @Override
    public List<SubjectResponseDTO> findAllRequired() {
        return repository.findAllRequired()
                .stream()
                .map(mapper::toResponseDTO)
                .collect(Collectors.toList());
    }

    @Override
    @org.springframework.cache.annotation.Cacheable
    public List<SubjectResponseDTO> findAll() {
        return repository.findAllWithAssociations()
                .stream()
                .map(mapper::toResponseDTO)
                .collect(Collectors.toList());
    }

    @Override
    @org.springframework.cache.annotation.CacheEvict(allEntries = true)
    public void delete(Long id) {
        super.delete(id);
        cacheVersionService.updateVersion("subject");
    }

    @Override
    public java.time.LocalDateTime findMaxDataModificacao() {
        return repository.findMaxDataModificacao();
    }
}
