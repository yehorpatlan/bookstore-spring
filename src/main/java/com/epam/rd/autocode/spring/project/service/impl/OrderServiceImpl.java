package com.epam.rd.autocode.spring.project.service.impl;

import com.epam.rd.autocode.spring.project.dto.BookItemDTO;
import com.epam.rd.autocode.spring.project.dto.OrderDTO;
import com.epam.rd.autocode.spring.project.exception.NotFoundException;
import com.epam.rd.autocode.spring.project.model.*;
import com.epam.rd.autocode.spring.project.repo.BookRepository;
import com.epam.rd.autocode.spring.project.repo.ClientRepository;
import com.epam.rd.autocode.spring.project.repo.EmployeeRepository;
import com.epam.rd.autocode.spring.project.repo.OrderRepository;
import com.epam.rd.autocode.spring.project.service.OrderService;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {
    //TODO Place your code here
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
    @Transactional
    public OrderDTO addOrder(OrderDTO orderDTO) {
        Client client = clientRepository.findByEmail(orderDTO.getClientEmail())
                .orElseThrow(() -> new NotFoundException("Client not found"));

        Order order = new Order();
        order.setClient(client);
        order.setOrderDate(orderDTO.getOrderDate());
        order.setPrice(orderDTO.getPrice());

        if(orderDTO.getEmployeeEmail() != null){
            Employee employee = employeeRepository.findByEmail(orderDTO.getEmployeeEmail())
                    .orElseThrow(() -> new NotFoundException("Employee not found"));
            order.setEmployee(employee);
        }

        List<BookItem> items = orderDTO.getBookItems().stream().map(itemDTO -> {
            Book book = bookRepository.findByName(itemDTO.getBookName())
                    .orElseThrow(() -> new NotFoundException("Book not found " +  itemDTO.getBookName()));
            BookItem bookItem = new BookItem();
            bookItem.setBook(book);
            bookItem.setQuantity(itemDTO.getQuantity());
            bookItem.setOrder(order);
            return bookItem;
        }).toList();

        order.setBookItems(items);
        Order savedOrder = orderRepository.save(order);
        return mapToDTO(savedOrder);
    }

    private OrderDTO mapToDTO(Order order) {
        OrderDTO orderDTO = new OrderDTO();
        orderDTO.setClientEmail(order.getClient().getEmail());
        if (order.getEmployee() != null) {
            orderDTO.setEmployeeEmail(order.getEmployee().getEmail());
        }
        orderDTO.setOrderDate(order.getOrderDate());
        orderDTO.setPrice(order.getPrice());

        List<BookItemDTO> bookItems = order.getBookItems().stream()
                .map(item -> new BookItemDTO(item.getBook().getName(), item.getQuantity()))
                .toList();
        orderDTO.setBookItems(bookItems);
        return orderDTO;
    }

    @Override
    public void confirmOrder(Long orderId, String email){
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new NotFoundException("Order not found"));

        Employee employee = employeeRepository.findByEmail(email)
                .orElseThrow(() -> new NotFoundException("Employee not found"));

        order.setEmployee(employee);
        orderRepository.save(order);
    }

    @Override
    public List<OrderDTO> getAllOrders(){
        return orderRepository.findAll().stream().map(this::mapToDTO).toList();
    }
}
