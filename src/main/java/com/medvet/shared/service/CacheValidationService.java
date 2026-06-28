package com.medvet.shared.service;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Collection;
import java.util.stream.Collectors;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.WebRequest;

import jakarta.servlet.http.HttpServletResponse;

@Service
public class CacheValidationService implements ICacheValidationService {

    @Override
    public boolean checkNotModified(WebRequest webRequest, HttpServletResponse response, LocalDateTime lastModified) {
        response.setHeader("Cache-Control", "no-cache, must-revalidate");

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String username = "";
        String authorities = "";

        if (auth != null) {
            username = auth.getName();
            Collection<? extends GrantedAuthority> auths = auth.getAuthorities();
            authorities = auths.stream()
                    .map(GrantedAuthority::getAuthority)
                    .sorted()
                    .collect(Collectors.joining(","));
        }

        long epochSecond = 0L;
        if (lastModified != null) {
            epochSecond = lastModified.toEpochSecond(ZoneOffset.UTC);
        }

        String etag = "\"" + username + "_" + authorities + "_" + epochSecond + "\"";
        return webRequest.checkNotModified(etag);
    }
}
