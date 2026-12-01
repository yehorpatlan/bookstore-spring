package com.epam.rd.autocode.spring.project.controller;

import com.epam.rd.autocode.spring.project.conf.SecurityConfig;
import com.epam.rd.autocode.spring.project.dto.BookDTO;
import com.epam.rd.autocode.spring.project.exception.AlreadyExistException;
import com.epam.rd.autocode.spring.project.model.enums.AgeGroup;
import com.epam.rd.autocode.spring.project.model.enums.Language;
import com.epam.rd.autocode.spring.project.repo.ClientRepository;
import com.epam.rd.autocode.spring.project.repo.EmployeeRepository;
import com.epam.rd.autocode.spring.project.service.BookService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(BookController.class)
@Import(SecurityConfig.class)
class BookControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private BookService bookService;

    @MockBean
    private ClientRepository clientRepository;

    @MockBean
    private EmployeeRepository employeeRepository;

    private BookDTO sampleBook() {
        BookDTO dto = new BookDTO();
        dto.setName("Clean Code");
        dto.setAuthor("Robert C. Martin");
        dto.setGenre("Programming");
        dto.setAgeGroup(AgeGroup.ADULT);
        dto.setLanguage(Language.ENGLISH);
        dto.setPrice(BigDecimal.valueOf(500));
        dto.setQuantity(10);
        dto.setPages(464);
        dto.setPublicationYear(LocalDate.of(2008, 8, 1));
        dto.setCharacteristics("Hardcover");
        dto.setDescription("A handbook of agile software craftsmanship");
        return dto;
    }

    private MockHttpServletRequestBuilder validBookPostParams(MockHttpServletRequestBuilder builder, String price) {
        return builder
                .with(csrf())
                .param("name", "Clean Code")
                .param("author", "Robert C. Martin")
                .param("genre", "Programming")
                .param("ageGroup", "ADULT")
                .param("language", "ENGLISH")
                .param("price", price)
                .param("quantity", "10")
                .param("pages", "464")
                .param("publicationYear", "2008-08-01")
                .param("characteristics", "Hardcover")
                .param("description", "A handbook of agile software craftsmanship");
    }

    @Test
    @WithMockUser
    void listBooks_shouldReturnBooksViewWithPageAttributes() throws Exception {
        Page<BookDTO> page = new PageImpl<>(List.of(sampleBook()), PageRequest.of(0, 10), 1);
        when(bookService.getBooksPage("", 0, 10, "id", "asc")).thenReturn(page);

        mockMvc.perform(get("/books"))
                .andExpect(status().isOk())
                .andExpect(view().name("books"))
                .andExpect(model().attributeExists("books", "bookPage", "currentPage", "totalPages", "totalItems"))
                .andExpect(model().attribute("reverseSortDir", "desc"));

        verify(bookService).getBooksPage("", 0, 10, "id", "asc");
    }

    @Test
    @WithMockUser
    void getBookDetails_shouldReturnDetailsView() throws Exception {
        BookDTO book = sampleBook();
        when(bookService.getBookByName("Clean Code")).thenReturn(book);

        mockMvc.perform(get("/books/{name}", "Clean Code"))
                .andExpect(status().isOk())
                .andExpect(view().name("book-details"))
                .andExpect(model().attribute("book", book));
    }

    @Test
    @WithMockUser(roles = "EMPLOYEE")
    void addBookForm_shouldReturnFormForEmployee() throws Exception {
        mockMvc.perform(get("/books/add"))
                .andExpect(status().isOk())
                .andExpect(view().name("book-form"))
                .andExpect(model().attributeExists("book", "ageGroups", "languages"));
    }

    @Test
    @WithMockUser(roles = "EMPLOYEE")
    void addBookPost_validBook_shouldRedirectToBooks() throws Exception {
        mockMvc.perform(validBookPostParams(post("/books/add"), "500"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/books"));

        verify(bookService).addBook(any(BookDTO.class));
    }

    @Test
    @WithMockUser(roles = "EMPLOYEE")
    void addBookPost_whenBookAlreadyExists_shouldReturnFormWithError() throws Exception {
        doThrow(new AlreadyExistException("Book already exists"))
                .when(bookService).addBook(any(BookDTO.class));

        mockMvc.perform(validBookPostParams(post("/books/add"), "500"))
                .andExpect(status().isOk())
                .andExpect(view().name("book-form"))
                .andExpect(model().attribute("errorMessage", "Book already exists"))
                .andExpect(model().attributeExists("ageGroups", "languages"));
    }

    @Test
    @WithMockUser(roles = "EMPLOYEE")
    void editBookForm_shouldReturnFormWithExistingBook() throws Exception {
        BookDTO book = sampleBook();
        when(bookService.getBookByName("Clean Code")).thenReturn(book);

        mockMvc.perform(get("/books/edit/{name}", "Clean Code"))
                .andExpect(status().isOk())
                .andExpect(view().name("book-form"))
                .andExpect(model().attribute("book", book))
                .andExpect(model().attributeExists("ageGroups", "languages"));
    }

    @Test
    @WithMockUser(roles = "EMPLOYEE")
    void updateBookPost_validBook_shouldRedirectToBooks() throws Exception {
        mockMvc.perform(validBookPostParams(post("/books/edit/{name}", "Clean Code"), "550"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/books"));

        verify(bookService).updateBookByName(eq("Clean Code"), any(BookDTO.class));
    }

    @Test
    @WithMockUser(roles = "EMPLOYEE")
    void deleteBookPost_shouldRedirectToBooks() throws Exception {
        mockMvc.perform(post("/books/delete/{name}", "Clean Code")
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/books"));

        verify(bookService).deleteBookByName("Clean Code");
    }

    @Test
    @WithMockUser(roles = "CLIENT")
    void addBookForm_forClient_shouldBeForbidden() throws Exception {
        mockMvc.perform(get("/books/add"))
                .andExpect(status().isForbidden());
    }
}