package com.epam.rd.autocode.spring.project.controller;

import org.junit.platform.suite.api.SelectClasses;
import org.junit.platform.suite.api.Suite;

@Suite
@SelectClasses({
        HomeControllerTest.class,
        BookControllerTest.class,
        ClientControllerTest.class,
        EmployeeControllerTest.class,
        OrderControllerTest.class,
        ProfileControllerTest.class,
        GlobalUserAdviceTest.class
})
public class ControllerTest {
}