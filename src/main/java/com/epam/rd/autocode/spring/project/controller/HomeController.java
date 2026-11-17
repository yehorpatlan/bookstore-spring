package com.epam.rd.autocode.spring.project.controller;

import com.epam.rd.autocode.spring.project.dto.ClientDTO;
import com.epam.rd.autocode.spring.project.exception.AlreadyExistException;
import com.epam.rd.autocode.spring.project.service.ClientService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;

import java.math.BigDecimal;

@Controller
@RequiredArgsConstructor
public class HomeController {
    // TODO Place your code here
    private final ClientService clientService;

    @GetMapping("/")
    public String home() {
        return "redirect:/books";
    }

    @GetMapping("/login")
    public String login() {
        return "login";
    }

    @GetMapping("/register")
    public String register(Model model) {
        model.addAttribute("client", new ClientDTO());
        return "register";
    }

    @PostMapping("/register")
    public String registerCustomer(@Valid @ModelAttribute("client") ClientDTO clientDTO,
                                   BindingResult result,
                                   Model model) {
        if (result.hasErrors()) {
            return "register";
        }
        try{
            if (clientDTO.getBalance() == null) {
                clientDTO.setBalance(BigDecimal.ZERO);
            }
            clientService.addClient(clientDTO);
            return "redirect:/login?registered";
        }catch(AlreadyExistException e){
            model.addAttribute("errorMessage", e.getMessage());
            return "register";
        }
    }
}
