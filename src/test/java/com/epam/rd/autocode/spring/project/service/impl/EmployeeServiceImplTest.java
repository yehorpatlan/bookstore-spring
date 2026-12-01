package com.epam.rd.autocode.spring.project.service.impl;

import com.epam.rd.autocode.spring.project.dto.EmployeeDTO;
import com.epam.rd.autocode.spring.project.exception.AlreadyExistException;
import com.epam.rd.autocode.spring.project.exception.NotFoundException;
import com.epam.rd.autocode.spring.project.model.Employee;
import com.epam.rd.autocode.spring.project.repo.EmployeeRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.modelmapper.ModelMapper;
import org.springframework.data.domain.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EmployeeServiceImplTest {

    @Mock
    private EmployeeRepository employeeRepository;

    @Mock
    private ModelMapper modelMapper;

    @InjectMocks
    private EmployeeServiceImpl employeeService;

    private Employee sampleEmployeeEntity() {
        Employee employee = new Employee();
        employee.setId(1L);
        employee.setEmail("employee@example.com");
        employee.setPassword("secret123");
        employee.setName("Olena Koval");
        employee.setPhone("+380501234567");
        employee.setBirthDate(LocalDate.of(1995, 5, 15));
        return employee;
    }

    private EmployeeDTO sampleEmployeeDTO() {
        EmployeeDTO dto = new EmployeeDTO();
        dto.setEmail("employee@example.com");
        dto.setPassword("secret123");
        dto.setName("Olena Koval");
        dto.setPhone("+380501234567");
        dto.setBirthDate(LocalDate.of(1995, 5, 15));
        return dto;
    }

    @Test
    void getAllEmployees_shouldMapAllEmployeesToDTOs() {
        Employee employee = sampleEmployeeEntity();
        EmployeeDTO dto = sampleEmployeeDTO();
        when(employeeRepository.findAll()).thenReturn(List.of(employee));
        when(modelMapper.map(employee, EmployeeDTO.class)).thenReturn(dto);

        List<EmployeeDTO> result = employeeService.getAllEmployees();

        assertThat(result).hasSize(1).containsExactly(dto);
        verify(employeeRepository).findAll();
        verify(modelMapper).map(employee, EmployeeDTO.class);
    }

    @Test
    void getEmployeesPage_shouldNormalizeKeywordPageSizeAndSort() {
        Employee employee = sampleEmployeeEntity();
        EmployeeDTO dto = sampleEmployeeDTO();
        Pageable expectedPageable = PageRequest.of(0, 1, Sort.by(Sort.Direction.DESC, "birthDate"));
        Page<Employee> page = new PageImpl<>(List.of(employee), expectedPageable, 1);

        when(employeeRepository.searchEmployees("olena", expectedPageable)).thenReturn(page);
        when(modelMapper.map(employee, EmployeeDTO.class)).thenReturn(dto);

        Page<EmployeeDTO> result = employeeService.getEmployeesPage("  olena  ", -1, 0, "birthDate", "desc");

        assertThat(result.getContent()).containsExactly(dto);
        assertThat(result.getTotalElements()).isEqualTo(1);
        verify(employeeRepository).searchEmployees("olena", expectedPageable);
    }

    @Test
    void getEmployeesPage_invalidSortField_shouldFallbackToIdAsc() {
        Pageable expectedPageable = PageRequest.of(0, 10, Sort.by(Sort.Direction.ASC, "id"));
        when(employeeRepository.searchEmployees("", expectedPageable)).thenReturn(Page.empty());

        Page<EmployeeDTO> result = employeeService.getEmployeesPage(null, 0, 10, "invalidField", "asc");

        assertThat(result.isEmpty()).isTrue();
        verify(employeeRepository).searchEmployees("", expectedPageable);
    }

    @Test
    void getEmployeeByEmail_whenFound_shouldReturnMappedDTO() {
        Employee employee = sampleEmployeeEntity();
        EmployeeDTO dto = sampleEmployeeDTO();
        when(employeeRepository.findByEmail("employee@example.com")).thenReturn(Optional.of(employee));
        when(modelMapper.map(employee, EmployeeDTO.class)).thenReturn(dto);

        EmployeeDTO result = employeeService.getEmployeeByEmail("employee@example.com");

        assertThat(result).isEqualTo(dto);
    }

    @Test
    void getEmployeeByEmail_whenNotFound_shouldThrowNotFoundException() {
        when(employeeRepository.findByEmail("missing@example.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> employeeService.getEmployeeByEmail("missing@example.com"))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Employee not found");
    }

    @Test
    void updateEmployeeByEmail_whenFound_shouldUpdateFieldsAndSave() {
        Employee existing = sampleEmployeeEntity();
        EmployeeDTO updateDTO = sampleEmployeeDTO();
        updateDTO.setName("Olena Updated");
        updateDTO.setPassword("newPass123");
        updateDTO.setPhone("+380671112233");
        updateDTO.setBirthDate(LocalDate.of(1996, 2, 20));

        Employee saved = sampleEmployeeEntity();
        saved.setName("Olena Updated");
        saved.setPassword("newPass123");
        saved.setPhone("+380671112233");
        saved.setBirthDate(LocalDate.of(1996, 2, 20));

        EmployeeDTO expectedDTO = sampleEmployeeDTO();
        expectedDTO.setName("Olena Updated");
        expectedDTO.setPhone("+380671112233");
        expectedDTO.setBirthDate(LocalDate.of(1996, 2, 20));

        when(employeeRepository.findByEmail("employee@example.com")).thenReturn(Optional.of(existing));
        when(employeeRepository.save(existing)).thenReturn(saved);
        when(modelMapper.map(saved, EmployeeDTO.class)).thenReturn(expectedDTO);

        EmployeeDTO result = employeeService.updateEmployeeByEmail("employee@example.com", updateDTO);

        assertThat(existing.getName()).isEqualTo("Olena Updated");
        assertThat(existing.getPassword()).isEqualTo("newPass123");
        assertThat(existing.getPhone()).isEqualTo("+380671112233");
        assertThat(existing.getBirthDate()).isEqualTo(LocalDate.of(1996, 2, 20));
        assertThat(result.getName()).isEqualTo("Olena Updated");
        verify(employeeRepository).save(existing);
    }

    @Test
    void updateEmployeeByEmail_whenNotFound_shouldThrowNotFoundException() {
        when(employeeRepository.findByEmail("missing@example.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> employeeService.updateEmployeeByEmail("missing@example.com", sampleEmployeeDTO()))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Employee not found");

        verify(employeeRepository, never()).save(any());
    }

    @Test
    void deleteEmployeeByEmail_whenFound_shouldDeleteEmployee() {
        Employee employee = sampleEmployeeEntity();
        when(employeeRepository.findByEmail("employee@example.com")).thenReturn(Optional.of(employee));

        employeeService.deleteEmployeeByEmail("employee@example.com");

        verify(employeeRepository).delete(employee);
    }

    @Test
    void deleteEmployeeByEmail_whenNotFound_shouldThrowNotFoundException() {
        when(employeeRepository.findByEmail("missing@example.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> employeeService.deleteEmployeeByEmail("missing@example.com"))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Employee not found");

        verify(employeeRepository, never()).delete(any());
    }

    @Test
    void addEmployee_whenNotExists_shouldMapAndSave() {
        EmployeeDTO inputDTO = sampleEmployeeDTO();
        Employee mappedEntity = sampleEmployeeEntity();
        Employee savedEntity = sampleEmployeeEntity();
        EmployeeDTO outputDTO = sampleEmployeeDTO();

        when(employeeRepository.findByEmail("employee@example.com")).thenReturn(Optional.empty());
        when(modelMapper.map(inputDTO, Employee.class)).thenReturn(mappedEntity);
        when(employeeRepository.save(mappedEntity)).thenReturn(savedEntity);
        when(modelMapper.map(savedEntity, EmployeeDTO.class)).thenReturn(outputDTO);

        EmployeeDTO result = employeeService.addEmployee(inputDTO);

        assertThat(result).isEqualTo(outputDTO);
        verify(employeeRepository).save(mappedEntity);
    }

    @Test
    void addEmployee_whenAlreadyExists_shouldThrowAlreadyExistException() {
        when(employeeRepository.findByEmail("employee@example.com")).thenReturn(Optional.of(sampleEmployeeEntity()));

        assertThatThrownBy(() -> employeeService.addEmployee(sampleEmployeeDTO()))
                .isInstanceOf(AlreadyExistException.class)
                .hasMessage("Employee already exists");

        verify(employeeRepository, never()).save(any());
    }
}