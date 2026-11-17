package com.epam.rd.autocode.spring.project.service.impl;

import com.epam.rd.autocode.spring.project.dto.BookDTO;
import com.epam.rd.autocode.spring.project.exception.AlreadyExistException;
import com.epam.rd.autocode.spring.project.exception.NotFoundException;
import com.epam.rd.autocode.spring.project.model.Book;
import com.epam.rd.autocode.spring.project.repo.BookRepository;
import com.epam.rd.autocode.spring.project.service.BookService;
import lombok.RequiredArgsConstructor;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class BookServiceImpl implements BookService {
    //TODO Place your code here
    private final BookRepository bookRepository;
    private final ModelMapper modelMapper;

    @Override
    public List<BookDTO> getAllBooks(){
        return bookRepository.findAll().stream()
                .map(book -> modelMapper.map(book, BookDTO.class))
                .toList();
    }

    @Override
    public BookDTO getBookByName(String name){
        Book book = bookRepository.findByName(name)
                .orElseThrow(() -> new NotFoundException("Book not found"));
        return modelMapper.map(book, BookDTO.class);
    }

    @Override
    public BookDTO updateBookByName(String name, BookDTO bookDTO){
        Book book = bookRepository.findByName(name)
                .orElseThrow(() -> new NotFoundException("Book not found"));

        book.setName(bookDTO.getName());
        book.setGenre(bookDTO.getGenre());
        book.setAgeGroup(bookDTO.getAgeGroup());
        book.setPrice(bookDTO.getPrice());
        book.setPublicationDate(bookDTO.getPublicationDate());
        book.setAuthor(bookDTO.getAuthor());
        book.setPages(bookDTO.getPages());
        book.setCharacteristics(bookDTO.getCharacteristics());
        book.setDescription(bookDTO.getDescription());
        book.setLanguage(bookDTO.getLanguage());

        Book updatedBook = bookRepository.save(book);
        return modelMapper.map(updatedBook, BookDTO.class);
    }

    @Override
    public void deleteBookByName(String name){
        Book book = bookRepository.findByName(name)
                .orElseThrow(() -> new NotFoundException("Book not found"));
        bookRepository.delete(book);
    }

    @Override
    public BookDTO addBook(BookDTO book){
        if(bookRepository.findByName(book.getName()).isPresent()){
            throw new AlreadyExistException("Book already exist");
        }
        Book bookEntity = modelMapper.map(book, Book.class);
        Book updatedBook = bookRepository.save(bookEntity);
        return modelMapper.map(updatedBook, BookDTO.class);
    }
}
