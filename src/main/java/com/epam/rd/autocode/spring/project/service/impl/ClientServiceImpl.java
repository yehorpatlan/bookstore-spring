package com.epam.rd.autocode.spring.project.service.impl;

import com.epam.rd.autocode.spring.project.dto.ClientDTO;
import com.epam.rd.autocode.spring.project.exception.AlreadyExistException;
import com.epam.rd.autocode.spring.project.exception.NotFoundException;
import com.epam.rd.autocode.spring.project.model.Client;
import com.epam.rd.autocode.spring.project.repo.ClientRepository;
import com.epam.rd.autocode.spring.project.service.ClientService;
import lombok.RequiredArgsConstructor;
import org.modelmapper.ModelMapper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ClientServiceImpl implements ClientService {

    private final ClientRepository clientRepository;
    private final ModelMapper modelMapper;
    private final PasswordEncoder encoder;

    private ClientDTO toDTO(Client client) {
        ClientDTO dto = modelMapper.map(client, ClientDTO.class);
        dto.setId(client.getId());
        return dto;
    }

    @Override
    public List<ClientDTO> getAllClients() {
        return clientRepository.findAll().stream()
                .map(this::toDTO)
                .toList();
    }

    @Override
    public Page<ClientDTO> getClientsPage(String keyword, int page, int size, String sortField, String sortDir) {
        String safeSortField = switch (sortField == null ? "" : sortField) {
            case "name", "email", "balance", "id" -> sortField;
            default -> "id";
        };
        Sort.Direction direction = "desc".equalsIgnoreCase(sortDir) ? Sort.Direction.DESC : Sort.Direction.ASC;
        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.max(size, 1), Sort.by(direction, safeSortField));

        String normalizedKeyword = keyword == null ? "" : keyword.trim();
        return clientRepository.searchClients(normalizedKeyword, pageable)
                .map(this::toDTO);
    }

    @Override
    public ClientDTO getClientByEmail(String email) {
        Client client = clientRepository.findByEmail(email)
                .orElseThrow(() -> new NotFoundException("Client not found"));
        return toDTO(client);
    }

    @Transactional
    @Override
    public ClientDTO updateClientByEmail(String email, ClientDTO clientDTO) {
        Client client = clientRepository.findByEmail(email)
                .orElseThrow(() -> new NotFoundException("Client not found"));

        client.setName(clientDTO.getName());
        client.setBalance(clientDTO.getBalance());

        String incomingPassword = clientDTO.getPassword();
        if (incomingPassword != null && !incomingPassword.isBlank() && !isBCryptHash(incomingPassword)) {
            client.setPassword(encoder.encode(incomingPassword));
        }

        Client updated = clientRepository.save(client);
        return toDTO(updated);
    }

    private boolean isBCryptHash(String value) {
        return value.startsWith("$2a$") || value.startsWith("$2b$") || value.startsWith("$2y$");
    }

    @Override
    public void deleteClientByEmail(String email) {
        Client client = clientRepository.findByEmail(email)
                .orElseThrow(() -> new NotFoundException("Client not found"));
        clientRepository.delete(client);
    }

    @Transactional
    @Override
    public ClientDTO addClient(ClientDTO clientDTO) {
        if (clientRepository.findByEmail(clientDTO.getEmail()).isPresent()) {
            throw new AlreadyExistException("Client already exists");
        }
        Client client = modelMapper.map(clientDTO, Client.class);
        client.setPassword(encoder.encode(clientDTO.getPassword()));
        Client created = clientRepository.save(client);
        return toDTO(created);
    }

    @Override
    @Transactional
    public ClientDTO topUpBalance(String email, BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Top-up amount must be greater than zero");
        }

        Client client = clientRepository.findByEmail(email)
                .orElseThrow(() -> new NotFoundException("Client not found"));

        BigDecimal currentBalance = client.getBalance() != null ? client.getBalance() : BigDecimal.ZERO;
        client.setBalance(currentBalance.add(amount));

        Client updated = clientRepository.save(client);
        return toDTO(updated);
    }
}