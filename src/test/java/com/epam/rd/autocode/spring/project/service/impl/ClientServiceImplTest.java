package com.epam.rd.autocode.spring.project.service.impl;

import com.epam.rd.autocode.spring.project.dto.ClientDTO;
import com.epam.rd.autocode.spring.project.exception.AlreadyExistException;
import com.epam.rd.autocode.spring.project.exception.NotFoundException;
import com.epam.rd.autocode.spring.project.model.Client;
import com.epam.rd.autocode.spring.project.repo.ClientRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.modelmapper.ModelMapper;
import org.springframework.data.domain.*;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ClientServiceImplTest {

    @Mock
    private ClientRepository clientRepository;

    @Mock
    private ModelMapper modelMapper;

    @Mock
    private PasswordEncoder encoder;

    @InjectMocks
    private ClientServiceImpl clientService;

    private Client sampleClientEntity() {
        Client client = new Client();
        client.setId(1L);
        client.setEmail("client@example.com");
        client.setName("Ivan Petrenko");
        client.setPassword("$2a$10$existingHashedPassword");
        client.setBalance(BigDecimal.valueOf(500));
        return client;
    }

    private ClientDTO sampleClientDTO() {
        ClientDTO dto = new ClientDTO();
        dto.setId(1L);
        dto.setEmail("client@example.com");
        dto.setName("Ivan Petrenko");
        dto.setPassword("plainPassword");
        dto.setBalance(BigDecimal.valueOf(500));
        return dto;
    }

    @Test
    void getAllClients_shouldMapAllClientsToDTOsWithId() {
        Client client = sampleClientEntity();
        ClientDTO dto = sampleClientDTO();
        when(clientRepository.findAll()).thenReturn(List.of(client));
        when(modelMapper.map(client, ClientDTO.class)).thenReturn(dto);

        List<ClientDTO> result = clientService.getAllClients();

        assertThat(result).hasSize(1).containsExactly(dto);
        assertThat(result.get(0).getId()).isEqualTo(1L);
        verify(clientRepository).findAll();
    }

    @Test
    void getClientsPage_shouldNormalizeKeywordPageSizeAndSort() {
        Client client = sampleClientEntity();
        ClientDTO dto = sampleClientDTO();
        Pageable expectedPageable = PageRequest.of(0, 1, Sort.by(Sort.Direction.DESC, "balance"));
        Page<Client> page = new PageImpl<>(List.of(client), expectedPageable, 1);

        when(clientRepository.searchClients("ivan", expectedPageable)).thenReturn(page);
        when(modelMapper.map(client, ClientDTO.class)).thenReturn(dto);

        Page<ClientDTO> result = clientService.getClientsPage("  ivan  ", -2, 0, "balance", "desc");

        assertThat(result.getContent()).containsExactly(dto);
        verify(clientRepository).searchClients("ivan", expectedPageable);
    }

    @Test
    void getClientsPage_invalidSortField_shouldFallbackToIdAsc() {
        Pageable expectedPageable = PageRequest.of(0, 10, Sort.by(Sort.Direction.ASC, "id"));
        when(clientRepository.searchClients("", expectedPageable)).thenReturn(Page.empty());

        Page<ClientDTO> result = clientService.getClientsPage(null, 0, 10, "invalidField", "asc");

        assertThat(result.isEmpty()).isTrue();
        verify(clientRepository).searchClients("", expectedPageable);
    }

    @Test
    void getClientByEmail_whenFound_shouldReturnDTO() {
        Client client = sampleClientEntity();
        ClientDTO dto = sampleClientDTO();
        when(clientRepository.findByEmail("client@example.com")).thenReturn(Optional.of(client));
        when(modelMapper.map(client, ClientDTO.class)).thenReturn(dto);

        ClientDTO result = clientService.getClientByEmail("client@example.com");

        assertThat(result).isEqualTo(dto);
    }

    @Test
    void getClientByEmail_whenNotFound_shouldThrowNotFoundException() {
        when(clientRepository.findByEmail("missing@example.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> clientService.getClientByEmail("missing@example.com"))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Client not found");
    }

    @Test
    void updateClientByEmail_withPlainPassword_shouldEncodeAndSave() {
        Client existing = sampleClientEntity();
        ClientDTO updateDTO = sampleClientDTO();
        updateDTO.setName("Ivan Updated");
        updateDTO.setBalance(BigDecimal.valueOf(800));
        updateDTO.setPassword("newRawPass");

        Client saved = sampleClientEntity();
        saved.setName("Ivan Updated");
        saved.setBalance(BigDecimal.valueOf(800));
        saved.setPassword("encodedNewPass");

        ClientDTO expectedDTO = sampleClientDTO();
        expectedDTO.setName("Ivan Updated");
        expectedDTO.setBalance(BigDecimal.valueOf(800));

        when(clientRepository.findByEmail("client@example.com")).thenReturn(Optional.of(existing));
        when(encoder.encode("newRawPass")).thenReturn("encodedNewPass");
        when(clientRepository.save(existing)).thenReturn(saved);
        when(modelMapper.map(saved, ClientDTO.class)).thenReturn(expectedDTO);

        ClientDTO result = clientService.updateClientByEmail("client@example.com", updateDTO);

        assertThat(existing.getName()).isEqualTo("Ivan Updated");
        assertThat(existing.getBalance()).isEqualByComparingTo("800");
        assertThat(existing.getPassword()).isEqualTo("encodedNewPass");
        assertThat(result.getName()).isEqualTo("Ivan Updated");
        verify(encoder).encode("newRawPass");
        verify(clientRepository).save(existing);
    }

    @Test
    void updateClientByEmail_withExistingBCryptPassword_shouldNotReencode() {
        Client existing = sampleClientEntity();
        String bcryptPass = "$2b$12$alreadyEncodedPasswordHash";
        existing.setPassword(bcryptPass);

        ClientDTO updateDTO = sampleClientDTO();
        updateDTO.setPassword(bcryptPass);

        when(clientRepository.findByEmail("client@example.com")).thenReturn(Optional.of(existing));
        when(clientRepository.save(existing)).thenReturn(existing);
        when(modelMapper.map(existing, ClientDTO.class)).thenReturn(updateDTO);

        clientService.updateClientByEmail("client@example.com", updateDTO);

        assertThat(existing.getPassword()).isEqualTo(bcryptPass);
        verify(encoder, never()).encode(any());
    }

    @Test
    void updateClientByEmail_whenNotFound_shouldThrowNotFoundException() {
        when(clientRepository.findByEmail("missing@example.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> clientService.updateClientByEmail("missing@example.com", sampleClientDTO()))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Client not found");

        verify(clientRepository, never()).save(any());
    }

    @Test
    void deleteClientByEmail_whenFound_shouldDeleteClient() {
        Client client = sampleClientEntity();
        when(clientRepository.findByEmail("client@example.com")).thenReturn(Optional.of(client));

        clientService.deleteClientByEmail("client@example.com");

        verify(clientRepository).delete(client);
    }

    @Test
    void deleteClientByEmail_whenNotFound_shouldThrowNotFoundException() {
        when(clientRepository.findByEmail("missing@example.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> clientService.deleteClientByEmail("missing@example.com"))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Client not found");

        verify(clientRepository, never()).delete(any());
    }

    @Test
    void addClient_whenNotExists_shouldEncodePasswordAndSave() {
        ClientDTO inputDTO = sampleClientDTO();
        Client mappedEntity = sampleClientEntity();
        mappedEntity.setPassword("plainPassword");

        Client savedEntity = sampleClientEntity();
        savedEntity.setPassword("encodedPlainPassword");

        ClientDTO outputDTO = sampleClientDTO();

        when(clientRepository.findByEmail("client@example.com")).thenReturn(Optional.empty());
        when(modelMapper.map(inputDTO, Client.class)).thenReturn(mappedEntity);
        when(encoder.encode("plainPassword")).thenReturn("encodedPlainPassword");
        when(clientRepository.save(mappedEntity)).thenReturn(savedEntity);
        when(modelMapper.map(savedEntity, ClientDTO.class)).thenReturn(outputDTO);

        ClientDTO result = clientService.addClient(inputDTO);

        assertThat(mappedEntity.getPassword()).isEqualTo("encodedPlainPassword");
        assertThat(result).isEqualTo(outputDTO);
        verify(clientRepository).save(mappedEntity);
    }

    @Test
    void addClient_whenAlreadyExists_shouldThrowAlreadyExistException() {
        when(clientRepository.findByEmail("client@example.com")).thenReturn(Optional.of(sampleClientEntity()));

        assertThatThrownBy(() -> clientService.addClient(sampleClientDTO()))
                .isInstanceOf(AlreadyExistException.class)
                .hasMessage("Client already exists");

        verify(clientRepository, never()).save(any());
    }

    @Test
    void topUpBalance_validAmount_shouldAddToBalanceAndSave() {
        Client client = sampleClientEntity();
        client.setBalance(BigDecimal.valueOf(500));

        Client saved = sampleClientEntity();
        saved.setBalance(BigDecimal.valueOf(750));

        ClientDTO expectedDTO = sampleClientDTO();
        expectedDTO.setBalance(BigDecimal.valueOf(750));

        when(clientRepository.findByEmail("client@example.com")).thenReturn(Optional.of(client));
        when(clientRepository.save(client)).thenReturn(saved);
        when(modelMapper.map(saved, ClientDTO.class)).thenReturn(expectedDTO);

        ClientDTO result = clientService.topUpBalance("client@example.com", BigDecimal.valueOf(250));

        assertThat(client.getBalance()).isEqualByComparingTo("750");
        assertThat(result.getBalance()).isEqualByComparingTo("750");
        verify(clientRepository).save(client);
    }

    @Test
    void topUpBalance_zeroOrNegativeAmount_shouldThrowIllegalArgumentException() {
        assertThatThrownBy(() -> clientService.topUpBalance("client@example.com", BigDecimal.ZERO))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Top-up amount must be greater than zero");

        assertThatThrownBy(() -> clientService.topUpBalance("client@example.com", BigDecimal.valueOf(-10)))
                .isInstanceOf(IllegalArgumentException.class);

        verifyNoInteractions(clientRepository);
    }

    @Test
    void topUpBalance_whenClientNotFound_shouldThrowNotFoundException() {
        when(clientRepository.findByEmail("missing@example.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> clientService.topUpBalance("missing@example.com", BigDecimal.valueOf(100)))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Client not found");
    }
}