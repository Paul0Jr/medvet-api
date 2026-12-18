package com.medvet.modules.subject.infrastructure.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.medvet.modules.subject.domain.entity.Subject;

@Repository
public interface SubjectRepository extends JpaRepository<Subject, Long> {

    Optional<Subject> findByCode(Integer code);

    List<Subject> findBySemester(Integer semester);

    @Query("SELECT s FROM Subject s WHERE LOWER(s.name) LIKE LOWER(CONCAT('%', :name, '%'))")
    List<Subject> findByName(@Param("name") String name);

    @Query("SELECT s FROM Subject s JOIN s.professors p WHERE p.id = :professorId")
    Optional<Subject> findByProfessorId(@Param("professorId") Long professorId);

    @Query("SELECT s FROM Subject s WHERE s.optative = false ORDER BY s.semester ASC")
    List<Subject> findAllRequired();

    @Query("SELECT COUNT(s) > 0 FROM Subject s WHERE :subject MEMBER OF s.prerequisites")
    boolean isUsedAsPrerequisite(@Param("subject") Subject subject);

    @Query("SELECT MAX(s.updated_at) FROM Subject s")
    java.time.LocalDateTime findMaxDataModificacao();

    @Query("SELECT DISTINCT s FROM Subject s LEFT JOIN FETCH s.professors LEFT JOIN FETCH s.prerequisites")
    List<Subject> findAllWithAssociations();

    @Query("SELECT DISTINCT s FROM Subject s LEFT JOIN FETCH s.prerequisites LEFT JOIN FETCH s.usedAsPrerequisiteFor")
    List<Subject> findAllForSimulation();
}
