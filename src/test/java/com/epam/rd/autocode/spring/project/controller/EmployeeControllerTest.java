package com.epam.rd.autocode.spring.project.controller;

import com.epam.rd.autocode.spring.project.dto.EmployeeDTO;
import com.epam.rd.autocode.spring.project.repo.ClientRepository;
import com.epam.rd.autocode.spring.project.repo.EmployeeRepository;
import com.epam.rd.autocode.spring.project.service.EmployeeService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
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

    private EmployeeDTO sampleEmployee() {
        EmployeeDTO dto = new EmployeeDTO();
        dto.setEmail("employee@example.com");
        dto.setPassword("secret123");
        dto.setName("Olena Koval");
        dto.setPhone("+380501234567");
        return dto;
    }

    @Test
    @WithMockUser(username = "employee@example.com", roles = "EMPLOYEE")
    void employeePage_shouldReturnEmployeesViewWithPageAttributes() throws Exception {
        Page<EmployeeDTO> page = new PageImpl<>(List.of(sampleEmployee()), PageRequest.of(0, 10), 1);
        when(employeeService.getEmployeesPage("", 0, 10, "id", "asc")).thenReturn(page);

        mockMvc.perform(get("/employees"))
                .andExpect(status().isOk())
                .andExpect(view().name("employees"))
                .andExpect(model().attributeExists("employees", "employeePage", "currentPage", "totalPages", "totalItems"))
                .andExpect(model().attribute("reverseSortDir", "desc"));

        verify(employeeService).getEmployeesPage("", 0, 10, "id", "asc");
    }

    @Test
    @WithMockUser(username = "employee@example.com", roles = "EMPLOYEE")
    void employeeProfile_shouldReturnProfileWithEmployeeAttribute() throws Exception {
        EmployeeDTO employee = sampleEmployee();
        when(employeeService.getEmployeeByEmail("employee@example.com")).thenReturn(employee);

        mockMvc.perform(get("/employees/profile"))
                .andExpect(status().isOk())
                .andExpect(view().name("employees"))
                .andExpect(model().attribute("employee", employee));

        verify(employeeService).getEmployeeByEmail("employee@example.com");
    }

    @Test
    @WithMockUser(username = "employee@example.com", roles = "EMPLOYEE")
    void employeeProfileUpdate_validData_shouldUpdateAndRedirect() throws Exception {
        mockMvc.perform(post("/employees/profile/update")
                        .with(csrf())
                        .param("email", "employee@example.com")
                        .param("password", "secret123")
                        .param("name", "Olena Updated")
                        .param("phone", "+380501234567")
                        .param("birthDate", "1995-05-15")
                        .param("salary", "28000"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/employees/profile?updated"));

        verify(employeeService).updateEmployeeByEmail(eq("employee@example.com"), any(EmployeeDTO.class));
    }
}