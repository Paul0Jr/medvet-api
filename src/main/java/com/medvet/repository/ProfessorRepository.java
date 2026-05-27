package com.medvet.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.medvet.entity.Professor;

@Repository
public interface ProfessorRepository extends JpaRepository<Professor, Long> {

}

