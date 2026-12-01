package com.epam.rd.autocode.spring.project.service;

import com.epam.rd.autocode.spring.project.dto.OrderDTO;
import org.springframework.data.domain.Page;

import java.util.List;

public interface OrderService {

    List<OrderDTO> getOrdersByClient(String clientEmail);

    List<OrderDTO> getOrdersByEmployee(String employeeEmail);

    Page<OrderDTO> getOrdersPage(String clientEmail, String keyword, int page, int size, String sortField, String sortDir);

    OrderDTO addOrder(OrderDTO order);

    List<OrderDTO> getAllOrders();

    void confirmOrder(Long orderId, String email);

    void cancelOrder(Long id);
}