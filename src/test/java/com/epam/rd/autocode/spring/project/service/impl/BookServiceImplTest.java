package com.epam.rd.autocode.spring.project.service.impl;

import com.epam.rd.autocode.spring.project.dto.BookDTO;
import com.epam.rd.autocode.spring.project.exception.AlreadyExistException;
import com.epam.rd.autocode.spring.project.exception.NotFoundException;
import com.epam.rd.autocode.spring.project.model.Book;
import com.epam.rd.autocode.spring.project.model.enums.AgeGroup;
import com.epam.rd.autocode.spring.project.model.enums.Language;
import com.epam.rd.autocode.spring.project.repo.BookRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.modelmapper.ModelMapper;
import org.springframework.data.domain.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BookServiceImplTest {

    @Mock
    private BookRepository bookRepository;

    @Mock
    private ModelMapper modelMapper;

    @InjectMocks
    private BookServiceImpl bookService;

    private Book sampleBookEntity() {
        Book book = new Book();
        book.setId(1L);
        book.setName("Clean Code");
        book.setAuthor("Robert C. Martin");
        book.setGenre("Programming");
        book.setAgeGroup(AgeGroup.ADULT);
        book.setLanguage(Language.ENGLISH);
        book.setPrice(BigDecimal.valueOf(500));
        book.setQuantity(10);
        book.setPages(464);
        book.setPublicationYear(LocalDate.of(2008, 8, 1));
        book.setCharacteristics("Hardcover");
        book.setDescription("Agile craftsmanship");
        return book;
    }

    private BookDTO sampleBookDTO() {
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
        dto.setDescription("Agile craftsmanship");
        return dto;
    }

    @Test
    void getAllBooks_shouldMapAllBooksToDTOs() {
        Book book = sampleBookEntity();
        BookDTO dto = sampleBookDTO();
        when(bookRepository.findAll()).thenReturn(List.of(book));
        when(modelMapper.map(book, BookDTO.class)).thenReturn(dto);

        List<BookDTO> result = bookService.getAllBooks();

        assertThat(result).hasSize(1).containsExactly(dto);
        verify(bookRepository).findAll();
        verify(modelMapper).map(book, BookDTO.class);
    }

    @Test
    void getBooksPage_shouldNormalizeKeywordAndSortDirection() {
        Book book = sampleBookEntity();
        BookDTO dto = sampleBookDTO();
        Pageable expectedPageable = PageRequest.of(0, 1, Sort.by(Sort.Direction.DESC, "price"));
        Page<Book> bookPage = new PageImpl<>(List.of(book), expectedPageable, 1);

        when(bookRepository.searchBooks("clean", expectedPageable)).thenReturn(bookPage);
        when(modelMapper.map(book, BookDTO.class)).thenReturn(dto);

        Page<BookDTO> result = bookService.getBooksPage("  clean  ", -1, 0, "price", "desc");

        assertThat(result.getContent()).containsExactly(dto);
        assertThat(result.getTotalElements()).isEqualTo(1);
        verify(bookRepository).searchBooks("clean", expectedPageable);
    }

    @Test
    void getBooksPage_invalidSortField_shouldFallbackToIdAsc() {
        Pageable expectedPageable = PageRequest.of(1, 5, Sort.by(Sort.Direction.ASC, "id"));
        when(bookRepository.searchBooks("", expectedPageable)).thenReturn(Page.empty());

        Page<BookDTO> result = bookService.getBooksPage(null, 1, 5, "unknownField", "asc");

        assertThat(result.isEmpty()).isTrue();
        verify(bookRepository).searchBooks("", expectedPageable);
    }

    @Test
    void getBookByName_whenFound_shouldReturnMappedDTO() {
        Book book = sampleBookEntity();
        BookDTO dto = sampleBookDTO();
        when(bookRepository.findByName("Clean Code")).thenReturn(Optional.of(book));
        when(modelMapper.map(book, BookDTO.class)).thenReturn(dto);

        BookDTO result = bookService.getBookByName("Clean Code");

        assertThat(result).isEqualTo(dto);
    }

    @Test
    void getBookByName_whenNotFound_shouldThrowNotFoundException() {
        when(bookRepository.findByName("Missing")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> bookService.getBookByName("Missing"))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Book not found");
    }

    @Test
    void updateBookByName_whenFound_shouldUpdateFieldsAndSave() {
        Book existing = sampleBookEntity();
        BookDTO updateDTO = sampleBookDTO();
        updateDTO.setName("Clean Code 2nd Ed");
        updateDTO.setPrice(BigDecimal.valueOf(650));
        updateDTO.setQuantity(null);

        Book saved = sampleBookEntity();
        saved.setName("Clean Code 2nd Ed");
        saved.setPrice(BigDecimal.valueOf(650));
        saved.setQuantity(0);

        BookDTO mappedResult = sampleBookDTO();
        mappedResult.setName("Clean Code 2nd Ed");
        mappedResult.setPrice(BigDecimal.valueOf(650));
        mappedResult.setQuantity(0);

        when(bookRepository.findByName("Clean Code")).thenReturn(Optional.of(existing));
        when(bookRepository.save(existing)).thenReturn(saved);
        when(modelMapper.map(saved, BookDTO.class)).thenReturn(mappedResult);

        BookDTO result = bookService.updateBookByName("Clean Code", updateDTO);

        assertThat(existing.getName()).isEqualTo("Clean Code 2nd Ed");
        assertThat(existing.getPrice()).isEqualByComparingTo("650");
        assertThat(existing.getQuantity()).isZero();
        assertThat(result.getName()).isEqualTo("Clean Code 2nd Ed");
        verify(bookRepository).save(existing);
    }

    @Test
    void updateBookByName_whenNotFound_shouldThrowNotFoundException() {
        when(bookRepository.findByName("Unknown")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> bookService.updateBookByName("Unknown", sampleBookDTO()))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Book not found");

        verify(bookRepository, never()).save(any());
    }

    @Test
    void deleteBookByName_whenFound_shouldDeleteBook() {
        Book book = sampleBookEntity();
        when(bookRepository.findByName("Clean Code")).thenReturn(Optional.of(book));

        bookService.deleteBookByName("Clean Code");

        verify(bookRepository).delete(book);
    }

    @Test
    void deleteBookByName_whenNotFound_shouldThrowNotFoundException() {
        when(bookRepository.findByName("Unknown")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> bookService.deleteBookByName("Unknown"))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Book not found");

        verify(bookRepository, never()).delete(any());
    }

    @Test
    void addBook_whenNotExists_shouldSetDefaultQuantityIfNullAndSave() {
        BookDTO inputDTO = sampleBookDTO();
        inputDTO.setQuantity(null);

        Book mappedEntity = sampleBookEntity();
        mappedEntity.setQuantity(null);

        Book savedEntity = sampleBookEntity();
        savedEntity.setQuantity(0);

        BookDTO outputDTO = sampleBookDTO();
        outputDTO.setQuantity(0);

        when(bookRepository.findByName("Clean Code")).thenReturn(Optional.empty());
        when(modelMapper.map(inputDTO, Book.class)).thenReturn(mappedEntity);
        when(bookRepository.save(any(Book.class))).thenReturn(savedEntity);
        when(modelMapper.map(savedEntity, BookDTO.class)).thenReturn(outputDTO);

        BookDTO result = bookService.addBook(inputDTO);

        ArgumentCaptor<Book> captor = ArgumentCaptor.forClass(Book.class);
        verify(bookRepository).save(captor.capture());
        assertThat(captor.getValue().getQuantity()).isZero();
        assertThat(result.getQuantity()).isZero();
    }

    @Test
    void addBook_whenAlreadyExists_shouldThrowAlreadyExistException() {
        when(bookRepository.findByName("Clean Code")).thenReturn(Optional.of(sampleBookEntity()));

        assertThatThrownBy(() -> bookService.addBook(sampleBookDTO()))
                .isInstanceOf(AlreadyExistException.class)
                .hasMessage("Book already exist");

        verify(bookRepository, never()).save(any());
    }
}