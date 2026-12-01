package com.epam.rd.autocode.spring.project.controller;

import com.epam.rd.autocode.spring.project.model.Client;
import com.epam.rd.autocode.spring.project.model.Employee;
import com.epam.rd.autocode.spring.project.repo.ClientRepository;
import com.epam.rd.autocode.spring.project.repo.EmployeeRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.Authentication;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GlobalUserAdviceTest {

    @Mock
    private ClientRepository clientRepository;

    @Mock
    private EmployeeRepository employeeRepository;

    @InjectMocks
    private GlobalUserAdvice globalUserAdvice;

    @Test
    void populateCurrentUserName_whenNullOrAnonymous_shouldReturnNull() {
        assertThat(globalUserAdvice.populateCurrentUserName(null)).isNull();

        Authentication anonymous = new TestingAuthenticationToken("anonymousUser", "pw");
        anonymous.setAuthenticated(true);
        assertThat(globalUserAdvice.populateCurrentUserName(anonymous)).isNull();
    }

    @Test
    void populateCurrentUserName_forClient_shouldReturnClientName() {
        Authentication auth = new TestingAuthenticationToken("client@example.com", "pw");
        auth.setAuthenticated(true);
        Client client = new Client(1L, "client@example.com", "pass", "Ivan Client", BigDecimal.ZERO);
        when(clientRepository.findByEmail("client@example.com")).thenReturn(Optional.of(client));

        assertThat(globalUserAdvice.populateCurrentUserName(auth)).isEqualTo("Ivan Client");
    }

    @Test
    void populateCurrentUserName_forEmployee_shouldReturnEmployeeName() {
        Authentication auth = new TestingAuthenticationToken("emp@example.com", "pw");
        auth.setAuthenticated(true);
        Employee employee = new Employee();
        employee.setEmail("emp@example.com");
        employee.setName("Oleh Employee");
        when(clientRepository.findByEmail("emp@example.com")).thenReturn(Optional.empty());
        when(employeeRepository.findByEmail("emp@example.com")).thenReturn(Optional.of(employee));

        assertThat(globalUserAdvice.populateCurrentUserName(auth)).isEqualTo("Oleh Employee");
    }

    @Test
    void populateCurrentUserName_whenNotInRepositories_shouldFallbackToEmail() {
        Authentication auth = new TestingAuthenticationToken("unknown@example.com", "pw");
        auth.setAuthenticated(true);
        when(clientRepository.findByEmail("unknown@example.com")).thenReturn(Optional.empty());
        when(employeeRepository.findByEmail("unknown@example.com")).thenReturn(Optional.empty());

        assertThat(globalUserAdvice.populateCurrentUserName(auth)).isEqualTo("unknown@example.com");
    }
}