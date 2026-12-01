package com.epam.rd.autocode.spring.project.controller;

import com.epam.rd.autocode.spring.project.exception.NotFoundException;
import com.epam.rd.autocode.spring.project.model.Client;
import com.epam.rd.autocode.spring.project.model.Employee;
import com.epam.rd.autocode.spring.project.repo.ClientRepository;
import com.epam.rd.autocode.spring.project.repo.EmployeeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;

@Controller
@RequestMapping("/profile")
@RequiredArgsConstructor
public class ProfileController {

    private final ClientRepository clientRepository;
    private final EmployeeRepository employeeRepository;
    private final PasswordEncoder passwordEncoder;

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public String showProfile(Model model, Authentication authentication) {
        String email = authentication.getName();
        var clientOpt = clientRepository.findByEmail(email);
        if (clientOpt.isPresent()) {
            model.addAttribute("user", clientOpt.get());
            model.addAttribute("isClient", true);
            return "profile";
        }
        Employee employee = employeeRepository.findByEmail(email)
                .orElseThrow(() -> new NotFoundException("User not found"));
        model.addAttribute("user", employee);
        model.addAttribute("isClient", false);
        return "profile";
    }

    @PostMapping("/update")
    @PreAuthorize("isAuthenticated()")
    public String updateProfile(@RequestParam String name,
                                @RequestParam(required = false) String phone,
                                @RequestParam(required = false) LocalDate birthDate,
                                Authentication authentication,
                                RedirectAttributes redirectAttributes) {
        String email = authentication.getName();
        var clientOpt = clientRepository.findByEmail(email);
        if (clientOpt.isPresent()) {
            Client client = clientOpt.get();
            client.setName(name);
            clientRepository.save(client);
        } else {
            Employee employee = employeeRepository.findByEmail(email)
                    .orElseThrow(() -> new NotFoundException("User not found"));
            employee.setName(name);
            if (phone != null) employee.setPhone(phone);
            if (birthDate != null) employee.setBirthDate(birthDate);
            employeeRepository.save(employee);
        }
        redirectAttributes.addFlashAttribute("message", "Особисті дані успішно оновлено.");
        return "redirect:/profile";
    }

    @PostMapping("/password")
    @PreAuthorize("isAuthenticated()")
    public String changePassword(@RequestParam String oldPassword,
                                 @RequestParam String newPassword,
                                 Authentication authentication,
                                 RedirectAttributes redirectAttributes) {
        if (newPassword == null || newPassword.isBlank()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Новий пароль не може бути порожнім.");
            return "redirect:/profile";
        }

        String email = authentication.getName();
        var clientOpt = clientRepository.findByEmail(email);
        if (clientOpt.isPresent()) {
            Client client = clientOpt.get();
            if (!passwordEncoder.matches(oldPassword, client.getPassword())) {
                redirectAttributes.addFlashAttribute("errorMessage", "Невірний старий пароль.");
                return "redirect:/profile";
            }
            client.setPassword(passwordEncoder.encode(newPassword));
            clientRepository.save(client);
        } else {
            Employee employee = employeeRepository.findByEmail(email)
                    .orElseThrow(() -> new NotFoundException("User not found"));
            if (!passwordEncoder.matches(oldPassword, employee.getPassword())) {
                redirectAttributes.addFlashAttribute("errorMessage", "Невірний старий пароль.");
                return "redirect:/profile";
            }
            employee.setPassword(passwordEncoder.encode(newPassword));
            employeeRepository.save(employee);
        }

        redirectAttributes.addFlashAttribute("message", "Пароль успішно змінено.");
        return "redirect:/profile";
    }
}