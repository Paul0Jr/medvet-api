package com.medvet.modules.student.application;

import java.time.Clock;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.medvet.modules.student.domain.entity.Student;
import com.medvet.modules.student.domain.entity.StudentSubject;
import com.medvet.modules.student.domain.entity.EnrollmentStatus;
import com.medvet.modules.student.dto.response.SimulationResponseDTO;
import com.medvet.modules.student.dto.response.SimulatedSemesterDTO;
import com.medvet.modules.student.infrastructure.repository.StudentRepository;
import com.medvet.modules.student.infrastructure.repository.StudentSubjectRepository;
import com.medvet.modules.subject.domain.entity.Subject;
import com.medvet.modules.subject.infrastructure.repository.SubjectRepository;
import com.medvet.modules.subject.infrastructure.mapper.ISubjectMapper;
import com.medvet.modules.subject.dto.response.SubjectResponseDTO;
import com.medvet.shared.exception.EntityNotFoundException;
import com.medvet.shared.exception.ValidationException;

@Service
@Transactional(readOnly = true)
public class SimulationService implements ISimulationService {

    private final StudentRepository studentRepository;
    private final StudentSubjectRepository studentSubjectRepository;
    private final SubjectRepository subjectRepository;
    private final ISubjectMapper subjectMapper;
    private final Clock clock;

    public SimulationService(
            StudentRepository studentRepository,
            StudentSubjectRepository studentSubjectRepository,
            SubjectRepository subjectRepository,
            ISubjectMapper subjectMapper,
            Clock clock) {
        this.studentRepository = studentRepository;
        this.studentSubjectRepository = studentSubjectRepository;
        this.subjectRepository = subjectRepository;
        this.subjectMapper = subjectMapper;
        this.clock = clock;
    }

    @Override
    public List<SubjectResponseDTO> getEligibleSubjects(String studentEmail) {
        Student student = studentRepository.findByEmail(studentEmail)
                .orElseThrow(() -> new EntityNotFoundException("Estudante não encontrado com o e-mail: " + studentEmail));

        List<Subject> allSubjects = subjectRepository.findAll();
        List<StudentSubject> progress = studentSubjectRepository.findByStudentId(student.getId());

        // Para elegibilidade no próximo semestre, consideramos tanto concluídas quanto cursando como pré-requisitos válidos
        Set<Long> completedOrInProgressIds = progress.stream()
                .filter(ss -> ss.getStatus() == EnrollmentStatus.CONCLUIDA || ss.getStatus() == EnrollmentStatus.CURSANDO)
                .map(ss -> ss.getSubject().getId())
                .collect(Collectors.toSet());

        Set<Long> inProgressOrCompletedIds = progress.stream()
                .map(ss -> ss.getSubject().getId())
                .collect(Collectors.toSet());

        List<SubjectResponseDTO> eligible = new ArrayList<>();
        for (Subject subject : allSubjects) {
            if (inProgressOrCompletedIds.contains(subject.getId())) {
                continue;
            }

            boolean allPrereqsMet = true;
            for (Subject prereq : subject.getPrerequisites()) {
                if (!completedOrInProgressIds.contains(prereq.getId())) {
                    allPrereqsMet = false;
                    break;
                }
            }

            if (allPrereqsMet) {
                eligible.add(subjectMapper.toResponseDTO(subject));
            }
        }

        eligible.sort(Comparator.comparing(SubjectResponseDTO::semester)
                .thenComparing(SubjectResponseDTO::name));
        return eligible;
    }

