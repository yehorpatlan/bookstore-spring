package com.epam.rd.autocode.spring.project;

import org.junit.platform.suite.api.SelectPackages;
import org.junit.platform.suite.api.Suite;

@Suite
@SelectPackages({
        "com.epam.rd.autocode.spring.project.controller",
        "com.epam.rd.autocode.spring.project.service.impl"
})
class ControllerAndServiceTestSuite {
}