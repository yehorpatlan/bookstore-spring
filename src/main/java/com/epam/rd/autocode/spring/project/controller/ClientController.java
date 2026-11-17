package com.epam.rd.autocode.spring.project.controller;

import com.epam.rd.autocode.spring.project.dto.ClientDTO;
import com.epam.rd.autocode.spring.project.service.ClientService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;

@Controller
@RequiredArgsConstructor
@RequestMapping("/clients")
public class ClientController {
    // TODO Place your code here
    private final ClientService clientService;

    @GetMapping("/profile")
    @PreAuthorize("hasRole('CLIENT')")
    public String viewProfile(Model model, Authentication authentication) {
        ClientDTO client = clientService.getClientByEmail(authentication.getName());
        model.addAttribute("client", client);
        return "clients/profile";
    }

    @PostMapping("/profile/update")
    @PreAuthorize("hasRole('CLIENT')")
    public String updateProfile(Authentication authentication, @Valid @ModelAttribute("client") ClientDTO client, BindingResult result) {
        if(result.hasErrors()){
            return "clients/profile";
        }
        clientService.updateClientByEmail(authentication.getName(), client);
        return "redirect:/clients/profile?updated";
    }

    @PostMapping("/profile/delete")
    @PreAuthorize("hasRole('CLIENT')")
    public String deleteProfile(Authentication authentication, HttpServletRequest request, HttpServletResponse response) {
        clientService.deleteClientByEmail(authentication.getName());
        new SecurityContextLogoutHandler().logout(request, response, authentication);
        return "redirect:/login?accountDeleted";
    }

    @GetMapping
    @PreAuthorize("hasRole('EMPLOYEE')")
    public String getAllClients(Model model) {
        model.addAttribute("clients", clientService.getAllClients());
        return "clients/list";
    }


}
