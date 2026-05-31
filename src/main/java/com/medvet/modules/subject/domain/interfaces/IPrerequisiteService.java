package com.medvet.modules.subject.domain.interfaces;

public interface IPrerequisiteService {
    void addPrerequisite(Long subjectId, Long prerequisiteId);

    void removePrerequisite(Long subjectId, Long prerequisiteId);

    void isValidPrerequisitePath(Long s1, Long s2);
}
