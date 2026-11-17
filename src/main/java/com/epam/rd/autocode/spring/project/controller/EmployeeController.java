package com.epam.rd.autocode.spring.project.controller;

import com.epam.rd.autocode.spring.project.dto.EmployeeDTO;
import com.epam.rd.autocode.spring.project.service.EmployeeService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequiredArgsConstructor
@PreAuthorize("hasRole('EMPLOYEE')")
@RequestMapping("/employees")
public class EmployeeController {
    // TODO Place your code here
    private final EmployeeService employeeService;

    @GetMapping
    public String employeePage(Model model) {
        model.addAttribute("employees", employeeService.getAllEmployees());
        return "employees/list";
    }

    @GetMapping("/profile")
    public String employeeProfile(Model model, Authentication authentication) {
        EmployeeDTO employeeDTO =  employeeService.getEmployeeByEmail(authentication.getName());
        model.addAttribute("employee", employeeDTO);
        return "employees/profile";
    }

    @PostMapping("/profile/update")
    public String employeeProfileUpdate(@Valid @ModelAttribute("employee") EmployeeDTO employeeDTO, BindingResult bindingResult, Authentication authentication ) {
        if (bindingResult.hasErrors()) {
            return "employees/profile";
        }
        employeeService.updateEmployeeByEmail(authentication.getName(), employeeDTO);
        return "redirect:/employees/profile?updated";
    }
}
