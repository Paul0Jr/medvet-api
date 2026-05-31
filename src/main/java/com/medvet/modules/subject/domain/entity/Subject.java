package com.medvet.modules.subject.domain.entity;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.Set;

import com.medvet.modules.professor.domain.entity.Professor;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "subject")
@Getter
@Setter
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
    private LocalDateTime updated_at;

    @ManyToMany(mappedBy = "subjects")
    private Set<Professor> professors = new LinkedHashSet<>();

    @ManyToMany
    @JoinTable(name = "subject_prerequisites", joinColumns = @JoinColumn(name = "subject_id"), inverseJoinColumns = @JoinColumn(name = "prerequisite_id"))
    private Set<Subject> prerequisites = new LinkedHashSet<>();

    @ManyToMany(mappedBy = "prerequisites")
    private Set<Subject> usedAsPrerequisiteFor = new LinkedHashSet<>();

    public Subject() {
    }

    public Subject(Integer code, String name, Integer workload, String description, Integer semester,
            Boolean optative, Integer credits, LocalDate created_at, LocalDateTime updated_at) {
        this.code = code;
        this.name = name;
        this.workload = workload;
        this.description = description;
        this.semester = semester;
        this.optative = optative;
        this.credits = credits;
        this.created_at = created_at;
        this.updated_at = updated_at;
    }

    public void addProfessor(Professor professor) {
        professors.add(professor);
        professor.getSubjects().add(this);
    }

    public void removeProfessor(Professor professor) {
        professors.remove(professor);
        professor.getSubjects().remove(this);

    }

    public void addPrerequisite(Subject prerequisite) {
        prerequisites.add(prerequisite);
        prerequisite.usedAsPrerequisiteFor.add(this);
    }

    public void removePrerequisite(Subject prerequisite) {
        prerequisites.remove(prerequisite);
        prerequisite.usedAsPrerequisiteFor.remove(this);
    }

}
