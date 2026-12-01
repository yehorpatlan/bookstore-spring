package com.epam.rd.autocode.spring.project.service.impl;

import com.epam.rd.autocode.spring.project.dto.BookDTO;
import com.epam.rd.autocode.spring.project.exception.AlreadyExistException;
import com.epam.rd.autocode.spring.project.exception.NotFoundException;
import com.epam.rd.autocode.spring.project.model.Book;
import com.epam.rd.autocode.spring.project.repo.BookRepository;
import com.epam.rd.autocode.spring.project.service.BookService;
import lombok.RequiredArgsConstructor;
import org.modelmapper.ModelMapper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class BookServiceImpl implements BookService {

    private final BookRepository bookRepository;
    private final ModelMapper modelMapper;

    @Override
    public List<BookDTO> getAllBooks() {
        return bookRepository.findAll().stream()
                .map(book -> modelMapper.map(book, BookDTO.class))
                .toList();
    }

    @Override
    public Page<BookDTO> getBooksPage(String keyword, int page, int size, String sortField, String sortDir) {
        String safeSortField = switch (sortField == null ? "" : sortField) {
            case "name", "author", "genre", "price", "quantity", "publicationYear", "pages", "id" -> sortField;
            default -> "id";
        };
        Sort.Direction direction = "desc".equalsIgnoreCase(sortDir) ? Sort.Direction.DESC : Sort.Direction.ASC;
        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.max(size, 1), Sort.by(direction, safeSortField));

        String normalizedKeyword = keyword == null ? "" : keyword.trim();
        return bookRepository.searchBooks(normalizedKeyword, pageable)
                .map(book -> modelMapper.map(book, BookDTO.class));
    }

    @Override
    public BookDTO getBookByName(String name) {
        Book book = bookRepository.findByName(name)
                .orElseThrow(() -> new NotFoundException("Book not found"));
        return modelMapper.map(book, BookDTO.class);
    }

    @Override
    public BookDTO updateBookByName(String name, BookDTO bookDTO) {
        Book book = bookRepository.findByName(name)
                .orElseThrow(() -> new NotFoundException("Book not found"));

        book.setName(bookDTO.getName());
        book.setGenre(bookDTO.getGenre());
        book.setAgeGroup(bookDTO.getAgeGroup());
        book.setPrice(bookDTO.getPrice());
        book.setPublicationYear(bookDTO.getPublicationYear());
        book.setAuthor(bookDTO.getAuthor());
        book.setPages(bookDTO.getPages());
        book.setQuantity(bookDTO.getQuantity() != null ? bookDTO.getQuantity() : 0);
        book.setCharacteristics(bookDTO.getCharacteristics());
        book.setDescription(bookDTO.getDescription());
        book.setLanguage(bookDTO.getLanguage());

        Book updatedBook = bookRepository.save(book);
        return modelMapper.map(updatedBook, BookDTO.class);
    }

    @Override
    public void deleteBookByName(String name) {
        Book book = bookRepository.findByName(name)
                .orElseThrow(() -> new NotFoundException("Book not found"));
        bookRepository.delete(book);
    }

    @Override
    public BookDTO addBook(BookDTO book) {
        if (bookRepository.findByName(book.getName()).isPresent()) {
            throw new AlreadyExistException("Book already exist");
        }
        Book bookEntity = modelMapper.map(book, Book.class);
        if (bookEntity.getQuantity() == null) {
            bookEntity.setQuantity(0);
        }
        Book updatedBook = bookRepository.save(bookEntity);
        return modelMapper.map(updatedBook, BookDTO.class);
    }
}