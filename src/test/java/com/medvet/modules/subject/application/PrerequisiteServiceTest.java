package com.medvet.modules.subject.application;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.medvet.modules.subject.domain.entity.Subject;
import com.medvet.modules.subject.infrastructure.repository.SubjectRepository;
import com.medvet.shared.exception.InvalidOperationException;

@ExtendWith(MockitoExtension.class)
class PrerequisiteServiceTest {

    @Mock
    private SubjectRepository repository;

    @Mock
    private com.medvet.shared.service.ICacheVersionService cacheVersionService;

    private PrerequisiteService service;

    private Subject subject1;
    private Subject subject2;
    private Subject subject3;

    @BeforeEach
    void setUp() {
        service = new PrerequisiteService(repository, cacheVersionService);

        subject1 = new Subject();
        subject1.setId(1L);
        subject1.setName("Anatomia I");

        subject2 = new Subject();
        subject2.setId(2L);
        subject2.setName("Anatomia II");

        subject3 = new Subject();
        subject3.setId(3L);
        subject3.setName("Anatomia III");
    }

    @Test
    void addPrerequisite_ShouldAddWhenNoCycle() {
        // Arrange
        when(repository.findById(2L)).thenReturn(Optional.of(subject2));
        when(repository.findById(1L)).thenReturn(Optional.of(subject1));

        // Act
        service.addPrerequisite(2L, 1L);

        // Assert
        assertTrue(subject2.getPrerequisites().contains(subject1));
        verify(repository).save(subject2);
    }

    @Test
    void addPrerequisite_ShouldThrowException_WhenSelfPrerequisite() {
        // Act & Assert
        assertThrows(InvalidOperationException.class, () -> service.addPrerequisite(1L, 1L));
    }

    @Test
    void addPrerequisite_ShouldThrowException_WhenDirectCycle() {
        // Arrange
        // Setup direct cycle: subject2 already has subject1 as prerequisite,
        // and we try to add subject2 as prerequisite to subject1.
        subject2.addPrerequisite(subject1);

        when(repository.findById(1L)).thenReturn(Optional.of(subject1));
        when(repository.findById(2L)).thenReturn(Optional.of(subject2));

        // Act & Assert
        assertThrows(InvalidOperationException.class, () -> service.addPrerequisite(1L, 2L));
    }

    @Test
    void addPrerequisite_ShouldThrowException_WhenIndirectCycle() {
        // Arrange
        // Setup indirect cycle: 3 depends on 2, 2 depends on 1.
        // Try to add 3 as prerequisite to 1.
        subject3.addPrerequisite(subject2);
        subject2.addPrerequisite(subject1);

        when(repository.findById(1L)).thenReturn(Optional.of(subject1));
        when(repository.findById(3L)).thenReturn(Optional.of(subject3));
        // Need mocks for traversal
        when(repository.findById(2L)).thenReturn(Optional.of(subject2));

        // Act & Assert
        assertThrows(InvalidOperationException.class, () -> service.addPrerequisite(1L, 3L));
    }
}
