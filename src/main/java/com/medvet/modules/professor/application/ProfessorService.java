package com.medvet.modules.professor.application;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.medvet.modules.professor.domain.entity.Professor;
import com.medvet.modules.professor.dto.request.ProfessorRequestDTO;
import com.medvet.modules.professor.dto.response.ProfessorResponseDTO;
import com.medvet.modules.professor.infrastructure.mapper.IProfessorMapper;
import com.medvet.modules.professor.infrastructure.repository.ProfessorRepository;
import com.medvet.shared.exception.DuplicateEntityException;
import com.medvet.shared.exception.EntityNotFoundException;
import com.medvet.shared.utils.AbstractService;
import com.medvet.shared.service.ICacheVersionService;

@Service
@Transactional
@org.springframework.cache.annotation.CacheConfig(cacheNames = "professors")
public class ProfessorService extends AbstractService<Professor, ProfessorResponseDTO, ProfessorRepository>
        implements IProfessorService {
    private final IProfessorMapper mapper;
    private final ICacheVersionService cacheVersionService;

    public ProfessorService(
            ProfessorRepository repository,
            IProfessorMapper mapper,
            ICacheVersionService cacheVersionService) {
        super(repository, "Professor");
        this.mapper = mapper;
        this.cacheVersionService = cacheVersionService;
    }

    @Override
    protected ProfessorResponseDTO toResponseDTO(Professor professor) {
        return mapper.toResponseDTO(professor);
    }

    @Override
    public ProfessorResponseDTO findById(Long id) {
        return toResponseDTO(findEntityById(id));
    }

    @Override
    public List<ProfessorResponseDTO> findByName(String name) {
        return repository.findByName(name)
                .stream()
                .map(mapper::toResponseDTO)
                .collect(Collectors.toList());
    }

    @Override
    @org.springframework.cache.annotation.CacheEvict(allEntries = true)
    public ProfessorResponseDTO create(ProfessorRequestDTO dto) {
        if (repository.findByCode(dto.code()).isPresent()) {
            throw new DuplicateEntityException("Professor com código " + dto.code() + " já existe");
        }
        ProfessorResponseDTO response = toResponseDTO(repository.save(mapper.toEntity(dto)));
        cacheVersionService.updateVersion("professor");
        return response;
    }

    @Override
    public ProfessorResponseDTO findByCode(Integer code) {
        Professor professor = repository.findByCode(code)
                .orElseThrow(() -> new EntityNotFoundException("Professor com código " + code + " não encontrado"));
        return mapper.toResponseDTO(professor);
    }

    @Override
    @org.springframework.cache.annotation.CacheEvict(allEntries = true)
    public ProfessorResponseDTO update(Long id, ProfessorRequestDTO dto) {
        Professor professor = findEntityById(id);
        mapper.updateEntity(dto, professor);
        ProfessorResponseDTO response = toResponseDTO(repository.save(professor));
        cacheVersionService.updateVersion("professor");
        return response;
    }

    @Override
    public List<ProfessorResponseDTO> findBySubjectId(Long subjectId) {
        return repository.findBySubjectId(subjectId)
                .stream()
                .map(mapper::toResponseDTO)
                .collect(Collectors.toList());
    }

    @Override
    @org.springframework.cache.annotation.Cacheable
    public List<ProfessorResponseDTO> findAllWithSubjects() {
        return repository.findAllWithSubjects()
                .stream()
                .map(mapper::toResponseDTO)
                .collect(Collectors.toList());
    }

    @Override
    @org.springframework.cache.annotation.CacheEvict(allEntries = true)
    public void delete(Long id) {
        super.delete(id);
        cacheVersionService.updateVersion("professor");
    }

    @Override
    public java.time.LocalDateTime findMaxDataModificacao() {
        return repository.findMaxDataModificacao();
    }
}
