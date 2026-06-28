package com.medvet.modules.student.infrastructure.repository;

import com.medvet.modules.student.domain.entity.StudentSubject;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

@Repository
public interface StudentSubjectRepository extends JpaRepository<StudentSubject, Long> {

    Optional<StudentSubject> findByStudentIdAndSubjectId(Long studentId, Long subjectId);

    @Query("SELECT ss FROM StudentSubject ss JOIN FETCH ss.subject WHERE ss.student.id = :studentId")
    List<StudentSubject> findByStudentId(@Param("studentId") Long studentId);

    boolean existsByStudentIdAndSubjectId(Long studentId, Long subjectId);
}
