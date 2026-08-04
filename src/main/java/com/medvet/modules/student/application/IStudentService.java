package com.medvet.modules.student.application;


import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.medvet.modules.student.dto.request.StudentRequestDTO;
import com.medvet.modules.student.dto.response.StudentResponseDTO;

public interface IStudentService {
    StudentResponseDTO create(StudentRequestDTO dto);

    StudentResponseDTO findById(Long id);

    StudentResponseDTO findByEmail(String email);

    Page<StudentResponseDTO> findAll(Pageable pageable);

    StudentResponseDTO update(Long id, StudentRequestDTO dto);

    StudentResponseDTO updateName(Long id, String name);

    void delete(Long id);

    @org.springframework.transaction.annotation.Transactional
    boolean activateAccount(String token);

    void sendRecoveryEmail(String email);

    void resetPassword(String token, String newPassword);

    void resendVerificationEmail(String email);
}
