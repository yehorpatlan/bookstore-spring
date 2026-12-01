package com.epam.rd.autocode.spring.project.controller;

import com.epam.rd.autocode.spring.project.dto.BookDTO;
import com.epam.rd.autocode.spring.project.dto.OrderDTO;
import com.epam.rd.autocode.spring.project.exception.InsufficientBalanceException;
import com.epam.rd.autocode.spring.project.exception.InsufficientStockException;
import com.epam.rd.autocode.spring.project.repo.ClientRepository;
import com.epam.rd.autocode.spring.project.repo.EmployeeRepository;
import com.epam.rd.autocode.spring.project.service.BookService;
import com.epam.rd.autocode.spring.project.service.OrderService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(OrderController.class)
class OrderControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private OrderService orderService;

    @MockBean
    private BookService bookService;

    @MockBean
    private ClientRepository clientRepository;

    @MockBean
    private EmployeeRepository employeeRepository;

    private BookDTO sampleBook() {
        BookDTO dto = new BookDTO();
        dto.setName("Clean Code");
        dto.setPrice(BigDecimal.valueOf(500));
        dto.setQuantity(10);
        return dto;
    }

    private OrderDTO sampleOrder() {
        OrderDTO dto = new OrderDTO();
        dto.setClientEmail("client@example.com");
        dto.setPrice(BigDecimal.valueOf(500));
        return dto;
    }

    @Test
    @WithMockUser(username = "client@example.com", roles = "CLIENT")
    void getOrders_forClient_shouldFilterByClientEmail() throws Exception {
        Page<OrderDTO> page = new PageImpl<>(List.of(sampleOrder()), PageRequest.of(0, 10), 1);
        when(orderService.getOrdersPage("client@example.com", "", 0, 10, "orderDate", "desc"))
                .thenReturn(page);

        mockMvc.perform(get("/orders"))
                .andExpect(status().isOk())
                .andExpect(view().name("orders/list"))
                .andExpect(model().attributeExists("orders", "orderPage", "currentPage", "totalPages", "totalItems"))
                .andExpect(model().attribute("reverseSortDir", "asc"));

        verify(orderService).getOrdersPage("client@example.com", "", 0, 10, "orderDate", "desc");
    }

    @Test
    @WithMockUser(username = "emp@example.com", roles = "EMPLOYEE")
    void getOrders_forEmployee_shouldPassEmptyFilterEmail() throws Exception {
        Page<OrderDTO> page = new PageImpl<>(List.of(sampleOrder()), PageRequest.of(0, 10), 1);
        when(orderService.getOrdersPage("", "", 0, 10, "orderDate", "desc"))
                .thenReturn(page);

        mockMvc.perform(get("/orders"))
                .andExpect(status().isOk())
                .andExpect(view().name("orders/list"));

        verify(orderService).getOrdersPage("", "", 0, 10, "orderDate", "desc");
    }

    @Test
    @WithMockUser(username = "client@example.com", roles = "CLIENT")
    void addBasket_validQuantity_shouldAddToSessionAndRedirect() throws Exception {
        when(bookService.getBookByName("Clean Code")).thenReturn(sampleBook());

        mockMvc.perform(post("/orders/basket/add")
                        .with(csrf())
                        .param("bookName", "Clean Code")
                        .param("quantity", "2"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/books"))
                .andExpect(flash().attribute("messageKey", "basket.alert.added"))
                .andExpect(flash().attribute("messageArg", "Clean Code"));
    }

    @Test
    @WithMockUser(username = "client@example.com", roles = "CLIENT")
    void addBasket_exceedingStock_shouldRedirectWithErrorFlash() throws Exception {
        when(bookService.getBookByName("Clean Code")).thenReturn(sampleBook());

        mockMvc.perform(post("/orders/basket/add")
                        .with(csrf())
                        .param("bookName", "Clean Code")
                        .param("quantity", "99"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/books"))
                .andExpect(flash().attribute("errorKey", "basket.alert.out_of_stock_book"))
                .andExpect(flash().attribute("errorArg", "Clean Code"));
    }

    @Test
    @WithMockUser(username = "client@example.com", roles = "CLIENT")
    void viewBasket_shouldCalculateTotalAndReturnBasketView() throws Exception {
        when(bookService.getBookByName("Clean Code")).thenReturn(sampleBook());

        MockHttpSession session = new MockHttpSession();
        session.setAttribute("basket", new HashMap<>(Map.of("Clean Code", 2)));

        mockMvc.perform(get("/orders/basket").session(session))
                .andExpect(status().isOk())
                .andExpect(view().name("orders/basket"))
                .andExpect(model().attributeExists("basketItems"))
                .andExpect(model().attribute("totalPrice", BigDecimal.valueOf(1000)));
    }

    @Test
    @WithMockUser(username = "client@example.com", roles = "CLIENT")
    void removeBasket_shouldRemoveBookFromSessionAndRedirect() throws Exception {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("basket", new HashMap<>(Map.of("Clean Code", 1)));

        mockMvc.perform(post("/orders/basket/remove")
                        .with(csrf())
                        .session(session)
                        .param("bookName", "Clean Code"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/orders/basket"));
    }

    @Test
    @WithMockUser(username = "client@example.com", roles = "CLIENT")
    void submit_emptyBasket_shouldRedirectWithEmptyParam() throws Exception {
        mockMvc.perform(post("/orders/submit")
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/orders/basket?empty"));

        verify(orderService, never()).addOrder(any());
    }

    @Test
    @WithMockUser(username = "client@example.com", roles = "CLIENT")
    void submit_validBasket_shouldCreateOrderAndRedirect() throws Exception {
        when(bookService.getBookByName("Clean Code")).thenReturn(sampleBook());

        MockHttpSession session = new MockHttpSession();
        session.setAttribute("basket", new HashMap<>(Map.of("Clean Code", 2)));

        mockMvc.perform(post("/orders/submit")
                        .with(csrf())
                        .session(session))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/orders?submitted"))
                .andExpect(flash().attribute("messageKey", "orders.alert.submitted"));

        verify(orderService).addOrder(any(OrderDTO.class));
    }

    @Test
    @WithMockUser(username = "client@example.com", roles = "CLIENT")
    void submit_insufficientBalance_shouldRedirectToBasketWithError() throws Exception {
        when(bookService.getBookByName("Clean Code")).thenReturn(sampleBook());
        doThrow(new InsufficientBalanceException("No funds")).when(orderService).addOrder(any(OrderDTO.class));

        MockHttpSession session = new MockHttpSession();
        session.setAttribute("basket", new HashMap<>(Map.of("Clean Code", 1)));

        mockMvc.perform(post("/orders/submit")
                        .with(csrf())
                        .session(session))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/orders/basket"))
                .andExpect(flash().attribute("errorKey", "basket.alert.insufficient_balance"));
    }

    @Test
    @WithMockUser(username = "client@example.com", roles = "CLIENT")
    void submit_insufficientStock_shouldRedirectToBasketWithError() throws Exception {
        when(bookService.getBookByName("Clean Code")).thenReturn(sampleBook());
        doThrow(new InsufficientStockException("No stock")).when(orderService).addOrder(any(OrderDTO.class));

        MockHttpSession session = new MockHttpSession();
        session.setAttribute("basket", new HashMap<>(Map.of("Clean Code", 1)));

        mockMvc.perform(post("/orders/submit")
                        .with(csrf())
                        .session(session))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/orders/basket"))
                .andExpect(flash().attribute("errorKey", "basket.alert.insufficient_stock"));
    }

    @Test
    @WithMockUser(username = "emp@example.com", roles = "EMPLOYEE")
    void confirmOrder_shouldConfirmAndRedirect() throws Exception {
        mockMvc.perform(post("/orders/confirm/{id}", 1L)
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/orders/confirmed"));

        verify(orderService).confirmOrder(1L, "emp@example.com");
    }

    @Test
    @WithMockUser(username = "emp@example.com", roles = "EMPLOYEE")
    void orderConfirmedPage_shouldReturnConfirmedView() throws Exception {
        mockMvc.perform(get("/orders/confirmed"))
                .andExpect(status().isOk())
                .andExpect(view().name("orders/confirmed"));
    }

    @Test
    @WithMockUser(username = "emp@example.com", roles = "EMPLOYEE")
    void cancelOrder_shouldCancelAndRedirect() throws Exception {
        mockMvc.perform(post("/orders/cancel/{id}", 1L)
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/orders/cancelled"));

        verify(orderService).cancelOrder(1L);
    }

    @Test
    @WithMockUser(username = "emp@example.com", roles = "EMPLOYEE")
    void orderCancelledPage_shouldReturnCancelledView() throws Exception {
        mockMvc.perform(get("/orders/cancelled"))
                .andExpect(status().isOk())
                .andExpect(view().name("orders/cancelled"));
    }
}