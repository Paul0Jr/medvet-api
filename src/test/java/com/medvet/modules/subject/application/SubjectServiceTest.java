package com.medvet.modules.subject.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.when;

import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.medvet.modules.subject.domain.entity.Subject;
import com.medvet.modules.subject.dto.response.SubjectResponseDTO;
import com.medvet.modules.subject.infrastructure.mapper.ISubjectMapper;
import com.medvet.modules.subject.infrastructure.repository.SubjectRepository;

@ExtendWith(MockitoExtension.class)
class SubjectServiceTest {

    @Mock
    private SubjectRepository repository;

    @Mock
    private ISubjectMapper mapper;

    @Mock
    private com.medvet.shared.service.ICacheVersionService cacheVersionService;

    private SubjectService service;

    @BeforeEach
    void setUp() {
        service = new SubjectService(repository, mapper, cacheVersionService);
    }

    @Test
    void findAll_ShouldReturnMappedResponseDTOs() {
        // Arrange
        Subject subject1 = new Subject();
        Subject subject2 = new Subject();
        List<Subject> subjects = Arrays.asList(subject1, subject2);

        SubjectResponseDTO dto1 = new SubjectResponseDTO(
            1L, 101, "Anatomia I", 60, 1, false, 4, null, null, null
        );
        SubjectResponseDTO dto2 = new SubjectResponseDTO(
            2L, 102, "Citologia", 60, 1, false, 4, null, null, null
        );

        when(repository.findAllWithAssociations()).thenReturn(subjects);
        when(mapper.toResponseDTO(subject1)).thenReturn(dto1);
        when(mapper.toResponseDTO(subject2)).thenReturn(dto2);

        // Act
        List<SubjectResponseDTO> result = service.findAll();

        // Assert
        assertNotNull(result);
        assertEquals(2, result.size());
        assertEquals(dto1, result.get(0));
        assertEquals(dto2, result.get(1));
    }
}
