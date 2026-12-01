package com.epam.rd.autocode.spring.project.model;

import com.epam.rd.autocode.spring.project.model.enums.AgeGroup;
import com.epam.rd.autocode.spring.project.model.enums.Language;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "BOOKS")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Book {
    // TODO Place your code here
    @Id
    @Column(name = "ID")
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "NAME")
    private String name;

    @Column(name = "GENRE")
    private String genre;

    @Column(name = "AGE_GROUP")
    @Enumerated(EnumType.STRING)
    private AgeGroup ageGroup;

    @Column(name = "PRICE")
    private BigDecimal price;

    @Column(name = "PUBLICATION_YEAR")
    private LocalDate publicationYear;

    @Column(name = "AUTHOR")
    private String author;

    @Column(name = "NUMBER_OF_PAGES")
    private Integer pages;

    @Column(name = "CHARACTERISTICS")
    private String characteristics;

    @Column(name = "DESCRIPTION")
    private String description;

    @Column(name = "LANGUAGE")
    @Enumerated(EnumType.STRING)
    private Language language;

    @Column(name = "quantity")
    @NotNull
    private Integer quantity;
}
