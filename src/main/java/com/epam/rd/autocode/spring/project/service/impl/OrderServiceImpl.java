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
import com.epam.rd.autocode.spring.project.service.OrderService;
import jakarta.persistence.EntityNotFoundException;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {

    private final OrderRepository orderRepository;
    private final ClientRepository clientRepository;
    private final EmployeeRepository employeeRepository;
    private final BookRepository bookRepository;

    @Override
    public List<OrderDTO> getOrdersByClient(String clientEmail) {
        return orderRepository.findByClientEmail(clientEmail).stream()
                .map(this::mapToDTO)
                .toList();
    }

    @Override
    public List<OrderDTO> getOrdersByEmployee(String employeeEmail) {
        return orderRepository.findByEmployeeEmail(employeeEmail).stream()
                .map(this::mapToDTO)
                .toList();
    }

    @Override
    public Page<OrderDTO> getOrdersPage(String clientEmail, String keyword, int page, int size, String sortField, String sortDir) {
        String safeSortField = switch (sortField == null ? "" : sortField) {
            case "orderDate", "price", "status", "id" -> sortField;
            default -> "id";
        };
        Sort.Direction direction = "asc".equalsIgnoreCase(sortDir) ? Sort.Direction.ASC : Sort.Direction.DESC;
        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.max(size, 1), Sort.by(direction, safeSortField));

        String normalizedEmail = clientEmail == null ? "" : clientEmail.trim();
        String normalizedKeyword = keyword == null ? "" : keyword.trim();

        return orderRepository.searchOrders(normalizedEmail, normalizedKeyword, pageable)
                .map(this::mapToDTO);
    }

    @Override
    @Transactional
    public OrderDTO addOrder(OrderDTO orderDTO) {
        Client client = clientRepository.findByEmail(orderDTO.getClientEmail())
                .orElseThrow(() -> new NotFoundException("Client not found"));

        BigDecimal orderPrice = orderDTO.getPrice() != null ? orderDTO.getPrice() : BigDecimal.ZERO;
        BigDecimal currentBalance = client.getBalance() != null ? client.getBalance() : BigDecimal.ZERO;

        if (currentBalance.compareTo(orderPrice) < 0) {
            throw new InsufficientBalanceException("Insufficient funds on client balance");
        }

        List<BookItem> items = new ArrayList<>();
        for (BookItemDTO itemDTO : orderDTO.getBookItems()) {
            int orderedQty = itemDTO.getQuantity() != null ? itemDTO.getQuantity() : 0;
            if (orderedQty <= 0) {
                throw new IllegalArgumentException("Invalid quantity for book: " + itemDTO.getBookName());
            }

            Book book = bookRepository.findByName(itemDTO.getBookName())
                    .orElseThrow(() -> new NotFoundException("Book not found: " + itemDTO.getBookName()));

            int availableQty = book.getQuantity() != null ? book.getQuantity() : 0;
            if (availableQty < orderedQty) {
                throw new InsufficientStockException(
                        "Not enough books in stock for: " + book.getName()
                );
            }

            BookItem bookItem = new BookItem();
            bookItem.setBook(book);
            bookItem.setQuantity(orderedQty);
            items.add(bookItem);
        }

        Order order = new Order();
        order.setClient(client);
        order.setOrderDate(orderDTO.getOrderDate());
        order.setPrice(orderPrice);

        if (orderDTO.getEmployeeEmail() != null) {
            Employee employee = employeeRepository.findByEmail(orderDTO.getEmployeeEmail())
                    .orElseThrow(() -> new NotFoundException("Employee not found"));
            order.setEmployee(employee);
        }

        for (BookItem item : items) {
            item.setOrder(order);
        }

        order.setBookItems(items);
        order.setStatus(OrderStatus.PENDING);
        Order savedOrder = orderRepository.save(order);
        return mapToDTO(savedOrder);
    }

    private OrderDTO mapToDTO(Order order) {
        OrderDTO orderDTO = new OrderDTO();
        orderDTO.setId(order.getId());
        orderDTO.setClientEmail(order.getClient().getEmail());
        if (order.getEmployee() != null) {
            orderDTO.setEmployeeEmail(order.getEmployee().getEmail());
        }
        orderDTO.setOrderDate(order.getOrderDate());
        orderDTO.setPrice(order.getPrice());
        orderDTO.setStatus(order.getStatus());

        List<BookItemDTO> bookItems = order.getBookItems().stream()
                .map(item -> new BookItemDTO(item.getBook().getName(), item.getQuantity()))
                .toList();
        orderDTO.setBookItems(bookItems);
        return orderDTO;
    }

    @Override
    @Transactional
    public void confirmOrder(Long id, String employeeEmail) {
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Order not found"));

        Employee employee = employeeRepository.findByEmail(employeeEmail)
                .orElseThrow(() -> new NotFoundException("Employee not found"));

        if (order.getStatus() == OrderStatus.CONFIRMED || order.getStatus() == OrderStatus.CANCELLED) {
            return;
        }

        Client client = order.getClient();
        BigDecimal orderPrice = order.getPrice() != null ? order.getPrice() : BigDecimal.ZERO;
        BigDecimal currentBalance = client.getBalance() != null ? client.getBalance() : BigDecimal.ZERO;

        if (currentBalance.compareTo(orderPrice) < 0) {
            throw new InsufficientBalanceException("Insufficient funds on client balance");
        }

        for (BookItem item : order.getBookItems()) {
            Book book = item.getBook();
            int orderedQty = item.getQuantity() != null ? item.getQuantity() : 0;
            int availableQty = book.getQuantity() != null ? book.getQuantity() : 0;

            if (availableQty < orderedQty) {
                throw new InsufficientStockException(
                        "Not enough books in stock for: " + book.getName()
                );
            }

            book.setQuantity(availableQty - orderedQty);
            bookRepository.save(book);
        }

        client.setBalance(currentBalance.subtract(orderPrice));
        clientRepository.save(client);

        order.setEmployee(employee);
        order.setStatus(OrderStatus.CONFIRMED);
        orderRepository.save(order);
    }

    @Override
    public List<OrderDTO> getAllOrders() {
        return orderRepository.findAll().stream().map(this::mapToDTO).toList();
    }

    @Override
    @Transactional
    public void cancelOrder(Long id) {
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Order not found: " + id));

        if (order.getStatus() == OrderStatus.CANCELLED) {
            return;
        }

        boolean wasConfirmed = order.getStatus() == OrderStatus.CONFIRMED;
        if (wasConfirmed) {
            for (BookItem item : order.getBookItems()) {
                Book book = item.getBook();
                int orderedQty = item.getQuantity() != null ? item.getQuantity() : 0;
                int currentQty = book.getQuantity() != null ? book.getQuantity() : 0;
                book.setQuantity(currentQty + orderedQty);
                bookRepository.save(book);
            }

            Client client = order.getClient();
            if (client != null && order.getPrice() != null) {
                BigDecimal currentBalance = client.getBalance() != null ? client.getBalance() : BigDecimal.ZERO;
                client.setBalance(currentBalance.add(order.getPrice()));
                clientRepository.save(client);
            }
        }

        order.setStatus(OrderStatus.CANCELLED);
        orderRepository.save(order);
    }
}