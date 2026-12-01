package com.epam.rd.autocode.spring.project.service.impl;

import com.epam.rd.autocode.spring.project.dto.BookItemDTO;
import com.epam.rd.autocode.spring.project.dto.OrderDTO;
import com.epam.rd.autocode.spring.project.exception.InsufficientBalanceException;
import com.epam.rd.autocode.spring.project.exception.InsufficientStockException;
import com.epam.rd.autocode.spring.project.exception.NotFoundException;
import com.epam.rd.autocode.spring.project.model.*;
import com.epam.rd.autocode.spring.project.model.enums.OrderStatus;
import com.epam.rd.autocode.spring.project.repo.BookRepository;
import com.epam.rd.autocode.spring.project.repo.ClientRepository;
import com.epam.rd.autocode.spring.project.repo.EmployeeRepository;
import com.epam.rd.autocode.spring.project.repo.OrderRepository;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderServiceImplTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private ClientRepository clientRepository;

    @Mock
    private EmployeeRepository employeeRepository;

    @Mock
    private BookRepository bookRepository;

    @InjectMocks
    private OrderServiceImpl orderService;

    private Client sampleClient() {
        Client client = new Client();
        client.setId(1L);
        client.setEmail("client@example.com");
        client.setName("Ivan Petrenko");
        client.setBalance(BigDecimal.valueOf(1000));
        return client;
    }

    private Employee sampleEmployee() {
        Employee employee = new Employee();
        employee.setId(2L);
        employee.setEmail("emp@example.com");
        employee.setName("Olena Koval");
        return employee;
    }

    private Book sampleBook() {
        Book book = new Book();
        book.setId(10L);
        book.setName("Clean Code");
        book.setPrice(BigDecimal.valueOf(500));
        book.setQuantity(10);
        return book;
    }

    private Order sampleOrderEntity(OrderStatus status) {
        Client client = sampleClient();
        Book book = sampleBook();

        Order order = new Order();
        order.setId(100L);
        order.setClient(client);
        order.setOrderDate(LocalDateTime.of(2026, 12, 1, 12, 0));
        order.setPrice(BigDecimal.valueOf(500));
        order.setStatus(status);

        BookItem item = new BookItem();
        item.setId(1L);
        item.setOrder(order);
        item.setBook(book);
        item.setQuantity(1);
        order.setBookItems(List.of(item));
        return order;
    }

    private OrderDTO sampleOrderDTO() {
        OrderDTO dto = new OrderDTO();
        dto.setClientEmail("client@example.com");
        dto.setOrderDate(LocalDateTime.of(2026, 12, 1, 12, 0));
        dto.setPrice(BigDecimal.valueOf(500));
        dto.setBookItems(List.of(new BookItemDTO("Clean Code", 1)));
        return dto;
    }

    @Test
    void getOrdersByClient_shouldReturnMappedOrders() {
        Order order = sampleOrderEntity(OrderStatus.PENDING);
        when(orderRepository.findByClientEmail("client@example.com")).thenReturn(List.of(order));

        List<OrderDTO> result = orderService.getOrdersByClient("client@example.com");

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getId()).isEqualTo(100L);
        assertThat(result.get(0).getClientEmail()).isEqualTo("client@example.com");
    }

    @Test
    void getOrdersByEmployee_shouldReturnMappedOrders() {
        Order order = sampleOrderEntity(OrderStatus.CONFIRMED);
        order.setEmployee(sampleEmployee());
        when(orderRepository.findByEmployeeEmail("emp@example.com")).thenReturn(List.of(order));

        List<OrderDTO> result = orderService.getOrdersByEmployee("emp@example.com");

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getEmployeeEmail()).isEqualTo("emp@example.com");
    }

    @Test
    void getOrdersPage_shouldNormalizeInputsAndSort() {
        Order order = sampleOrderEntity(OrderStatus.PENDING);
        Pageable expectedPageable = PageRequest.of(0, 1, Sort.by(Sort.Direction.ASC, "price"));
        Page<Order> page = new PageImpl<>(List.of(order), expectedPageable, 1);

        when(orderRepository.searchOrders("client@example.com", "clean", expectedPageable)).thenReturn(page);

        Page<OrderDTO> result = orderService.getOrdersPage("  client@example.com  ", "  clean  ", -1, 0, "price", "asc");

        assertThat(result.getContent()).hasSize(1);
        verify(orderRepository).searchOrders("client@example.com", "clean", expectedPageable);
    }

    @Test
    void getOrdersPage_invalidSortField_shouldFallbackToIdDesc() {
        Pageable expectedPageable = PageRequest.of(0, 10, Sort.by(Sort.Direction.DESC, "id"));
        when(orderRepository.searchOrders("", "", expectedPageable)).thenReturn(Page.empty());

        Page<OrderDTO> result = orderService.getOrdersPage(null, null, 0, 10, "unknown", "desc");

        assertThat(result.isEmpty()).isTrue();
        verify(orderRepository).searchOrders("", "", expectedPageable);
    }

    @Test
    void addOrder_validData_shouldCreatePendingOrder() {
        Client client = sampleClient();
        Book book = sampleBook();
        OrderDTO inputDTO = sampleOrderDTO();
        Order savedOrder = sampleOrderEntity(OrderStatus.PENDING);

        when(clientRepository.findByEmail("client@example.com")).thenReturn(Optional.of(client));
        when(bookRepository.findByName("Clean Code")).thenReturn(Optional.of(book));
        when(orderRepository.save(any(Order.class))).thenReturn(savedOrder);

        OrderDTO result = orderService.addOrder(inputDTO);

        assertThat(result.getId()).isEqualTo(100L);
        assertThat(result.getStatus()).isEqualTo(OrderStatus.PENDING);
        assertThat(result.getBookItems()).hasSize(1);
        verify(orderRepository).save(any(Order.class));
    }

    @Test
    void addOrder_insufficientBalance_shouldThrowInsufficientBalanceException() {
        Client client = sampleClient();
        client.setBalance(BigDecimal.valueOf(100));
        OrderDTO inputDTO = sampleOrderDTO();
        inputDTO.setPrice(BigDecimal.valueOf(500));

        when(clientRepository.findByEmail("client@example.com")).thenReturn(Optional.of(client));

        assertThatThrownBy(() -> orderService.addOrder(inputDTO))
                .isInstanceOf(InsufficientBalanceException.class)
                .hasMessage("Insufficient funds on client balance");

        verify(orderRepository, never()).save(any());
    }

    @Test
    void addOrder_insufficientStock_shouldThrowInsufficientStockException() {
        Client client = sampleClient();
        Book book = sampleBook();
        book.setQuantity(1);

        OrderDTO inputDTO = sampleOrderDTO();
        inputDTO.setBookItems(List.of(new BookItemDTO("Clean Code", 5)));

        when(clientRepository.findByEmail("client@example.com")).thenReturn(Optional.of(client));
        when(bookRepository.findByName("Clean Code")).thenReturn(Optional.of(book));

        assertThatThrownBy(() -> orderService.addOrder(inputDTO))
                .isInstanceOf(InsufficientStockException.class)
                .hasMessage("Not enough books in stock for: Clean Code");

        verify(orderRepository, never()).save(any());
    }

    @Test
    void confirmOrder_pendingOrder_shouldDeductBalanceAndStockAndConfirm() {
        Order order = sampleOrderEntity(OrderStatus.PENDING);
        Employee employee = sampleEmployee();

        when(orderRepository.findById(100L)).thenReturn(Optional.of(order));
        when(employeeRepository.findByEmail("emp@example.com")).thenReturn(Optional.of(employee));

        orderService.confirmOrder(100L, "emp@example.com");

        assertThat(order.getClient().getBalance()).isEqualByComparingTo("500");
        assertThat(order.getBookItems().get(0).getBook().getQuantity()).isEqualTo(9);
        assertThat(order.getEmployee()).isEqualTo(employee);
        assertThat(order.getStatus()).isEqualTo(OrderStatus.CONFIRMED);
        verify(bookRepository).save(any(Book.class));
        verify(clientRepository).save(any(Client.class));
        verify(orderRepository).save(order);
    }

    @Test
    void confirmOrder_alreadyConfirmedOrCancelled_shouldDoNothing() {
        Order order = sampleOrderEntity(OrderStatus.CONFIRMED);
        Employee employee = sampleEmployee();

        when(orderRepository.findById(100L)).thenReturn(Optional.of(order));
        when(employeeRepository.findByEmail("emp@example.com")).thenReturn(Optional.of(employee));

        orderService.confirmOrder(100L, "emp@example.com");

        verify(clientRepository, never()).save(any());
        verify(bookRepository, never()).save(any());
    }

    @Test
    void cancelOrder_confirmedOrder_shouldRestoreBalanceAndStockAndCancel() {
        Order order = sampleOrderEntity(OrderStatus.CONFIRMED);
        order.getClient().setBalance(BigDecimal.valueOf(500));
        order.getBookItems().get(0).getBook().setQuantity(9);

        when(orderRepository.findById(100L)).thenReturn(Optional.of(order));

        orderService.cancelOrder(100L);

        assertThat(order.getClient().getBalance()).isEqualByComparingTo("1000");
        assertThat(order.getBookItems().get(0).getBook().getQuantity()).isEqualTo(10);
        assertThat(order.getStatus()).isEqualTo(OrderStatus.CANCELLED);
        verify(bookRepository).save(any(Book.class));
        verify(clientRepository).save(any(Client.class));
        verify(orderRepository).save(order);
    }

    @Test
    void cancelOrder_notFound_shouldThrowEntityNotFoundException() {
        when(orderRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> orderService.cancelOrder(999L))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessage("Order not found: 999");
    }

    @Test
    void getAllOrders_shouldReturnAllMappedOrders() {
        Order order = sampleOrderEntity(OrderStatus.PENDING);
        when(orderRepository.findAll()).thenReturn(List.of(order));

        List<OrderDTO> result = orderService.getAllOrders();

        assertThat(result).hasSize(1);
    }
}