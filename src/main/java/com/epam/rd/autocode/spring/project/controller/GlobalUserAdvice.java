package com.epam.rd.autocode.spring.project.controller;

import com.epam.rd.autocode.spring.project.repo.ClientRepository;
import com.epam.rd.autocode.spring.project.repo.EmployeeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

@ControllerAdvice
@RequiredArgsConstructor
public class GlobalUserAdvice {

    private final ClientRepository clientRepository;
    private final EmployeeRepository employeeRepository;

    @ModelAttribute("currentUserName")
    public String populateCurrentUserName(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getPrincipal())) {
            return null;
        }
        String email = authentication.getName();
        return clientRepository.findByEmail(email)
                .map(c -> c.getName())
                .orElseGet(() -> employeeRepository.findByEmail(email)
                        .map(e -> e.getName())
                        .orElse(email));
    }
}