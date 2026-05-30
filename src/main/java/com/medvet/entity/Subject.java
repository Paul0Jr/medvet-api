package com.medvet.entity;

import java.time.LocalDate;
import java.util.LinkedHashSet;
import java.util.Set;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.Table;

@Entity
@Table(name = "subject")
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
            Boolean optative, Integer credits, LocalDate created_at, LocalDate updated_at) {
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

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Integer getCode() {
        return code;
    }

    public void setCode(Integer code) {
        this.code = code;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Integer getWorkload() {
        return workload;
    }

    public void setWorkload(Integer workload) {
        this.workload = workload;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Integer getSemester() {
        return semester;
    }

    public void setSemester(Integer semester) {
        this.semester = semester;
    }

    public Boolean getOptative() {
        return optative;
    }

    public void setOptative(Boolean optative) {
        this.optative = optative;
    }

    public Integer getCredits() {
        return credits;
    }

    public void setCredits(Integer credits) {
        this.credits = credits;
    }

    public LocalDate getCreated_at() {
        return created_at;
    }

    public void setCreated_at(LocalDate created_at) {
        this.created_at = created_at;
    }

    public LocalDate getUpdated_at() {
        return updated_at;
    }

    public void setUpdated_at(LocalDate updated_at) {
        this.updated_at = updated_at;
    }

    public Set<Professor> getProfessors() {
        return professors;
    }

    public void setProfessors(Set<Professor> professors) {
        this.professors = professors;
    }

        public Set<Subject> getPrerequisites() {
        return prerequisites;
    }

    public void setPrerequisites(Set<Subject> prerequisites) {
        this.prerequisites = prerequisites;
    }

    public Set<Subject> getUsedAsPrerequisiteFor() {
        return usedAsPrerequisiteFor;
    }

    public void setUsedAsPrerequisiteFor(Set<Subject> usedAsPrerequisiteFor) {
        this.usedAsPrerequisiteFor = usedAsPrerequisiteFor;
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
