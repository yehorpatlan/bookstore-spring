package com.epam.rd.autocode.spring.project.controller;

import com.epam.rd.autocode.spring.project.dto.EmployeeDTO;
import com.epam.rd.autocode.spring.project.exception.NotFoundException;
import com.epam.rd.autocode.spring.project.repo.ClientRepository;
import com.epam.rd.autocode.spring.project.repo.EmployeeRepository;
import com.epam.rd.autocode.spring.project.service.EmployeeService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(EmployeeController.class)
class EmployeeControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private EmployeeService employeeService;

    @MockBean
    private ClientRepository clientRepository;

    @MockBean
    private EmployeeRepository employeeRepository;

    private EmployeeDTO sampleEmployee;

    @BeforeEach
    void setUp() {
        sampleEmployee = new EmployeeDTO();
        sampleEmployee.setEmail("employee@example.com");
        sampleEmployee.setName("Jane Smith");
        sampleEmployee.setPhone("+380501234567");
        sampleEmployee.setBirthDate(LocalDate.of(1995, 5, 15));
        sampleEmployee.setPassword("password123");
    }

    @Test
    @WithMockUser(username = "employee@example.com", roles = "EMPLOYEE")
    void employeePage_shouldReturnEmployeesViewWithList() throws Exception {
        when(employeeService.getAllEmployees()).thenReturn(List.of(sampleEmployee));

        mockMvc.perform(get("/employees"))
                .andExpect(status().isOk())
                .andExpect(view().name("employees"))
                .andExpect(model().attributeExists("employees"))
                .andExpect(model().attribute("employees", hasSize(1)));

        verify(employeeService).getAllEmployees();
    }

    @Test
    @WithMockUser(username = "employee@example.com", roles = "EMPLOYEE")
    void employeeProfile_shouldReturnEmployeesViewWithEmployee() throws Exception {
        when(employeeService.getEmployeeByEmail("employee@example.com")).thenReturn(sampleEmployee);

        mockMvc.perform(get("/employees/profile"))
                .andExpect(status().isOk())
                .andExpect(view().name("employees"))
                .andExpect(model().attributeExists("employee"))
                .andExpect(model().attribute("employee", sampleEmployee));

        verify(employeeService).getEmployeeByEmail("employee@example.com");
    }

    @Test
    @WithMockUser(username = "employee@example.com", roles = "EMPLOYEE")
    void employeeProfile_whenNotFound_shouldReturnErrorView() throws Exception {
        when(employeeService.getEmployeeByEmail("employee@example.com"))
                .thenThrow(new NotFoundException("Employee not found"));

        mockMvc.perform(get("/employees/profile"))
                .andExpect(status().isOk())
                .andExpect(view().name("error"))
                .andExpect(model().attribute("errorMessage", "Employee not found"));

        verify(employeeService).getEmployeeByEmail("employee@example.com");
    }

    @Test
    @WithMockUser(username = "employee@example.com", roles = "EMPLOYEE")
    void employeeProfileUpdate_validData_shouldRedirectToProfile() throws Exception {
        mockMvc.perform(post("/employees/profile/update")
                        .with(csrf())
                        .param("email", "employee@example.com")
                        .param("name", "Jane Updated")
                        .param("phone", "+380507654321")
                        .param("birthDate", "1995-05-15")
                        .param("salary", "3000.00")
                        .param("password", "newPassword123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/employees/profile?updated"));

        verify(employeeService).updateEmployeeByEmail(eq("employee@example.com"), any(EmployeeDTO.class));
    }

    @Test
    @WithMockUser(username = "employee@example.com", roles = "EMPLOYEE")
    void employeeProfileUpdate_invalidData_shouldReturnEmployeesViewWithErrors() throws Exception {
        mockMvc.perform(post("/employees/profile/update")
                        .with(csrf())
                        .param("name", "")
                        .param("salary", "-100.00"))
                .andExpect(status().isOk())
                .andExpect(view().name("employees"))
                .andExpect(model().hasErrors());

        verify(employeeService, never()).updateEmployeeByEmail(any(), any());
    }

    @Test
    void unauthenticatedUser_shouldBeUnauthorized() throws Exception {
        mockMvc.perform(get("/employees"))
                .andExpect(status().isUnauthorized());
    }
}