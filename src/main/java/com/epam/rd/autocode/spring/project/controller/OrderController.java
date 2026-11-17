package com.epam.rd.autocode.spring.project.controller;

import com.epam.rd.autocode.spring.project.dto.BookDTO;
import com.epam.rd.autocode.spring.project.dto.BookItemDTO;
import com.epam.rd.autocode.spring.project.dto.OrderDTO;
import com.epam.rd.autocode.spring.project.service.BookService;
import com.epam.rd.autocode.spring.project.service.OrderService;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/orders")
@RequiredArgsConstructor
public class OrderController {
    // TODO Place your code here
    private final OrderService orderService;
    private final BookService bookService;

    private static final String BASKET_SESSION_KEY = "basket";

    @GetMapping
    public String getOrders(Model model, Authentication authentication) {
        String email = authentication.getName();
        boolean isEmployee = authentication.getAuthorities()
                .contains(new SimpleGrantedAuthority("ROLE_EMPLOYEE"));

        if (isEmployee) {
            model.addAttribute("orders", orderService.getAllOrders());
        } else{
            model.addAttribute("orders", orderService.getOrdersByClient(email));
        }
        return "orders/list";
    }

    @PreAuthorize("hasRole('CLIENT')")
    @PostMapping("/basket/add")
    public String addBasket(@RequestParam String bookName, @RequestParam(defaultValue = "1") Integer quantity, HttpSession session) {
        Map<String, Integer> basket = getOrCreateBasket(session);
        basket.merge(bookName, quantity, Integer::sum);
        session.setAttribute(BASKET_SESSION_KEY, basket);
        return "redirect:/books";
    }

    @PreAuthorize("hasRole('CLIENT')")
    @GetMapping("/basket")
    public String viewBasket(Model model, HttpSession session) {
        Map<String, Integer> basket = getOrCreateBasket(session);
        List<BookItemDTO> items = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;

        for (Map.Entry<String, Integer> entry : basket.entrySet()) {
            BookDTO book = bookService.getBookByName(entry.getKey());
            items.add(new BookItemDTO(book.getName(), entry.getValue()));
            total = total.add(book.getPrice().multiply(BigDecimal.valueOf(entry.getValue())));
        }
        model.addAttribute("basketItems", items);
        model.addAttribute("totalPrice", total);
        return "orders/basket";
    }

    @PreAuthorize("hasRole('CLIENT')")
    @PostMapping("/basket/remove")
    public String removeBasket(@RequestParam String bookName, HttpSession session) {
        Map<String, Integer> basket = getOrCreateBasket(session);
        basket.remove(bookName);
        return "redirect:/orders/basket";
    }

    @PreAuthorize("hasRole('CLIENT')")
    @PostMapping("/submit")
    public String submit(Authentication authentication, HttpSession session) {
        Map<String, Integer> basket = getOrCreateBasket(session);
        if (basket.isEmpty()) {
            return "redirect:/orders/basket?empty";
        }

        List<BookItemDTO> items = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;

        for (Map.Entry<String, Integer> entry : basket.entrySet()) {
            BookDTO book = bookService.getBookByName(entry.getKey());
            items.add(new BookItemDTO(book.getName(), entry.getValue()));
            total = total.add(book.getPrice().multiply(BigDecimal.valueOf(entry.getValue())));
        }

        OrderDTO orderDTO = new OrderDTO();
        orderDTO.setClientEmail(authentication.getName());
        orderDTO.setOrderDate(LocalDateTime.now());
        orderDTO.setPrice(total);
        orderDTO.setBookItems(items);

        orderService.addOrder(orderDTO);
        session.removeAttribute(BASKET_SESSION_KEY);
        return "redirect:/orders?submitted";
    }

    @PreAuthorize("hasRole('EMPLOYEE')")
    @PostMapping("/confirm/{orderId}")
    public String confirm(Authentication authentication, @PathVariable Long orderId) {
        orderService.confirmOrder(orderId, authentication.getName());
        return "redirect:/orders";
    }

    @SuppressWarnings("unchecked")
    private Map<String, Integer> getOrCreateBasket(HttpSession session){
        Map<String, Integer> basket = (Map<String, Integer>) session.getAttribute(BASKET_SESSION_KEY);
        if (basket == null) {
            basket = new HashMap<>();
            session.setAttribute(BASKET_SESSION_KEY, basket);
        }
        return basket;
    }
}
