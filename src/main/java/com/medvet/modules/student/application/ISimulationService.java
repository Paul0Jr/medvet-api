package com.medvet.modules.student.application;

import java.util.List;
import com.medvet.modules.student.dto.response.SimulationResponseDTO;
import com.medvet.modules.subject.dto.response.SubjectResponseDTO;

public interface ISimulationService {
    List<SubjectResponseDTO> getEligibleSubjects(String studentEmail);
    SimulationResponseDTO simulateSemesters(String studentEmail, List<Long> selectedSubjectIds, Boolean distributeOptatives);
}
