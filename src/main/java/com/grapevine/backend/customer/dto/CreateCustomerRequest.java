package com.grapevine.backend.customer.dto;

import com.grapevine.backend.customer.DocumentType;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CreateCustomerRequest {

    private String razonSocial;
    private DocumentType tipoDocumento;
    private String documento;
    private String contacto;
    private String telefono;
    private String email;
    private String segmento;
}