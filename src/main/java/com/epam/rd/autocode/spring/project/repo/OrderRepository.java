package com.epam.rd.autocode.spring.project.repo;

import com.epam.rd.autocode.spring.project.model.Order;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface OrderRepository extends JpaRepository<Order, Long> {

    List<Order> findByClientEmail(String email);

    List<Order> findByEmployeeEmail(String email);

    @Query("""
            SELECT o FROM Order o
            WHERE (:clientEmail IS NULL OR :clientEmail = '' OR LOWER(o.client.email) = LOWER(:clientEmail))
              AND (:keyword IS NULL OR :keyword = ''
                   OR LOWER(o.client.email) LIKE LOWER(CONCAT('%', :keyword, '%'))
                   OR LOWER(CAST(o.status AS string)) LIKE LOWER(CONCAT('%', :keyword, '%'))
                   OR STR(o.id) LIKE CONCAT('%', :keyword, '%'))
            """)
    Page<Order> searchOrders(@Param("clientEmail") String clientEmail,
                             @Param("keyword") String keyword,
                             Pageable pageable);
}