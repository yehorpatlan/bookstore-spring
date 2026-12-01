package com.epam.rd.autocode.spring.project.controller;

import com.epam.rd.autocode.spring.project.model.Client;
import com.epam.rd.autocode.spring.project.model.Employee;
import com.epam.rd.autocode.spring.project.repo.ClientRepository;
import com.epam.rd.autocode.spring.project.repo.EmployeeRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ProfileController.class)
class ProfileControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ClientRepository clientRepository;

    @MockBean
    private EmployeeRepository employeeRepository;

    @MockBean
    private PasswordEncoder passwordEncoder;

    private Client sampleClient() {
        Client client = new Client();
        client.setEmail("client@example.com");
        client.setName("Ivan Petrenko");
        client.setPassword("encodedOldPass");
        return client;
    }

    private Employee sampleEmployee() {
        Employee employee = new Employee();
        employee.setEmail("emp@example.com");
        employee.setName("Olena Koval");
        employee.setPassword("encodedEmpPass");
        employee.setPhone("+380501234567");
        employee.setBirthDate(LocalDate.of(1995, 5, 15));
        return employee;
    }

    @Test
    @WithMockUser(username = "client@example.com", roles = "CLIENT")
    void showProfile_forClient_shouldReturnProfileView() throws Exception {
        Client client = sampleClient();
        when(clientRepository.findByEmail("client@example.com")).thenReturn(Optional.of(client));

        mockMvc.perform(get("/profile"))
                .andExpect(status().isOk())
                .andExpect(view().name("profile"))
                .andExpect(model().attribute("user", client))
                .andExpect(model().attribute("isClient", true));
    }

    @Test
    @WithMockUser(username = "emp@example.com", roles = "EMPLOYEE")
    void showProfile_forEmployee_shouldReturnProfileView() throws Exception {
        Employee employee = sampleEmployee();
        when(clientRepository.findByEmail("emp@example.com")).thenReturn(Optional.empty());
        when(employeeRepository.findByEmail("emp@example.com")).thenReturn(Optional.of(employee));

        mockMvc.perform(get("/profile"))
                .andExpect(status().isOk())
                .andExpect(view().name("profile"))
                .andExpect(model().attribute("user", employee))
                .andExpect(model().attribute("isClient", false));
    }

    @Test
    @WithMockUser(username = "client@example.com", roles = "CLIENT")
    void updateProfile_forClient_shouldSaveAndRedirect() throws Exception {
        Client client = sampleClient();
        when(clientRepository.findByEmail("client@example.com")).thenReturn(Optional.of(client));

        mockMvc.perform(post("/profile/update")
                        .with(csrf())
                        .param("name", "Ivan Updated"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/profile"))
                .andExpect(flash().attribute("message", "Особисті дані успішно оновлено."));

        verify(clientRepository).save(client);
    }

    @Test
    @WithMockUser(username = "emp@example.com", roles = "EMPLOYEE")
    void updateProfile_forEmployee_shouldUpdateFieldsAndSave() throws Exception {
        Employee employee = sampleEmployee();
        when(clientRepository.findByEmail("emp@example.com")).thenReturn(Optional.empty());
        when(employeeRepository.findByEmail("emp@example.com")).thenReturn(Optional.of(employee));

        mockMvc.perform(post("/profile/update")
                        .with(csrf())
                        .param("name", "Olena Updated")
                        .param("phone", "+380671112233")
                        .param("birthDate", "1996-01-10"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/profile"))
                .andExpect(flash().attribute("message", "Особисті дані успішно оновлено."));

        verify(employeeRepository).save(employee);
    }

    @Test
    @WithMockUser(username = "client@example.com", roles = "CLIENT")
    void changePassword_validOldPassword_shouldEncodeAndSave() throws Exception {
        Client client = sampleClient();
        when(clientRepository.findByEmail("client@example.com")).thenReturn(Optional.of(client));
        when(passwordEncoder.matches("oldPass123", "encodedOldPass")).thenReturn(true);
        when(passwordEncoder.encode("newPass123")).thenReturn("encodedNewPass");

        mockMvc.perform(post("/profile/password")
                        .with(csrf())
                        .param("oldPassword", "oldPass123")
                        .param("newPassword", "newPass123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/profile"))
                .andExpect(flash().attribute("message", "Пароль успішно змінено."));

        verify(clientRepository).save(client);
    }

    @Test
    @WithMockUser(username = "client@example.com", roles = "CLIENT")
    void changePassword_wrongOldPassword_shouldSetErrorFlash() throws Exception {
        Client client = sampleClient();
        when(clientRepository.findByEmail("client@example.com")).thenReturn(Optional.of(client));
        when(passwordEncoder.matches("wrongPass", "encodedOldPass")).thenReturn(false);

        mockMvc.perform(post("/profile/password")
                        .with(csrf())
                        .param("oldPassword", "wrongPass")
                        .param("newPassword", "newPass123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/profile"))
                .andExpect(flash().attribute("errorMessage", "Невірний старий пароль."));

        verify(clientRepository, never()).save(any());
    }

    @Test
    @WithMockUser(username = "client@example.com", roles = "CLIENT")
    void changePassword_blankNewPassword_shouldSetErrorFlash() throws Exception {
        mockMvc.perform(post("/profile/password")
                        .with(csrf())
                        .param("oldPassword", "oldPass123")
                        .param("newPassword", "   "))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/profile"))
                .andExpect(flash().attribute("errorMessage", "Новий пароль не може бути порожнім."));

        verify(clientRepository, never()).save(any());
    }
}