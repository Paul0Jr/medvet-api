package com.medvet.dto;

import java.time.LocalDate;

public record SubjectResponseDTO(Integer code,
        String name,

        Integer workload,

        String description,

        Integer semester,

        Boolean optative,

        Integer credits,
        
        LocalDate created_at

) {
}
