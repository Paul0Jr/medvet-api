package com.medvet.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.medvet.entity.Professor;

@Repository
public interface ProfessorRepository extends JpaRepository<Professor, Long> {

    Optional<Professor> findByEmail(String email);

    @Query("SELECT p FROM Professor p WHERE LOWER(p.name) LIKE LOWER(CONCAT('%', :name, '%'))")
    List<Professor> findByName(@Param("name") String name);

    @Query("SELECT p FROM Professor p JOIN p.subjects s WHERE s.id = :subjectId")
    List<Professor> findBySubjectId(@Param("subjectId") Long subjectId);

    @Query("SELECT DISTINCT p FROM Professor p JOIN p.subjects")
    List<Professor> findAllWithSubjects();
}
