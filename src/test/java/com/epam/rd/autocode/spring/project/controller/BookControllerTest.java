package com.epam.rd.autocode.spring.project.controller;

import com.epam.rd.autocode.spring.project.dto.BookDTO;
import com.epam.rd.autocode.spring.project.exception.AlreadyExistException;
import com.epam.rd.autocode.spring.project.exception.NotFoundException;
import com.epam.rd.autocode.spring.project.repo.ClientRepository;
import com.epam.rd.autocode.spring.project.repo.EmployeeRepository;
import com.epam.rd.autocode.spring.project.service.BookService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(BookController.class)
class BookControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private BookService bookService;

    @MockBean
    private ClientRepository clientRepository;

    @MockBean
    private EmployeeRepository employeeRepository;

    private BookDTO sampleBook;

    @BeforeEach
    void setUp() {
        sampleBook = new BookDTO();
        sampleBook.setName("Dune");
        sampleBook.setAuthor("Frank Herbert");
        sampleBook.setGenre("Sci-Fi");
        sampleBook.setPrice(BigDecimal.valueOf(25.00));
        sampleBook.setQuantity(10);
        sampleBook.setPages(600);
        sampleBook.setPublicationYear(LocalDate.of(1965, 8, 1));
        sampleBook.setCharacteristics("Hardcover");
        sampleBook.setDescription("Classic sci-fi novel");
    }

    @Test
    @WithMockUser(roles = "CLIENT")
    void listBooks_shouldReturnBooksViewWithList() throws Exception {
        when(bookService.getAllBooks()).thenReturn(List.of(sampleBook));

        mockMvc.perform(get("/books"))
                .andExpect(status().isOk())
                .andExpect(view().name("books"))
                .andExpect(model().attributeExists("books"))
                .andExpect(model().attribute("books", hasSize(1)));

        verify(bookService).getAllBooks();
    }

    @Test
    @WithMockUser(roles = "CLIENT")
    void listBooks_withSearchAndFilterParams_shouldReturnBooksView() throws Exception {
        when(bookService.getAllBooks()).thenReturn(List.of(sampleBook));

        mockMvc.perform(get("/books")
                        .param("search", "Dune")
                        .param("genre", "Sci-Fi")
                        .param("sort", "name"))
                .andExpect(status().isOk())
                .andExpect(view().name("books"))
                .andExpect(model().attributeExists("books"));

        verify(bookService).getAllBooks();
    }

    @Test
    @WithMockUser(roles = "CLIENT")
    void getBookDetails_existingBook_shouldReturnDetailsView() throws Exception {
        when(bookService.getBookByName("Dune")).thenReturn(sampleBook);

        mockMvc.perform(get("/books/Dune"))
                .andExpect(status().isOk())
                .andExpect(view().name("book-details"))
                .andExpect(model().attributeExists("book"))
                .andExpect(model().attribute("book", sampleBook));

        verify(bookService).getBookByName("Dune");
    }

    @Test
    @WithMockUser(roles = "CLIENT")
    void getBookDetails_whenNotFound_shouldReturnErrorView() throws Exception {
        when(bookService.getBookByName("Unknown")).thenThrow(new NotFoundException("Book not found"));

        mockMvc.perform(get("/books/Unknown"))
                .andExpect(status().isOk())
                .andExpect(view().name("error"))
                .andExpect(model().attribute("errorMessage", "Book not found"));

        verify(bookService).getBookByName("Unknown");
    }

    @Test
    @WithMockUser(roles = "EMPLOYEE")
    void addBookForm_shouldReturnBookForm() throws Exception {
        mockMvc.perform(get("/books/add"))
                .andExpect(status().isOk())
                .andExpect(view().name("book-form"))
                .andExpect(model().attributeExists("book", "ageGroups", "languages"));
    }

    @Test
    @WithMockUser(roles = "EMPLOYEE")
    void addBook_validData_shouldRedirectToBooks() throws Exception {
        mockMvc.perform(post("/books/add")
                        .with(csrf())
                        .param("name", "Clean Code")
                        .param("author", "Robert C. Martin")
                        .param("genre", "Programming")
                        .param("ageGroup", "ADULT")
                        .param("language", "ENGLISH")
                        .param("price", "45.00")
                        .param("quantity", "10")
                        .param("pages", "464")
                        .param("publicationYear", "2008-08-01")
                        .param("characteristics", "Hardcover")
                        .param("description", "A handbook of agile software craftsmanship"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/books"));

        verify(bookService).addBook(any(BookDTO.class));
    }

    @Test
    @WithMockUser(roles = "EMPLOYEE")
    void addBook_invalidData_shouldReturnBookFormWithErrors() throws Exception {
        mockMvc.perform(post("/books/add")
                        .with(csrf())
                        .param("name", "")
                        .param("price", "-10.00"))
                .andExpect(status().isOk())
                .andExpect(view().name("book-form"))
                .andExpect(model().attributeHasFieldErrors("book", "name"))
                .andExpect(model().attributeExists("ageGroups", "languages"));

        verify(bookService, never()).addBook(any());
    }

    @Test
    @WithMockUser(roles = "EMPLOYEE")
    void addBook_whenAlreadyExists_shouldReturnFormWithErrorMessage() throws Exception {
        doThrow(new AlreadyExistException("Book already exists"))
                .when(bookService).addBook(any(BookDTO.class));

        mockMvc.perform(post("/books/add")
                        .with(csrf())
                        .param("name", "Clean Code")
                        .param("author", "Robert C. Martin")
                        .param("genre", "Programming")
                        .param("ageGroup", "ADULT")
                        .param("language", "ENGLISH")
                        .param("price", "45.00")
                        .param("quantity", "10")
                        .param("pages", "464")
                        .param("publicationYear", "2008-08-01")
                        .param("characteristics", "Hardcover")
                        .param("description", "Description"))
                .andExpect(status().isOk())
                .andExpect(view().name("book-form"))
                .andExpect(model().attribute("errorMessage", "Book already exists"))
                .andExpect(model().attributeExists("ageGroups", "languages"));

        verify(bookService).addBook(any(BookDTO.class));
    }

    @Test
    @WithMockUser(roles = "EMPLOYEE")
    void editBookForm_existingBook_shouldReturnBookFormWithBook() throws Exception {
        when(bookService.getBookByName("Dune")).thenReturn(sampleBook);

        mockMvc.perform(get("/books/edit/Dune"))
                .andExpect(status().isOk())
                .andExpect(view().name("book-form"))
                .andExpect(model().attributeExists("book", "ageGroups", "languages"))
                .andExpect(model().attribute("book", sampleBook));

        verify(bookService).getBookByName("Dune");
    }

    @Test
    @WithMockUser(roles = "EMPLOYEE")
    void editBookForm_whenNotFound_shouldReturnErrorView() throws Exception {
        when(bookService.getBookByName("Unknown")).thenThrow(new NotFoundException("Book not found"));

        mockMvc.perform(get("/books/edit/Unknown"))
                .andExpect(status().isOk())
                .andExpect(view().name("error"))
                .andExpect(model().attribute("errorMessage", "Book not found"));

        verify(bookService).getBookByName("Unknown");
    }

    @Test
    @WithMockUser(roles = "EMPLOYEE")
    void updateBook_validData_shouldRedirectToBooks() throws Exception {
        mockMvc.perform(post("/books/edit/Dune")
                        .with(csrf())
                        .param("name", "Dune")
                        .param("author", "Frank Herbert")
                        .param("genre", "Sci-Fi")
                        .param("ageGroup", "ADULT")
                        .param("language", "ENGLISH")
                        .param("price", "25.00")
                        .param("quantity", "5")
                        .param("pages", "600")
                        .param("publicationYear", "1965-08-01")
                        .param("characteristics", "Paperback")
                        .param("description", "Classic sci-fi"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/books"));

        verify(bookService).updateBookByName(eq("Dune"), any(BookDTO.class));
    }

    @Test
    @WithMockUser(roles = "EMPLOYEE")
    void updateBook_invalidData_shouldReturnBookFormWithErrors() throws Exception {
        mockMvc.perform(post("/books/edit/Dune")
                        .with(csrf())
                        .param("name", ""))
                .andExpect(status().isOk())
                .andExpect(view().name("book-form"))
                .andExpect(model().attributeHasFieldErrors("book", "name"))
                .andExpect(model().attributeExists("ageGroups", "languages"));

        verify(bookService, never()).updateBookByName(any(), any());
    }

    @Test
    @WithMockUser(roles = "EMPLOYEE")
    void updateBook_whenAlreadyExists_shouldReturnErrorView() throws Exception {
        doThrow(new AlreadyExistException("Duplicate name"))
                .when(bookService).updateBookByName(eq("Dune"), any(BookDTO.class));

        mockMvc.perform(post("/books/edit/Dune")
                        .with(csrf())
                        .param("name", "Dune Messiah")
                        .param("author", "Frank Herbert")
                        .param("genre", "Sci-Fi")
                        .param("ageGroup", "ADULT")
                        .param("language", "ENGLISH")
                        .param("price", "25.00")
                        .param("quantity", "5")
                        .param("pages", "600")
                        .param("publicationYear", "1969-10-15")
                        .param("characteristics", "Paperback")
                        .param("description", "Sequel"))
                .andExpect(status().isOk())
                .andExpect(view().name("error"))
                .andExpect(model().attribute("errorMessage", "Duplicate name"));

        verify(bookService).updateBookByName(eq("Dune"), any(BookDTO.class));
    }

    @Test
    @WithMockUser(roles = "EMPLOYEE")
    void deleteBook_shouldRedirectToBooks() throws Exception {
        mockMvc.perform(post("/books/delete/Dune")
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/books"));

        verify(bookService).deleteBookByName("Dune");
    }

    @Test
    void unauthenticatedUser_shouldBeUnauthorized() throws Exception {
        mockMvc.perform(get("/books"))
                .andExpect(status().isUnauthorized());
    }
}