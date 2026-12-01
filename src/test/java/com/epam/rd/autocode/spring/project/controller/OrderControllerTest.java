package com.epam.rd.autocode.spring.project.controller;

import com.epam.rd.autocode.spring.project.conf.SecurityConfig;
import com.epam.rd.autocode.spring.project.dto.BookDTO;
import com.epam.rd.autocode.spring.project.dto.OrderDTO;
import com.epam.rd.autocode.spring.project.repo.ClientRepository;
import com.epam.rd.autocode.spring.project.repo.EmployeeRepository;
import com.epam.rd.autocode.spring.project.service.BookService;
import com.epam.rd.autocode.spring.project.service.OrderService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(OrderController.class)
@Import(SecurityConfig.class)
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

    private BookDTO sampleBook(String name, BigDecimal price, int quantity) {
        BookDTO book = new BookDTO();
        book.setName(name);
        book.setPrice(price);
        book.setQuantity(quantity);
        return book;
    }

    @Test
    @WithMockUser(username = "client@example.com", roles = "CLIENT")
    void getOrders_forClient_shouldLoadClientOrders() throws Exception {
        List<OrderDTO> clientOrders = List.of(new OrderDTO());
        when(orderService.getOrdersByClient("client@example.com")).thenReturn(clientOrders);

        mockMvc.perform(get("/orders"))
                .andExpect(status().isOk())
                .andExpect(view().name("orders/list"))
                .andExpect(model().attribute("orders", clientOrders));

        verify(orderService).getOrdersByClient("client@example.com");
        verify(orderService, never()).getAllOrders();
    }

    @Test
    @WithMockUser(username = "employee@example.com", roles = "EMPLOYEE")
    void getOrders_forEmployee_shouldLoadAllOrders() throws Exception {
        List<OrderDTO> allOrders = List.of(new OrderDTO(), new OrderDTO());
        when(orderService.getAllOrders()).thenReturn(allOrders);

        mockMvc.perform(get("/orders"))
                .andExpect(status().isOk())
                .andExpect(view().name("orders/list"))
                .andExpect(model().attribute("orders", allOrders));

        verify(orderService).getAllOrders();
        verify(orderService, never()).getOrdersByClient(any());
    }

    @Test
    @WithMockUser(username = "client@example.com", roles = "CLIENT")
    void addBasket_validQuantity_shouldStoreInSessionAndRedirect() throws Exception {
        when(bookService.getBookByName("Clean Code")).thenReturn(sampleBook("Clean Code", new BigDecimal("500.00"), 5));
        MockHttpSession session = new MockHttpSession();

        mockMvc.perform(post("/orders/basket/add")
                        .with(csrf())
                        .session(session)
                        .param("bookName", "Clean Code")
                        .param("quantity", "2"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/books"))
                .andExpect(flash().attributeExists("message"));

        @SuppressWarnings("unchecked")
        Map<String, Integer> basket = (Map<String, Integer>) session.getAttribute("basket");
        assertThat(basket).containsEntry("Clean Code", 2);
    }

    @Test
    @WithMockUser(username = "client@example.com", roles = "CLIENT")
    void addBasket_exceedingStock_shouldNotAddAndSetErrorFlash() throws Exception {
        when(bookService.getBookByName("Clean Code")).thenReturn(sampleBook("Clean Code", new BigDecimal("500.00"), 2));
        MockHttpSession session = new MockHttpSession();

        mockMvc.perform(post("/orders/basket/add")
                        .with(csrf())
                        .session(session)
                        .param("bookName", "Clean Code")
                        .param("quantity", "3"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/books"))
                .andExpect(flash().attributeExists("errorMessage"));

        @SuppressWarnings("unchecked")
        Map<String, Integer> basket = (Map<String, Integer>) session.getAttribute("basket");
        assertThat(basket).isEmpty();
    }

    @Test
    @WithMockUser(username = "client@example.com", roles = "CLIENT")
    void viewBasket_shouldCalculateTotalPriceAndPopulateModel() throws Exception {
        when(bookService.getBookByName("Clean Code")).thenReturn(sampleBook("Clean Code", new BigDecimal("250.00"), 10));

        MockHttpSession session = new MockHttpSession();
        Map<String, Integer> basket = new HashMap<>();
        basket.put("Clean Code", 2);
        session.setAttribute("basket", basket);

        mockMvc.perform(get("/orders/basket").session(session))
                .andExpect(status().isOk())
                .andExpect(view().name("orders/basket"))
                .andExpect(model().attributeExists("basketItems"))
                .andExpect(model().attribute("totalPrice", new BigDecimal("500.00")));
    }

    @Test
    @WithMockUser(username = "client@example.com", roles = "CLIENT")
    void removeBasket_shouldRemoveBookAndRedirect() throws Exception {
        MockHttpSession session = new MockHttpSession();
        Map<String, Integer> basket = new HashMap<>();
        basket.put("Clean Code", 1);
        session.setAttribute("basket", basket);

        mockMvc.perform(post("/orders/basket/remove")
                        .with(csrf())
                        .session(session)
                        .param("bookName", "Clean Code"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/orders/basket"));

        @SuppressWarnings("unchecked")
        Map<String, Integer> updatedBasket = (Map<String, Integer>) session.getAttribute("basket");
        assertThat(updatedBasket).doesNotContainKey("Clean Code");
    }

    @Test
    @WithMockUser(username = "client@example.com", roles = "CLIENT")
    void submit_emptyBasket_shouldRedirectWithEmptyParam() throws Exception {
        mockMvc.perform(post("/orders/submit").with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/orders/basket?empty"));

        verify(orderService, never()).addOrder(any());
    }

    @Test
    @WithMockUser(username = "client@example.com", roles = "CLIENT")
    void submit_validBasket_shouldCreateOrderClearBasketAndRedirect() throws Exception {
        when(bookService.getBookByName("Clean Code")).thenReturn(sampleBook("Clean Code", new BigDecimal("300.00"), 10));

        MockHttpSession session = new MockHttpSession();
        Map<String, Integer> basket = new HashMap<>();
        basket.put("Clean Code", 2);
        session.setAttribute("basket", basket);

        mockMvc.perform(post("/orders/submit")
                        .with(csrf())
                        .session(session))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/orders?submitted"))
                .andExpect(flash().attributeExists("message"));

        verify(orderService).addOrder(argThat(order ->
                "client@example.com".equals(order.getClientEmail()) &&
                        new BigDecimal("600.00").compareTo(order.getPrice()) == 0 &&
                        order.getBookItems() != null &&
                        order.getBookItems().size() == 1
        ));
        assertThat(session.getAttribute("basket")).isNull();
    }

    @Test
    @WithMockUser(username = "employee@example.com", roles = "EMPLOYEE")
    void confirmOrder_forEmployee_shouldConfirmAndRedirect() throws Exception {
        mockMvc.perform(post("/orders/confirm/{id}", 42L).with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/orders/confirmed"));

        verify(orderService).confirmOrder(42L, "employee@example.com");
    }

    @Test
    @WithMockUser(username = "employee@example.com", roles = "EMPLOYEE")
    void cancelOrder_forEmployee_shouldCancelAndRedirect() throws Exception {
        mockMvc.perform(post("/orders/cancel/{id}", 42L).with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/orders/cancelled"));

        verify(orderService).cancelOrder(42L);
    }

    @Test
    @WithMockUser(username = "client@example.com", roles = "CLIENT")
    void confirmOrder_forClient_shouldBeForbidden() throws Exception {
        mockMvc.perform(post("/orders/confirm/{id}", 42L).with(csrf()))
                .andExpect(status().isForbidden());

        verify(orderService, never()).confirmOrder(any(), any());
    }
}