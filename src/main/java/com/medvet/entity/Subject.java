package com.medvet.entity;

import java.time.LocalDate;
import java.util.LinkedHashSet;
import java.util.Set;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.Table;

@Entity
@Table(name = "tbl_disciplina")
public class Subject {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Integer code;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private Integer workload;

    @Column(nullable = false)
    private String description;

    @Column(nullable = false)
    private Integer semester;

    @Column(nullable = false)
    private Boolean optative;

    @Column(nullable = false)
    private Integer credits;

    @Column(nullable = false)
    private LocalDate created_at;

    @Column(nullable = false)
    private LocalDate updated_at;

    @ManyToMany(mappedBy = "disciplinas")
    private Set<Professor> professores = new LinkedHashSet<>();

    public Subject() {
    }

    public Subject(Long id, Integer code, String name, Integer workload, String description, Integer semester,
            Integer credits, LocalDate created_at, Set<Professor> professores) {
        this.id = id;
        this.code = code;
        this.name = name;
        this.workload = workload;
        this.description = description;
        this.semester = semester;
        this.credits = credits;
        this.created_at = created_at;
        this.professores = professores;
    }

   
}
