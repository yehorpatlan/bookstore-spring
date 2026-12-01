package com.epam.rd.autocode.spring.project.controller;

import com.epam.rd.autocode.spring.project.conf.SecurityConfig;
import com.epam.rd.autocode.spring.project.exception.NotFoundException;
import com.epam.rd.autocode.spring.project.model.Client;
import com.epam.rd.autocode.spring.project.model.Employee;
import com.epam.rd.autocode.spring.project.repo.ClientRepository;
import com.epam.rd.autocode.spring.project.repo.EmployeeRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ProfileController.class)
@Import(SecurityConfig.class)
class ProfileControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ClientRepository clientRepository;

    @MockBean
    private EmployeeRepository employeeRepository;

    @MockBean
    private PasswordEncoder passwordEncoder;

    @Test
    @WithMockUser(username = "client@example.com", roles = "CLIENT")
    void showProfile_forClient_shouldReturnProfileView() throws Exception {
        Client client = new Client(1L, "client@example.com", "encodedPass", "Client Name", BigDecimal.ZERO);
        when(clientRepository.findByEmail("client@example.com")).thenReturn(Optional.of(client));

        mockMvc.perform(get("/profile"))
                .andExpect(status().isOk())
                .andExpect(view().name("profile"))
                .andExpect(model().attribute("user", client))
                .andExpect(model().attribute("isClient", true));
    }

    @Test
    @WithMockUser(username = "employee@example.com", roles = "EMPLOYEE")
    void showProfile_forEmployee_shouldReturnProfileView() throws Exception {
        Employee employee = new Employee();
        employee.setId(2L);
        employee.setEmail("employee@example.com");
        employee.setName("Employee Name");
        when(clientRepository.findByEmail("employee@example.com")).thenReturn(Optional.empty());
        when(employeeRepository.findByEmail("employee@example.com")).thenReturn(Optional.of(employee));

        mockMvc.perform(get("/profile"))
                .andExpect(status().isOk())
                .andExpect(view().name("profile"))
                .andExpect(model().attribute("user", employee))
                .andExpect(model().attribute("isClient", false));
    }

    @Test
    @WithMockUser(username = "missing@example.com", roles = "CLIENT")
    void showProfile_whenUserNotFound_shouldThrowNotFoundException() throws Exception {
        when(clientRepository.findByEmail("missing@example.com")).thenReturn(Optional.empty());
        when(employeeRepository.findByEmail("missing@example.com")).thenReturn(Optional.empty());

        mockMvc.perform(get("/profile"))
                .andExpect(result -> assertThatException(result.getResolvedException()));
    }

    @Test
    @WithMockUser(username = "client@example.com", roles = "CLIENT")
    void updateProfile_forClient_shouldUpdateNameAndRedirect() throws Exception {
        Client client = new Client(1L, "client@example.com", "encodedPass", "Old Name", BigDecimal.ZERO);
        when(clientRepository.findByEmail("client@example.com")).thenReturn(Optional.of(client));

        mockMvc.perform(post("/profile/update")
                        .with(csrf())
                        .param("name", "New Client Name"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/profile"))
                .andExpect(flash().attributeExists("message"));

        assertThatNameAndSave(client, "New Client Name");
        verify(clientRepository).save(client);
    }

    @Test
    @WithMockUser(username = "employee@example.com", roles = "EMPLOYEE")
    void updateProfile_forEmployee_shouldUpdateFieldsAndRedirect() throws Exception {
        Employee employee = new Employee();
        employee.setEmail("employee@example.com");
        employee.setName("Old Emp Name");
        when(clientRepository.findByEmail("employee@example.com")).thenReturn(Optional.empty());
        when(employeeRepository.findByEmail("employee@example.com")).thenReturn(Optional.of(employee));

        mockMvc.perform(post("/profile/update")
                        .with(csrf())
                        .param("name", "Updated Employee")
                        .param("phone", "+380501234567")
                        .param("birthDate", "1995-05-10"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/profile"))
                .andExpect(flash().attributeExists("message"));

        verify(employeeRepository).save(argThat(emp ->
                "Updated Employee".equals(emp.getName()) &&
                        "+380501234567".equals(emp.getPhone()) &&
                        LocalDate.of(1995, 5, 10).equals(emp.getBirthDate())
        ));
    }

    @Test
    @WithMockUser(username = "client@example.com", roles = "CLIENT")
    void changePassword_validOldPassword_shouldEncodeNewPasswordAndRedirect() throws Exception {
        Client client = new Client(1L, "client@example.com", "oldEncoded", "Client", BigDecimal.ZERO);
        when(clientRepository.findByEmail("client@example.com")).thenReturn(Optional.of(client));
        when(passwordEncoder.matches("oldPass123", "oldEncoded")).thenReturn(true);
        when(passwordEncoder.encode("newPass123")).thenReturn("newEncoded");

        mockMvc.perform(post("/profile/password")
                        .with(csrf())
                        .param("oldPassword", "oldPass123")
                        .param("newPassword", "newPass123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/profile"))
                .andExpect(flash().attributeExists("message"));

        verify(passwordEncoder).encode("newPass123");
        verify(clientRepository).save(argThat(c -> "newEncoded".equals(c.getPassword())));
    }

    @Test
    @WithMockUser(username = "client@example.com", roles = "CLIENT")
    void changePassword_wrongOldPassword_shouldNotSaveAndSetErrorFlash() throws Exception {
        Client client = new Client(1L, "client@example.com", "oldEncoded", "Client", BigDecimal.ZERO);
        when(clientRepository.findByEmail("client@example.com")).thenReturn(Optional.of(client));
        when(passwordEncoder.matches("wrongPass", "oldEncoded")).thenReturn(false);

        mockMvc.perform(post("/profile/password")
                        .with(csrf())
                        .param("oldPassword", "wrongPass")
                        .param("newPassword", "newPass123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/profile"))
                .andExpect(flash().attributeExists("errorMessage"));

        verify(clientRepository, never()).save(any());
    }

    @Test
    @WithMockUser(username = "client@example.com", roles = "CLIENT")
    void changePassword_blankNewPassword_shouldSetErrorFlashWithoutSaving() throws Exception {
        mockMvc.perform(post("/profile/password")
                        .with(csrf())
                        .param("oldPassword", "oldPass123")
                        .param("newPassword", "   "))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/profile"))
                .andExpect(flash().attributeExists("errorMessage"));

        verify(clientRepository, never()).save(any());
        verify(employeeRepository, never()).save(any());
    }

    private void assertThatNameAndSave(Client client, String expectedName) {
        if (!expectedName.equals(client.getName())) {
            throw new AssertionError("Expected name: " + expectedName + ", actual: " + client.getName());
        }
    }

    private void assertThatException(Throwable ex) {
        if (!(ex instanceof NotFoundException)) {
            throw new AssertionError("Expected NotFoundException, got: " + ex);
        }
    }
}