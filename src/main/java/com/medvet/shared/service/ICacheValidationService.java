package com.medvet.shared.service;

import java.time.LocalDateTime;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.context.request.WebRequest;

public interface ICacheValidationService {
    boolean checkNotModified(WebRequest webRequest, HttpServletResponse response, LocalDateTime lastModified);
}
