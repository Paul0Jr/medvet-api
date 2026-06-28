package com.medvet.modules.subject.application;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.springframework.stereotype.Service;
import org.springframework.ui.Model;

import com.medvet.modules.subject.dto.response.SubjectResponseDTO;

@Service
public class GradePresentationService implements IGradePresentationService {

    private final ISubjectService subjectService;

    public GradePresentationService(ISubjectService subjectService) {
        this.subjectService = subjectService;
    }

    @Override
    public void populateGradeModel(Model model) {
        Map<Integer, List<SubjectResponseDTO>> semesters = new TreeMap<>();
        for (int i = 1; i <= 12; i++) {
            semesters.put(i, new ArrayList<>());
        }

        List<SubjectResponseDTO> subjects = subjectService.findAll();
        for (SubjectResponseDTO subject : subjects) {
            if (Boolean.TRUE.equals(subject.optative())) {
                semesters.get(12).add(subject);
            } else if (subject.semester() != null) {
                semesters.computeIfAbsent(subject.semester(), k -> new ArrayList<>()).add(subject);
            }
        }

        // Sort subjects by code within each semester
        for (List<SubjectResponseDTO> list : semesters.values()) {
            list.sort(java.util.Comparator.comparing(SubjectResponseDTO::code));
        }

        List<SubjectResponseDTO> allSubjects = new ArrayList<>(subjects);
        allSubjects.sort(java.util.Comparator.comparing(SubjectResponseDTO::name));
        model.addAttribute("subjects", allSubjects);
        model.addAttribute("semesters", semesters);
    }
}
