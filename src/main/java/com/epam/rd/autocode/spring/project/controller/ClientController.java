package com.epam.rd.autocode.spring.project.controller;

import com.epam.rd.autocode.spring.project.dto.ClientDTO;
import com.epam.rd.autocode.spring.project.service.ClientService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;

@Controller
@RequiredArgsConstructor
@RequestMapping("/clients")
public class ClientController {

    private final ClientService clientService;

    @GetMapping("/profile")
    @PreAuthorize("hasRole('CLIENT')")
    public String viewProfile(Model model, Authentication authentication) {
        ClientDTO client = clientService.getClientByEmail(authentication.getName());
        model.addAttribute("client", client);
        return "client-profile";
    }

    @PostMapping("/profile-update")
    @PreAuthorize("hasRole('CLIENT')")
    public String updateProfile(Authentication authentication,
                                @Valid @ModelAttribute("client") ClientDTO client,
                                BindingResult result,
                                @RequestParam(required = false) BigDecimal topUpAmount,
                                RedirectAttributes redirectAttributes) {
        if (result.hasErrors()) {
            return "client-profile";
        }
        clientService.updateClientByEmail(authentication.getName(), client);
        if (topUpAmount != null && topUpAmount.compareTo(BigDecimal.ZERO) > 0) {
            clientService.topUpBalance(authentication.getName(), topUpAmount);
            redirectAttributes.addFlashAttribute("topUpSuccess", true);
        }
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
    public String getAllClients(@RequestParam(defaultValue = "") String keyword,
                                @RequestParam(defaultValue = "0") int page,
                                @RequestParam(defaultValue = "10") int size,
                                @RequestParam(defaultValue = "id") String sortField,
                                @RequestParam(defaultValue = "asc") String sortDir,
                                Model model) {
        Page<ClientDTO> clientPage = clientService.getClientsPage(keyword, page, size, sortField, sortDir);

        model.addAttribute("clients", clientPage.getContent());
        model.addAttribute("clientPage", clientPage);
        model.addAttribute("currentPage", clientPage.getNumber());
        model.addAttribute("totalPages", clientPage.getTotalPages());
        model.addAttribute("totalItems", clientPage.getTotalElements());
        model.addAttribute("keyword", keyword);
        model.addAttribute("size", size);
        model.addAttribute("sortField", sortField);
        model.addAttribute("sortDir", sortDir);
        model.addAttribute("reverseSortDir", "asc".equalsIgnoreCase(sortDir) ? "desc" : "asc");
        return "clients";
    }

    @GetMapping("/edit")
    @PreAuthorize("hasRole('EMPLOYEE')")
    public String editClientForm(@RequestParam String email, Model model) {
        ClientDTO client = clientService.getClientByEmail(email);
        model.addAttribute("client", client);
        return "clients-edit";
    }

    @PostMapping("/edit")
    @PreAuthorize("hasRole('EMPLOYEE')")
    public String updateClient(@RequestParam String email,
                               @ModelAttribute("client") ClientDTO clientDTO) {
        ClientDTO existing = clientService.getClientByEmail(email);
        existing.setName(clientDTO.getName());
        existing.setBalance(clientDTO.getBalance());
        existing.setPassword(clientDTO.getPassword());
        clientService.updateClientByEmail(email, existing);
        return "redirect:/clients?updated";
    }

    @PostMapping("/delete")
    @PreAuthorize("hasRole('EMPLOYEE')")
    public String deleteClient(@RequestParam String email) {
        clientService.deleteClientByEmail(email);
        return "redirect:/clients?deleted";
    }

    @PreAuthorize("hasRole('CLIENT')")
    @PostMapping("/top-up")
    public String topUpBalance(@RequestParam BigDecimal amount,
                               Authentication authentication,
                               RedirectAttributes redirectAttributes) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            redirectAttributes.addFlashAttribute("errorKey", "profile.topup.invalid_amount");
            return "redirect:/profile";
        }

        try {
            clientService.topUpBalance(authentication.getName(), amount);
            redirectAttributes.addFlashAttribute("messageKey", "profile.topup.success");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorKey", "profile.topup.invalid_amount");
        }

        return "redirect:/profile";
    }
}