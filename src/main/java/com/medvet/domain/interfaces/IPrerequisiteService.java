package com.medvet.domain.interfaces;

public interface IPrerequisiteService {
    void addPrerequisite(Long subjectId, Long prerequisiteId);

    void removePrerequisite(Long subjectId, Long prerequisiteId);
}
