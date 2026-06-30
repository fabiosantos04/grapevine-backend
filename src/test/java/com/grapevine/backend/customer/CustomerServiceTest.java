package com.grapevine.backend.customer;

import com.grapevine.backend.customer.dto.CreateCustomerRequest;
import com.grapevine.backend.customer.dto.CustomerResponse;
import com.grapevine.backend.customer.dto.UpdateCustomerRequest;
import com.grapevine.backend.audit.AuditLogService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CustomerServiceTest {

    @Mock private CustomerRepository customerRepository;
    @Mock private com.grapevine.backend.audit.AuditLogService auditLogService;

    @InjectMocks
    private CustomerService customerService;

    private Customer mockCustomer;

    @BeforeEach
    void setUp() {
        mockCustomer = Customer.builder()
                .id(1L)
                .razonSocial("Bodega Los Andes")
                .tipoDocumento(DocumentType.RUC)
                .documento("20512345678")
                .contacto("Juan Pérez")
                .telefono("987654321")
                .email("bodega@test.com")
                .segmento("Mayorista")
                .active(true)
                .build();
    }

    // --- FIND ALL ---

    @Test
    void findAll_retornaListaDeClientes() {
        when(customerRepository.findAll()).thenReturn(List.of(mockCustomer));

        List<CustomerResponse> result = customerService.findAll();

        assertEquals(1, result.size());
        assertEquals("Bodega Los Andes", result.get(0).getRazonSocial());
        assertEquals(DocumentType.RUC,   result.get(0).getTipoDocumento());
    }

    @Test
    void findAll_sinClientes_retornaListaVacia() {
        when(customerRepository.findAll()).thenReturn(List.of());

        assertTrue(customerService.findAll().isEmpty());
    }

    // --- CREATE ---

    @Test
    void create_datosValidos_retornaCustomerResponse() {
        CreateCustomerRequest request = new CreateCustomerRequest();
        request.setRazonSocial("Bodega Los Andes");
        request.setTipoDocumento(DocumentType.RUC);
        request.setDocumento("20512345678");
        request.setContacto("Juan Pérez");
        request.setTelefono("987654321");
        request.setEmail("bodega@test.com");
        request.setSegmento("Mayorista");

        when(customerRepository.save(any(Customer.class))).thenReturn(mockCustomer);

        CustomerResponse response = customerService.create(request);

        assertNotNull(response);
        assertEquals("Bodega Los Andes", response.getRazonSocial());
        assertEquals("20512345678",       response.getDocumento());
        assertTrue(response.getActive());
    }

    // --- UPDATE ---

    @Test
    void update_clienteExiste_actualizaCampos() {
        UpdateCustomerRequest request = new UpdateCustomerRequest();
        request.setRazonSocial("Bodega Actualizada");
        request.setTelefono("999888777");

        when(customerRepository.findById(1L)).thenReturn(Optional.of(mockCustomer));
        when(customerRepository.save(any(Customer.class))).thenReturn(mockCustomer);

        customerService.update(1L, request);

        assertEquals("Bodega Actualizada", mockCustomer.getRazonSocial());
        assertEquals("999888777",          mockCustomer.getTelefono());
        verify(customerRepository).save(mockCustomer);
    }

    @Test
    void update_clienteNoExiste_lanzaExcepcion() {
        when(customerRepository.findById(99L)).thenReturn(Optional.empty());

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> customerService.update(99L, new UpdateCustomerRequest()));
        assertEquals("Cliente no encontrado", ex.getMessage());
    }

    // --- TOGGLE ACTIVE ---

    @Test
    void toggleActive_clienteActivo_loDesactiva() {
        when(customerRepository.findById(1L)).thenReturn(Optional.of(mockCustomer));
        when(customerRepository.save(any(Customer.class))).thenReturn(mockCustomer);

        customerService.toggleActive(1L);

        assertFalse(mockCustomer.getActive());
        verify(customerRepository).save(mockCustomer);
    }

    @Test
    void toggleActive_clienteInactivo_loActiva() {
        mockCustomer.setActive(false);
        when(customerRepository.findById(1L)).thenReturn(Optional.of(mockCustomer));
        when(customerRepository.save(any(Customer.class))).thenReturn(mockCustomer);

        customerService.toggleActive(1L);

        assertTrue(mockCustomer.getActive());
    }

    @Test
    void toggleActive_clienteNoExiste_lanzaExcepcion() {
        when(customerRepository.findById(99L)).thenReturn(Optional.empty());

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> customerService.toggleActive(99L));
        assertEquals("Cliente no encontrado", ex.getMessage());
    }
}