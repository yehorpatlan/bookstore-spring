package com.epam.rd.autocode.spring.project.controller;

import com.epam.rd.autocode.spring.project.dto.ClientDTO;
import com.epam.rd.autocode.spring.project.exception.NotFoundException;
import com.epam.rd.autocode.spring.project.repo.ClientRepository;
import com.epam.rd.autocode.spring.project.repo.EmployeeRepository;
import com.epam.rd.autocode.spring.project.service.ClientService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ClientController.class)
class ClientControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ClientService clientService;

    @MockBean
    private ClientRepository clientRepository;

    @MockBean
    private EmployeeRepository employeeRepository;

    private ClientDTO sampleClient;

    @BeforeEach
    void setUp() {
        sampleClient = new ClientDTO();
        sampleClient.setEmail("client@example.com");
        sampleClient.setName("John Doe");
        sampleClient.setBalance(BigDecimal.valueOf(150.00));
        sampleClient.setPassword("secret123");
    }

    @Test
    @WithMockUser(username = "client@example.com", roles = "CLIENT")
    void viewProfile_shouldReturnProfileViewWithClient() throws Exception {
        when(clientService.getClientByEmail("client@example.com")).thenReturn(sampleClient);

        mockMvc.perform(get("/clients/profile"))
                .andExpect(status().isOk())
                .andExpect(view().name("client-profile"))
                .andExpect(model().attributeExists("client"))
                .andExpect(model().attribute("client", sampleClient));

        verify(clientService).getClientByEmail("client@example.com");
    }

    @Test
    @WithMockUser(username = "client@example.com", roles = "CLIENT")
    void updateProfile_validData_shouldRedirect() throws Exception {
        mockMvc.perform(post("/clients/profile-update")      // was "/profile-update"
                        .with(csrf())
                        .param("name", "Updated Name")
                        .param("email", "client@example.com")
                        .param("password", "secret123")       // needed: ClientDTO.password is @NotBlank
                        .param("balance", "200.00"))
                .andExpect(status().is3xxRedirection());

        verify(clientService).updateClientByEmail(eq("client@example.com"), any(ClientDTO.class));
    }

    @Test
    @WithMockUser(username = "client@example.com", roles = "CLIENT")
    void updateProfile_invalidData_shouldReturnProfileViewWithErrors() throws Exception {
        mockMvc.perform(post("/clients/profile-update")
                        .with(csrf())
                        .param("name", "")
                        .param("balance", "-50.00"))
                .andExpect(status().isOk())
                .andExpect(view().name("client-profile"))
                .andExpect(model().hasErrors());

        verify(clientService, never()).updateClientByEmail(any(), any());
    }

    @Test
    @WithMockUser(username = "client@example.com", roles = "CLIENT")
    void deleteProfile_shouldDeleteAndRedirectToLogin() throws Exception {
        mockMvc.perform(post("/clients/profile/delete")
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?accountDeleted"));

        verify(clientService).deleteClientByEmail("client@example.com");
    }

    @Test
    @WithMockUser(roles = "EMPLOYEE")
    void getAllClients_shouldReturnClientsView() throws Exception {
        when(clientService.getAllClients()).thenReturn(List.of(sampleClient));

        mockMvc.perform(get("/clients"))
                .andExpect(status().isOk())
                .andExpect(view().name("clients"))
                .andExpect(model().attributeExists("clients"))
                .andExpect(model().attribute("clients", hasSize(1)));

        verify(clientService).getAllClients();
    }

    @Test
    @WithMockUser(roles = "EMPLOYEE")
    void editClientForm_existingClient_shouldReturnEditView() throws Exception {
        when(clientService.getClientByEmail("client@example.com")).thenReturn(sampleClient);

        mockMvc.perform(get("/clients/edit")
                        .param("email", "client@example.com"))
                .andExpect(status().isOk())
                .andExpect(view().name("clients-edit"))
                .andExpect(model().attributeExists("client"))
                .andExpect(model().attribute("client", sampleClient));

        verify(clientService).getClientByEmail("client@example.com");
    }

    @Test
    @WithMockUser(roles = "EMPLOYEE")
    void editClientForm_whenNotFound_shouldReturnErrorView() throws Exception {
        when(clientService.getClientByEmail("missing@example.com"))
                .thenThrow(new NotFoundException("Client not found"));

        mockMvc.perform(get("/clients/edit")
                        .param("email", "missing@example.com"))
                .andExpect(status().isOk())
                .andExpect(view().name("error"))
                .andExpect(model().attribute("errorMessage", "Client not found"));

        verify(clientService).getClientByEmail("missing@example.com");
    }

    @Test
    @WithMockUser(roles = "EMPLOYEE")
    void updateClient_shouldMergeFieldsAndRedirectToClients() throws Exception {
        ClientDTO existing = new ClientDTO();
        existing.setEmail("client@example.com");
        existing.setName("Old Name");
        existing.setBalance(BigDecimal.valueOf(50.00));
        existing.setPassword("oldPass");

        when(clientService.getClientByEmail("client@example.com")).thenReturn(existing);

        mockMvc.perform(post("/clients/edit")
                        .with(csrf())
                        .param("email", "client@example.com")
                        .param("name", "New Name")
                        .param("balance", "300.00")
                        .param("password", "newPass"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/clients?updated"));

        verify(clientService).getClientByEmail("client@example.com");
        verify(clientService).updateClientByEmail(eq("client@example.com"), any(ClientDTO.class));
    }

    @Test
    @WithMockUser(roles = "EMPLOYEE")
    void deleteClient_shouldDeleteAndRedirectToClients() throws Exception {
        mockMvc.perform(post("/clients/delete")
                        .with(csrf())
                        .param("email", "client@example.com"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/clients?deleted"));

        verify(clientService).deleteClientByEmail("client@example.com");
    }

    @Test
    void unauthenticatedUser_shouldBeUnauthorized() throws Exception {
        mockMvc.perform(get("/clients/profile"))
                .andExpect(status().isUnauthorized());
    }
}