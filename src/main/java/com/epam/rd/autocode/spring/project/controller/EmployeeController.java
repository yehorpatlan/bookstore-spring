package com.epam.rd.autocode.spring.project.controller;

import com.epam.rd.autocode.spring.project.dto.EmployeeDTO;
import com.epam.rd.autocode.spring.project.service.EmployeeService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;

@Controller
@RequiredArgsConstructor
@PreAuthorize("hasRole('EMPLOYEE')")
@RequestMapping("/employees")
public class EmployeeController {

    private final EmployeeService employeeService;

    @PreAuthorize("hasRole('EMPLOYEE')")
    @GetMapping
    public String employeePage(@RequestParam(defaultValue = "") String keyword,
                               @RequestParam(defaultValue = "0") int page,
                               @RequestParam(defaultValue = "10") int size,
                               @RequestParam(defaultValue = "id") String sortField,
                               @RequestParam(defaultValue = "asc") String sortDir,
                               Model model) {
        Page<EmployeeDTO> employeePage = employeeService.getEmployeesPage(keyword, page, size, sortField, sortDir);

        model.addAttribute("employees", employeePage.getContent());
        model.addAttribute("employeePage", employeePage);
        model.addAttribute("currentPage", employeePage.getNumber());
        model.addAttribute("totalPages", employeePage.getTotalPages());
        model.addAttribute("totalItems", employeePage.getTotalElements());
        model.addAttribute("keyword", keyword);
        model.addAttribute("size", size);
        model.addAttribute("sortField", sortField);
        model.addAttribute("sortDir", sortDir);
        model.addAttribute("reverseSortDir", "asc".equalsIgnoreCase(sortDir) ? "desc" : "asc");
        return "employees";
    }

    @GetMapping("/profile")
    public String employeeProfile(Model model, Authentication authentication) {
        EmployeeDTO employeeDTO = employeeService.getEmployeeByEmail(authentication.getName());
        model.addAttribute("employee", employeeDTO);
        return "employees";
    }

    @PostMapping("/profile/update")
    public String employeeProfileUpdate(@Valid @ModelAttribute("employee") EmployeeDTO employeeDTO, BindingResult bindingResult, Authentication authentication) {
        if (bindingResult.hasErrors()) {
            return "employees";
        }
        employeeService.updateEmployeeByEmail(authentication.getName(), employeeDTO);
        return "redirect:/employees/profile?updated";
    }
}