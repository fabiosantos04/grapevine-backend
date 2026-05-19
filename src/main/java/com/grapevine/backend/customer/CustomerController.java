package com.grapevine.backend.customer;

import com.grapevine.backend.customer.dto.CreateCustomerRequest;
import com.grapevine.backend.customer.dto.CustomerResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/customers")
@RequiredArgsConstructor
public class CustomerController {

    private final CustomerService customerService;

    @GetMapping
    public List<CustomerResponse> findAll() {
        return customerService.findAll();
    }

    @PostMapping
    public CustomerResponse create(@RequestBody CreateCustomerRequest request) {
        return customerService.create(request);
    }
}