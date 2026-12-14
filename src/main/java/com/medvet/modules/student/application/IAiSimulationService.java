package com.medvet.modules.student.application;

import com.medvet.modules.student.dto.request.AiSimulationRequestDTO;
import com.medvet.modules.student.dto.response.AiSimulationResponseDTO;

public interface IAiSimulationService {
    AiSimulationResponseDTO simulateWithAi(String studentEmail, AiSimulationRequestDTO request);
}
