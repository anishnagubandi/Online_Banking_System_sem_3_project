package com.banking.OnlineBankingSystem.controller;

import com.banking.OnlineBankingSystem.model.Admin;
import com.banking.OnlineBankingSystem.model.Customer;
import com.banking.OnlineBankingSystem.service.customerService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

@RestController
public class loginController {

    //TO GET THE REQUEST OBJECT ,TO GET THE SESSION ID.
    @GetMapping
    public String greet(HttpServletRequest request){
        return "hello anish"+request.getSession().getId();
    }
}


