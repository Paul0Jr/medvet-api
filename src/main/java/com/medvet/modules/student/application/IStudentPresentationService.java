package com.medvet.modules.student.application;

import org.springframework.ui.Model;
import org.springframework.security.core.userdetails.UserDetails;

public interface IStudentPresentationService {
    void populateStudentProfileModel(UserDetails userDetails, Model model);
}
