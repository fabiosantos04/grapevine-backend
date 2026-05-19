package com.grapevine.backend.customer;

import com.grapevine.backend.customer.dto.CreateCustomerRequest;
import com.grapevine.backend.customer.dto.CustomerResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CustomerService {

    private final CustomerRepository customerRepository;

    public List<CustomerResponse> findAll() {
        return customerRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    public CustomerResponse create(CreateCustomerRequest request) {
        Customer customer = Customer.builder()
                .razonSocial(request.getRazonSocial())
                .tipoDocumento(request.getTipoDocumento())
                .documento(request.getDocumento())
                .contacto(request.getContacto())
                .telefono(request.getTelefono())
                .email(request.getEmail())
                .segmento(request.getSegmento())
                .active(true)
                .build();

        return toResponse(customerRepository.save(customer));
    }

    private CustomerResponse toResponse(Customer c) {
        return CustomerResponse.builder()
                .id(c.getId())
                .razonSocial(c.getRazonSocial())
                .tipoDocumento(c.getTipoDocumento())
                .documento(c.getDocumento())
                .contacto(c.getContacto())
                .telefono(c.getTelefono())
                .email(c.getEmail())
                .segmento(c.getSegmento())
                .active(c.getActive())
                .build();
    }
}