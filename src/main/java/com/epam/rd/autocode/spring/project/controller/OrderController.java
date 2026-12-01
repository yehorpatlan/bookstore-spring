package com.epam.rd.autocode.spring.project.controller;

import com.epam.rd.autocode.spring.project.dto.BookDTO;
import com.epam.rd.autocode.spring.project.dto.BookItemDTO;
import com.epam.rd.autocode.spring.project.dto.OrderDTO;
import com.epam.rd.autocode.spring.project.exception.InsufficientBalanceException;
import com.epam.rd.autocode.spring.project.exception.InsufficientStockException;
import com.epam.rd.autocode.spring.project.service.BookService;
import com.epam.rd.autocode.spring.project.service.OrderService;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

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

    private final OrderService orderService;
    private final BookService bookService;

    private static final String BASKET_SESSION_KEY = "basket";

    @GetMapping
    public String getOrders(@RequestParam(defaultValue = "") String keyword,
                            @RequestParam(defaultValue = "0") int page,
                            @RequestParam(defaultValue = "10") int size,
                            @RequestParam(defaultValue = "orderDate") String sortField,
                            @RequestParam(defaultValue = "desc") String sortDir,
                            Model model,
                            Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return "redirect:/login";
        }

        String email = authentication.getName();
        boolean isEmployee = authentication.getAuthorities()
                .contains(new SimpleGrantedAuthority("ROLE_EMPLOYEE"));

        String filterEmail = isEmployee ? "" : email;
        Page<OrderDTO> orderPage = orderService.getOrdersPage(filterEmail, keyword, page, size, sortField, sortDir);

        model.addAttribute("orders", orderPage.getContent());
        model.addAttribute("orderPage", orderPage);
        model.addAttribute("currentPage", orderPage.getNumber());
        model.addAttribute("totalPages", orderPage.getTotalPages());
        model.addAttribute("totalItems", orderPage.getTotalElements());
        model.addAttribute("keyword", keyword);
        model.addAttribute("size", size);
        model.addAttribute("sortField", sortField);
        model.addAttribute("sortDir", sortDir);
        model.addAttribute("reverseSortDir", "asc".equalsIgnoreCase(sortDir) ? "desc" : "asc");
        return "orders/list";
    }

    @PreAuthorize("hasRole('CLIENT')")
    @PostMapping("/basket/add")
    public String addBasket(@RequestParam String bookName,
                            @RequestParam(defaultValue = "1") Integer quantity,
                            HttpSession session,
                            RedirectAttributes redirectAttributes) {
        if (quantity == null || quantity < 1) {
            quantity = 1;
        }
        BookDTO book = bookService.getBookByName(bookName);
        Map<String, Integer> basket = getOrCreateBasket(session);
        int currentQty = basket.getOrDefault(book.getName(), 0);
        int maxQty = book.getQuantity() != null ? book.getQuantity() : 0;

        if (currentQty + quantity > maxQty) {
            redirectAttributes.addFlashAttribute("errorKey", "basket.alert.out_of_stock_book");
            redirectAttributes.addFlashAttribute("errorArg", book.getName());
            return "redirect:/books";
        }

        basket.put(book.getName(), currentQty + quantity);
        session.setAttribute(BASKET_SESSION_KEY, basket);
        redirectAttributes.addFlashAttribute("messageKey", "basket.alert.added");
        redirectAttributes.addFlashAttribute("messageArg", book.getName());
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
            BigDecimal price = book.getPrice() != null ? book.getPrice() : BigDecimal.ZERO;
            total = total.add(price.multiply(BigDecimal.valueOf(entry.getValue())));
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
        session.setAttribute(BASKET_SESSION_KEY, basket);
        return "redirect:/orders/basket";
    }

    @PreAuthorize("hasRole('CLIENT')")
    @PostMapping("/submit")
    public String submit(Authentication authentication,
                         HttpSession session,
                         RedirectAttributes redirectAttributes) {
        Map<String, Integer> basket = getOrCreateBasket(session);
        if (basket.isEmpty()) {
            return "redirect:/orders/basket?empty";
        }

        List<BookItemDTO> items = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;

        for (Map.Entry<String, Integer> entry : basket.entrySet()) {
            BookDTO book = bookService.getBookByName(entry.getKey());
            items.add(new BookItemDTO(book.getName(), entry.getValue()));
            BigDecimal price = book.getPrice() != null ? book.getPrice() : BigDecimal.ZERO;
            total = total.add(price.multiply(BigDecimal.valueOf(entry.getValue())));
        }

        OrderDTO orderDTO = new OrderDTO();
        orderDTO.setClientEmail(authentication.getName());
        orderDTO.setOrderDate(LocalDateTime.now());
        orderDTO.setPrice(total);
        orderDTO.setBookItems(items);

        try {
            orderService.addOrder(orderDTO);
        } catch (InsufficientBalanceException ex) {
            redirectAttributes.addFlashAttribute("errorKey", "basket.alert.insufficient_balance");
            return "redirect:/orders/basket";
        } catch (InsufficientStockException ex) {
            redirectAttributes.addFlashAttribute("errorKey", "basket.alert.insufficient_stock");
            return "redirect:/orders/basket";
        }

        session.removeAttribute(BASKET_SESSION_KEY);
        redirectAttributes.addFlashAttribute("messageKey", "orders.alert.submitted");
        return "redirect:/orders?submitted";
    }

    @PreAuthorize("hasRole('EMPLOYEE')")
    @PostMapping("/confirm/{id}")
    public String confirmOrder(@PathVariable Long id, Authentication authentication) {
        orderService.confirmOrder(id, authentication.getName());
        return "redirect:/orders/confirmed";
    }

    @PreAuthorize("hasRole('EMPLOYEE')")
    @GetMapping("/confirmed")
    public String orderConfirmedPage() {
        return "orders/confirmed";
    }

    @PreAuthorize("hasRole('EMPLOYEE')")
    @PostMapping("/cancel/{id}")
    public String cancelOrder(@PathVariable Long id) {
        orderService.cancelOrder(id);
        return "redirect:/orders/cancelled";
    }

    @PreAuthorize("hasRole('EMPLOYEE')")
    @GetMapping("/cancelled")
    public String orderCancelledPage() {
        return "orders/cancelled";
    }

    @SuppressWarnings("unchecked")
    private Map<String, Integer> getOrCreateBasket(HttpSession session) {
        Map<String, Integer> basket = (Map<String, Integer>) session.getAttribute(BASKET_SESSION_KEY);
        if (basket == null) {
            basket = new HashMap<>();
            session.setAttribute(BASKET_SESSION_KEY, basket);
        }
        return basket;
    }
}