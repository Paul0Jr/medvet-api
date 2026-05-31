package com.medvet.shared.utils;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.medvet.shared.exception.EntityNotFoundException;

public abstract class AbstractService<E, D, R extends JpaRepository<E, Long>> {

    protected final R repository;
    protected final String entityName;

    public AbstractService(R repository, String entityName) {
        this.repository = repository;
        this.entityName = entityName;
    }

    protected E findEntityById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException(
                        entityName + " com ID " + id + " não encontrado"));
    }

    public Page<D> findAll(Pageable pageable) {
        return repository.findAll(pageable).map(this::toResponseDTO);
    }

     public void delete(Long id) {
        E entity = findEntityById(id);
        repository.delete(entity);
    }

    protected abstract D toResponseDTO(E entity);
}