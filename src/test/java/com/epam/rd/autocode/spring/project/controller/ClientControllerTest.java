package com.epam.rd.autocode.spring.project.controller;

import com.epam.rd.autocode.spring.project.dto.ClientDTO;
import com.epam.rd.autocode.spring.project.repo.ClientRepository;
import com.epam.rd.autocode.spring.project.repo.EmployeeRepository;
import com.epam.rd.autocode.spring.project.service.ClientService;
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

import static org.mockito.ArgumentMatchers.*;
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

    private ClientDTO sampleClient() {
        ClientDTO dto = new ClientDTO();
        dto.setEmail("client@example.com");
        dto.setName("Ivan Petrenko");
        dto.setBalance(BigDecimal.valueOf(1000));
        return dto;
    }

    @Test
    @WithMockUser(username = "client@example.com", roles = "CLIENT")
    void viewProfile_shouldReturnClientProfileView() throws Exception {
        ClientDTO client = sampleClient();
        when(clientService.getClientByEmail("client@example.com")).thenReturn(client);

        mockMvc.perform(get("/clients/profile"))
                .andExpect(status().isOk())
                .andExpect(view().name("client-profile"))
                .andExpect(model().attribute("client", client));

        verify(clientService).getClientByEmail("client@example.com");
    }

    @Test
    @WithMockUser(username = "client@example.com", roles = "CLIENT")
    void updateProfile_validWithTopUp_shouldUpdateAndTopUpBalance() throws Exception {
        mockMvc.perform(post("/clients/profile-update")
                        .with(csrf())
                        .param("email", "client@example.com")
                        .param("password", "password123")
                        .param("name", "Ivan Updated")
                        .param("balance", "1000")
                        .param("topUpAmount", "250"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/clients/profile?updated"))
                .andExpect(flash().attribute("topUpSuccess", true));

        verify(clientService).updateClientByEmail(eq("client@example.com"), any(ClientDTO.class));
        verify(clientService).topUpBalance("client@example.com", BigDecimal.valueOf(250));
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
    void getAllClients_shouldReturnClientsPageView() throws Exception {
        Page<ClientDTO> page = new PageImpl<>(List.of(sampleClient()), PageRequest.of(0, 10), 1);
        when(clientService.getClientsPage("", 0, 10, "id", "asc")).thenReturn(page);

        mockMvc.perform(get("/clients"))
                .andExpect(status().isOk())
                .andExpect(view().name("clients"))
                .andExpect(model().attributeExists("clients", "clientPage", "currentPage", "totalPages", "totalItems"))
                .andExpect(model().attribute("reverseSortDir", "desc"));

        verify(clientService).getClientsPage("", 0, 10, "id", "asc");
    }

    @Test
    @WithMockUser(roles = "EMPLOYEE")
    void editClientForm_shouldReturnEditViewWithClient() throws Exception {
        ClientDTO client = sampleClient();
        when(clientService.getClientByEmail("client@example.com")).thenReturn(client);

        mockMvc.perform(get("/clients/edit")
                        .param("email", "client@example.com"))
                .andExpect(status().isOk())
                .andExpect(view().name("clients-edit"))
                .andExpect(model().attribute("client", client));
    }

    @Test
    @WithMockUser(roles = "EMPLOYEE")
    void updateClient_shouldFetchExistingAndUpdate() throws Exception {
        ClientDTO existing = sampleClient();
        when(clientService.getClientByEmail("client@example.com")).thenReturn(existing);

        mockMvc.perform(post("/clients/edit")
                        .with(csrf())
                        .param("email", "client@example.com")
                        .param("name", "New Name")
                        .param("balance", "1500")
                        .param("password", "secret123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/clients?updated"));

        verify(clientService).updateClientByEmail(eq("client@example.com"), any(ClientDTO.class));
    }

    @Test
    @WithMockUser(roles = "EMPLOYEE")
    void deleteClient_shouldDeleteAndRedirect() throws Exception {
        mockMvc.perform(post("/clients/delete")
                        .with(csrf())
                        .param("email", "client@example.com"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/clients?deleted"));

        verify(clientService).deleteClientByEmail("client@example.com");
    }

    @Test
    @WithMockUser(username = "client@example.com", roles = "CLIENT")
    void topUpBalance_validAmount_shouldTopUpAndRedirect() throws Exception {
        mockMvc.perform(post("/clients/top-up")
                        .with(csrf())
                        .param("amount", "100"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/profile"))
                .andExpect(flash().attribute("messageKey", "profile.topup.success"));

        verify(clientService).topUpBalance("client@example.com", BigDecimal.valueOf(100));
    }

    @Test
    @WithMockUser(username = "client@example.com", roles = "CLIENT")
    void topUpBalance_invalidAmount_shouldSetErrorFlashAttribute() throws Exception {
        mockMvc.perform(post("/clients/top-up")
                        .with(csrf())
                        .param("amount", "0"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/profile"))
                .andExpect(flash().attribute("errorKey", "profile.topup.invalid_amount"));

        verify(clientService, never()).topUpBalance(anyString(), any());
    }
}