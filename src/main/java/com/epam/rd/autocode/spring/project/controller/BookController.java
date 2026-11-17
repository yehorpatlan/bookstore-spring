package com.epam.rd.autocode.spring.project.controller;

import com.epam.rd.autocode.spring.project.dto.BookDTO;
import com.epam.rd.autocode.spring.project.exception.AlreadyExistException;
import com.epam.rd.autocode.spring.project.model.enums.AgeGroup;
import com.epam.rd.autocode.spring.project.model.enums.Language;
import com.epam.rd.autocode.spring.project.service.BookService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;

@Controller
@RequiredArgsConstructor
@RequestMapping("/books")
public class BookController {
    // TODO Place your code here
    private final BookService bookService;

    @GetMapping
    public String listBooks(Model model){
        model.addAttribute("books", bookService.getAllBooks());
        return "books/list";
    }

    @GetMapping("/{name}")
    public String getBookDetails(Model model, @PathVariable String name){
        model.addAttribute("book", bookService.getBookByName(name));
        return "books/details";
    }

    @PreAuthorize("hasRole('EMPLOYEE')")
    @GetMapping("/add")
    public String addBook(Model model){
        model.addAttribute("book", new BookDTO());
        model.addAttribute("ageGroups", AgeGroup.values());
        model.addAttribute("languages", Language.values());
        return "books/add";
    }

    @PreAuthorize("hasRole('EMPLOYEE')")
    @PostMapping("/add")
    public String addBook(@Valid @ModelAttribute("book") BookDTO bookDTO, BindingResult bindingResult, Model model){
        if(bindingResult.hasErrors()){
            model.addAttribute("ageGroups", AgeGroup.values());
            model.addAttribute("languages", Language.values());
            return "books/add";
        }
        try{
            bookService.addBook(bookDTO);
            return "redirect:/books";
        } catch(AlreadyExistException e){
            model.addAttribute("errorMessage", e.getMessage());
            model.addAttribute("ageGroups", AgeGroup.values());
            model.addAttribute("languages", Language.values());
            return "books/add";
        }
    }

    @PreAuthorize("hasRole('EMPLOYEE')")
    @GetMapping("/edit/{name}")
    public String editBook(Model model, @PathVariable String name){
        model.addAttribute("book", bookService.getBookByName(name));
        model.addAttribute("ageGroups", AgeGroup.values());
        model.addAttribute("languages", Language.values());
        return "books/edit";
    }

    @PreAuthorize("hasRole('EMPLOYEE')")
    @PostMapping("/edit/{name}")
    public String updateBook(@PathVariable String name, @Valid @ModelAttribute("book") BookDTO bookDTO, BindingResult bindingResult, Model model){
        if(bindingResult.hasErrors()){
            model.addAttribute("ageGroups", AgeGroup.values());
            model.addAttribute("languages", Language.values());
            return "books/edit";
        }
        bookService.updateBookByName(name, bookDTO);
        return "redirect:/books";
    }

    @PreAuthorize("hasRole('EMPLOYEE')")
    @PostMapping("/delete/{name}")
    public String deleteBook(@PathVariable String name){
        bookService.deleteBookByName(name);
        return "redirect:/books";
    }
}
