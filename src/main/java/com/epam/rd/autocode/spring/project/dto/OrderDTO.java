package com.epam.rd.autocode.spring.project.dto;

import com.epam.rd.autocode.spring.project.model.enums.OrderStatus;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class OrderDTO{
    // TODO Place your code here
    private Long id;

    @NotBlank
    @Email
    private String clientEmail;

    @Email
    private String employeeEmail;

    @NotNull
    private LocalDateTime orderDate;

    @NotNull
    private BigDecimal price;
    private List<BookItemDTO> bookItems;

    private OrderStatus status;
}
