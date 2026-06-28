package com.medvet.modules.professor.application;

import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.ui.Model;

import com.medvet.modules.professor.dto.response.ProfessorResponseDTO;
import com.medvet.modules.subject.application.ISubjectService;
import com.medvet.modules.subject.dto.response.SubjectResponseDTO;

@Service
public class ProfessorPresentationService implements IProfessorPresentationService {

    private final IProfessorService professorService;
    private final ISubjectService subjectService;

    public ProfessorPresentationService(IProfessorService professorService, ISubjectService subjectService) {
        this.professorService = professorService;
        this.subjectService = subjectService;
    }

    @Override
    public void populateProfessorModel(Model model) {
        List<ProfessorResponseDTO> professors = professorService.findAllWithSubjects();
        professors.sort(java.util.Comparator.comparing(p -> p.name().toLowerCase()));

        List<SubjectResponseDTO> subjects = subjectService.findAll();
        subjects.sort(java.util.Comparator.comparing(SubjectResponseDTO::name));

        model.addAttribute("professors", professors);
        model.addAttribute("subjects", subjects);
    }
}
