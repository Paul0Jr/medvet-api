package com.medvet.modules.professor.infrastructure.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.medvet.modules.professor.domain.entity.Professor;

@Repository
public interface ProfessorRepository extends JpaRepository<Professor, Long> {

    @Query("SELECT DISTINCT p FROM Professor p LEFT JOIN FETCH p.subjects WHERE LOWER(p.name) LIKE LOWER(CONCAT('%', :name, '%'))")
    List<Professor> findByName(@Param("name") String name);

    @Query("SELECT DISTINCT p FROM Professor p LEFT JOIN FETCH p.subjects s WHERE s.id = :subjectId")
    List<Professor> findBySubjectId(@Param("subjectId") Long subjectId);

    @Query("SELECT DISTINCT p FROM Professor p LEFT JOIN FETCH p.subjects")
    List<Professor> findAllWithSubjects();

    Optional<Professor> findByCode(Integer code);

    @Query("SELECT MAX(p.updated_at) FROM Professor p")
    java.time.LocalDateTime findMaxDataModificacao();
}