    @Override
    public SimulationResponseDTO simulateSemesters(String studentEmail, List<Long> selectedSubjectIds, Boolean distributeOptatives) {
        Student student = studentRepository.findByEmail(studentEmail)
                .orElseThrow(() -> new EntityNotFoundException("Estudante não encontrado com o e-mail: " + studentEmail));

        List<Subject> allSubjects = subjectRepository.findAll();
        List<StudentSubject> progress = studentSubjectRepository.findByStudentId(student.getId());

        Set<Long> completedIds = progress.stream()
                .filter(ss -> ss.getStatus() == EnrollmentStatus.CONCLUIDA)
                .map(ss -> ss.getSubject().getId())
                .collect(Collectors.toSet());

        Set<Long> completedOrInProgressIds = progress.stream()
                .filter(ss -> ss.getStatus() == EnrollmentStatus.CONCLUIDA || ss.getStatus() == EnrollmentStatus.CURSANDO)
                .map(ss -> ss.getSubject().getId())
                .collect(Collectors.toSet());

        List<Subject> selectedSubjects = subjectRepository.findAllById(selectedSubjectIds);
        int selectedCredits = selectedSubjects.stream().mapToInt(Subject::getCredits).sum();

        if (selectedCredits < 12) {
            throw new ValidationException("O semestre simulado deve conter no mínimo 12 créditos. Selecionado: " + selectedCredits + " créditos.");
        }

        if (selectedCredits > 36) {
            throw new ValidationException("O semestre simulado não pode conter mais de 36 créditos. Selecionado: " + selectedCredits + " créditos.");
        }

        for (Subject subject : selectedSubjects) {
            for (Subject prereq : subject.getPrerequisites()) {
                if (!completedOrInProgressIds.contains(prereq.getId())) {
                    throw new ValidationException("A disciplina '" + subject.getName() 
                            + "' não pode ser simulada pois necessita do pré-requisito '" + prereq.getName() + "'.");
                }
            }
        }

        LocalDate now = LocalDate.now(clock);
        int currentYear = now.getYear();
        String currentSemesterLabel = (now.getMonthValue() <= 7)
                ? (currentYear + "/1")
                : (currentYear + "/2");

        List<SimulatedSemesterDTO> simulatedSemesters = new ArrayList<>();
        Set<Long> simulatedCompletedIds = new HashSet<>(completedIds);

        List<Subject> cursandoSubjects = progress.stream()
                .filter(ss -> ss.getStatus() == EnrollmentStatus.CURSANDO)
                .map(StudentSubject::getSubject)
                .collect(Collectors.toList());

        String nextLabel = getNextSemesterLabel(currentSemesterLabel);

        if (!cursandoSubjects.isEmpty()) {
            // Disciplinas em andamento pertencem ao semestre corrente.
            int cursandoCredits = cursandoSubjects.stream().mapToInt(Subject::getCredits).sum();
            int cursandoWorkload = cursandoSubjects.stream().mapToInt(Subject::getWorkload).sum();
            List<SubjectResponseDTO> cursandoDTOs = cursandoSubjects.stream()
                    .map(subjectMapper::toResponseDTO)
                    .collect(Collectors.toList());
            
            simulatedSemesters.add(new SimulatedSemesterDTO(
                    currentSemesterLabel,
                    cursandoDTOs,
                    cursandoCredits,
                    cursandoWorkload
            ));
            
            // Assume que as CURSANDO são concluídas ao final deste primeiro período
            for (Subject s : cursandoSubjects) {
                simulatedCompletedIds.add(s.getId());
            }
        }

        // Adiciona as selecionadas pelo usuário no semestre nextLabel
        int initialWorkload = selectedSubjects.stream().mapToInt(Subject::getWorkload).sum();
        List<SubjectResponseDTO> selectedDTOs = selectedSubjects.stream()
                .map(subjectMapper::toResponseDTO)
                .collect(Collectors.toList());

        simulatedSemesters.add(new SimulatedSemesterDTO(
                nextLabel,
                selectedDTOs,
                selectedCredits,
                initialWorkload
        ));

        simulatedCompletedIds.addAll(selectedSubjectIds);

        int initialOptativeCredits = progress.stream()
                .filter(ss -> Boolean.TRUE.equals(ss.getSubject().getOptative()) &&
                        (ss.getStatus() == EnrollmentStatus.CONCLUIDA || ss.getStatus() == EnrollmentStatus.CURSANDO))
                .mapToInt(ss -> ss.getSubject().getCredits())
                .sum();
        initialOptativeCredits += selectedSubjects.stream()
                .filter(s -> Boolean.TRUE.equals(s.getOptative()))
                .mapToInt(Subject::getCredits)
                .sum();

        int runningOptativeCredits = initialOptativeCredits;

        final int TARGET_CREDITS = 24;
        final int UECE_MAX_CREDITS = 36;
        final int MIN_CREDITS = 12;

        String currentLabel = nextLabel;
        boolean distribute = (distributeOptatives != null && distributeOptatives);

        while (true) {
            List<Subject> remainingSubjects = allSubjects.stream()
                    .filter(s -> !simulatedCompletedIds.contains(s.getId()))
                    .collect(Collectors.toList());

            if (remainingSubjects.isEmpty()) {
                break;
            }

            List<Subject> remainingMandatory = remainingSubjects.stream()
                    .filter(s -> !Boolean.TRUE.equals(s.getOptative()))
                    .collect(Collectors.toList());

            if (remainingMandatory.isEmpty() && runningOptativeCredits >= 6) {
                break;
            }

            List<Subject> remainingOptatives = (runningOptativeCredits >= 6)
                    ? new ArrayList<>()
                    : remainingSubjects.stream()
                            .filter(s -> Boolean.TRUE.equals(s.getOptative()))
                            .collect(Collectors.toList());

            List<Subject> semesterSubjects = new ArrayList<>();
            int currentCredits = 0;

            if (!distribute) {
                if (!remainingMandatory.isEmpty()) {
                    List<Subject> eligibleMandatory = remainingMandatory.stream()
                            .filter(s -> {
                                for (Subject prereq : s.getPrerequisites()) {
                                    if (!simulatedCompletedIds.contains(prereq.getId())) {
                                        return false;
                                    }
                                }
                                return true;
                            })
                            .collect(Collectors.toList());

                    if (eligibleMandatory.isEmpty()) {
                        break;
                    }

                    eligibleMandatory.sort(Comparator.comparing(Subject::getSemester)
                            .thenComparing(Comparator.comparing(Subject::getWorkload).reversed()));

                    Integer baseSemester = null;
                    for (Subject subject : eligibleMandatory) {
                        if (semesterSubjects.isEmpty()) {
                            baseSemester = subject.getSemester();
                            semesterSubjects.add(subject);
                            currentCredits += subject.getCredits();
                            continue;
                        }

                        boolean isSameSemester = baseSemester != null && baseSemester.equals(subject.getSemester());
                        boolean fitsTarget = (currentCredits + subject.getCredits() <= TARGET_CREDITS);
                        boolean fitsUece = (currentCredits + subject.getCredits() <= UECE_MAX_CREDITS);

                        if (fitsTarget || (isSameSemester && fitsUece) || (currentCredits < TARGET_CREDITS && fitsUece) || currentCredits < MIN_CREDITS) {
                            semesterSubjects.add(subject);
                            currentCredits += subject.getCredits();
                        }
                    }
                } else {
                    List<Subject> eligibleOptatives = remainingOptatives.stream()
                            .filter(s -> {
                                for (Subject prereq : s.getPrerequisites()) {
                                    if (!simulatedCompletedIds.contains(prereq.getId())) {
                                        return false;
                                    }
                                }
                                return true;
                            })
                            .collect(Collectors.toList());

                    if (eligibleOptatives.isEmpty()) {
                        break;
                    }

                    eligibleOptatives.sort(Comparator.comparing(Subject::getName));
                    for (Subject subject : eligibleOptatives) {
                        if (runningOptativeCredits >= 6) {
                            break;
                        }
                        if (currentCredits + subject.getCredits() <= UECE_MAX_CREDITS || semesterSubjects.isEmpty()) {
                            semesterSubjects.add(subject);
                            currentCredits += subject.getCredits();
                            runningOptativeCredits += subject.getCredits();
                        }
                    }
                }
            } else {
                List<Subject> eligibleMandatory = remainingMandatory.stream()
                        .filter(s -> {
                            for (Subject prereq : s.getPrerequisites()) {
                                if (!simulatedCompletedIds.contains(prereq.getId())) {
                                    return false;
                                }
                            }
                            return true;
                        })
                        .collect(Collectors.toList());

                List<Subject> eligibleOptatives = remainingOptatives.stream()
                        .filter(s -> {
                            for (Subject prereq : s.getPrerequisites()) {
                                if (!simulatedCompletedIds.contains(prereq.getId())) {
                                    return false;
                                }
                            }
                            return true;
                        })
                        .collect(Collectors.toList());

                if (eligibleMandatory.isEmpty() && eligibleOptatives.isEmpty()) {
                    break;
                }

                eligibleMandatory.sort(Comparator.comparing(Subject::getSemester)
                        .thenComparing(Comparator.comparing(Subject::getWorkload).reversed()));

                eligibleOptatives.sort(Comparator.comparing(Subject::getName));

                Integer baseSemester = null;
                for (Subject subject : eligibleMandatory) {
                    if (semesterSubjects.isEmpty()) {
                        baseSemester = subject.getSemester();
                        semesterSubjects.add(subject);
                        currentCredits += subject.getCredits();
                        continue;
                    }

                    boolean isSameSemester = baseSemester != null && baseSemester.equals(subject.getSemester());
                    boolean fitsTarget = (currentCredits + subject.getCredits() <= TARGET_CREDITS);
                    boolean fitsUece = (currentCredits + subject.getCredits() <= UECE_MAX_CREDITS);

                    if (fitsTarget || (isSameSemester && fitsUece) || (currentCredits < TARGET_CREDITS && fitsUece) || currentCredits < MIN_CREDITS) {
                        semesterSubjects.add(subject);
                        currentCredits += subject.getCredits();
                    }
                }

                if (!eligibleOptatives.isEmpty()) {
                    Subject optative = eligibleOptatives.get(0);
                    if (runningOptativeCredits < 6 && (currentCredits + optative.getCredits() <= UECE_MAX_CREDITS || semesterSubjects.isEmpty())) {
                        semesterSubjects.add(optative);
                        currentCredits += optative.getCredits();
                        runningOptativeCredits += optative.getCredits();
                    }
                }
            }

            if (semesterSubjects.isEmpty()) {
                break;
            }

            currentLabel = getNextSemesterLabel(currentLabel);

            int totalWorkload = semesterSubjects.stream().mapToInt(Subject::getWorkload).sum();
            List<SubjectResponseDTO> semesterDTOs = semesterSubjects.stream()
                    .map(subjectMapper::toResponseDTO)
                    .collect(Collectors.toList());

            simulatedSemesters.add(new SimulatedSemesterDTO(
                    currentLabel,
                    semesterDTOs,
                    currentCredits,
                    totalWorkload
            ));

            for (Subject s : semesterSubjects) {
                simulatedCompletedIds.add(s.getId());
            }
        }

        return new SimulationResponseDTO(simulatedSemesters, currentLabel);
    }

    private String getNextSemesterLabel(String currentLabel) {
        String[] parts = currentLabel.split("/");
        int year = Integer.parseInt(parts[0]);
        int sem = Integer.parseInt(parts[1]);
        if (sem == 1) {
            return year + "/2";
        } else {
            return (year + 1) + "/1";
        }
    }
}
