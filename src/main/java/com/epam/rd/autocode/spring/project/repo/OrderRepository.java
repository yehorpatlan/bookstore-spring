package com.epam.rd.autocode.spring.project.repo;


import com.epam.rd.autocode.spring.project.model.Order;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface OrderRepository extends JpaRepository<Order,Long> {
    // TODO Place your code here
    List<Order> findByClientEmail(String email);
    List<Order> findByEmployeeEmail(String email);
}
