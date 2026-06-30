package com.grapevine.backend.purchaserequest;

import com.grapevine.backend.audit.AuditLogService;
import com.grapevine.backend.product.Product;
import com.grapevine.backend.product.ProductRepository;
import com.grapevine.backend.purchaserequest.dto.CreatePurchaseRequestDto;
import com.grapevine.backend.purchaserequest.dto.PurchaseRequestResponse;
import com.grapevine.backend.user.Role;
import com.grapevine.backend.user.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PurchaseRequestServiceTest {

    @Mock
    private PurchaseRequestRepository purchaseRequestRepository;
    @Mock
    private ProductRepository productRepository;
    @Mock
    private AuditLogService auditLogService;

    @InjectMocks
    private PurchaseRequestService purchaseRequestService;

    private Product mockProduct;
    private User mockUser;

    @BeforeEach
    void setUp() {
        mockProduct = Product.builder()
                .id(1L)
                .name("Malbec Reserva")
                .stock(10)
                .active(true)
                .build();

        mockUser = User.builder()
                .id(1L)
                .fullName("Carlos Logística")
                .email("carlos@test.com")
                .role(Role.LOGISTICA)
                .enabled(true)
                .build();
    }

    // helper para mockear el SecurityContext
    private void mockSecurityContext(User user) {
        Authentication authentication = mock(Authentication.class);
        SecurityContext securityContext = mock(SecurityContext.class);
        when(securityContext.getAuthentication()).thenReturn(authentication);
        when(authentication.getPrincipal()).thenReturn(user);
        SecurityContextHolder.setContext(securityContext);
    }

    // --- FIND ALL ---

    @Test
    void findAll_retornaListaDeSolicitudes() {
        PurchaseRequest request = PurchaseRequest.builder()
                .id(1L)
                .product(mockProduct)
                .requestedBy("Carlos Logística")
                .quantity(20)
                .justification("Stock bajo")
                .status(PurchaseRequestStatus.PENDING)
                .purchaseCreated(false)
                .createdAt(LocalDateTime.now())
                .build();

        when(purchaseRequestRepository.findAllByOrderByCreatedAtDesc())
                .thenReturn(List.of(request));

        List<PurchaseRequestResponse> result = purchaseRequestService.findAll();

        assertEquals(1, result.size());
        assertEquals("Malbec Reserva", result.get(0).getProductName());
        assertEquals("Carlos Logística", result.get(0).getRequestedBy());
        assertEquals(20, result.get(0).getQuantity());
        assertEquals(PurchaseRequestStatus.PENDING, result.get(0).getStatus());
    }

    @Test
    void findAll_sinSolicitudes_retornaListaVacia() {
        when(purchaseRequestRepository.findAllByOrderByCreatedAtDesc()).thenReturn(List.of());

        assertTrue(purchaseRequestService.findAll().isEmpty());
    }

    // --- CREATE ---

    @Test
    void create_datosValidos_retornaSolicitudCreada() {
        mockSecurityContext(mockUser);

        CreatePurchaseRequestDto dto = new CreatePurchaseRequestDto();
        dto.setProductId(1L);
        dto.setQuantity(20);
        dto.setJustification("Stock bajo en almacén");

        PurchaseRequest saved = PurchaseRequest.builder()
                .id(1L)
                .product(mockProduct)
                .requestedBy("Carlos Logística")
                .quantity(20)
                .justification("Stock bajo en almacén")
                .status(PurchaseRequestStatus.PENDING)
                .purchaseCreated(false)
                .createdAt(LocalDateTime.now())
                .build();

        when(productRepository.findById(1L)).thenReturn(Optional.of(mockProduct));
        when(purchaseRequestRepository.save(any(PurchaseRequest.class))).thenReturn(saved);

        PurchaseRequestResponse response = purchaseRequestService.create(dto);

        assertNotNull(response);
        assertEquals("Malbec Reserva", response.getProductName());
        assertEquals("Carlos Logística", response.getRequestedBy());
        assertEquals(20, response.getQuantity());
        assertEquals(PurchaseRequestStatus.PENDING, response.getStatus());
        assertFalse(response.getPurchaseCreated());
    }

    @Test
    void create_productoNoExiste_lanzaExcepcion() {
        mockSecurityContext(mockUser);

        CreatePurchaseRequestDto dto = new CreatePurchaseRequestDto();
        dto.setProductId(99L);
        dto.setQuantity(5);

        when(productRepository.findById(99L)).thenReturn(Optional.empty());

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> purchaseRequestService.create(dto));
        assertEquals("Producto no encontrado", ex.getMessage());
        verify(purchaseRequestRepository, never()).save(any());
    }

    // --- UPDATE STATUS ---

    @Test
    void updateStatus_solicitudExiste_actualizaEstado() {
        PurchaseRequest request = PurchaseRequest.builder()
                .id(1L)
                .product(mockProduct)
                .requestedBy("Carlos Logística")
                .quantity(20)
                .status(PurchaseRequestStatus.PENDING)
                .purchaseCreated(false)
                .createdAt(LocalDateTime.now())
                .build();

        PurchaseRequest saved = PurchaseRequest.builder()
                .id(1L)
                .product(mockProduct)
                .requestedBy("Carlos Logística")
                .quantity(20)
                .status(PurchaseRequestStatus.APPROVED)
                .purchaseCreated(false)
                .createdAt(LocalDateTime.now())
                .build();

        when(purchaseRequestRepository.findById(1L)).thenReturn(Optional.of(request));
        when(purchaseRequestRepository.save(any(PurchaseRequest.class))).thenReturn(saved);

        PurchaseRequestResponse response = purchaseRequestService.updateStatus(
                1L, PurchaseRequestStatus.APPROVED);

        assertEquals(PurchaseRequestStatus.APPROVED, response.getStatus());
        verify(purchaseRequestRepository).save(request);
    }
    @Test
    void updateStatus_solicitudNoExiste_lanzaExcepcion() {
        when(purchaseRequestRepository.findById(99L)).thenReturn(Optional.empty());

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> purchaseRequestService.updateStatus(99L, PurchaseRequestStatus.APPROVED));
        assertEquals("Solicitud no encontrada", ex.getMessage());
    }

    @Test
    void updateStatus_rechazo_actualizaAEstadoRechazado() {
        PurchaseRequest request = PurchaseRequest.builder()
                .id(1L)
                .product(mockProduct)
                .requestedBy("Carlos Logística")
                .quantity(20)
                .status(PurchaseRequestStatus.PENDING)
                .purchaseCreated(false)
                .createdAt(LocalDateTime.now())
                .build();

        PurchaseRequest saved = PurchaseRequest.builder()
                .id(1L)
                .product(mockProduct)
                .requestedBy("Carlos Logística")
                .quantity(20)
                .status(PurchaseRequestStatus.REJECTED)
                .purchaseCreated(false)
                .createdAt(LocalDateTime.now())
                .build();

        when(purchaseRequestRepository.findById(1L)).thenReturn(Optional.of(request));
        when(purchaseRequestRepository.save(any(PurchaseRequest.class))).thenReturn(saved);

        PurchaseRequestResponse response = purchaseRequestService.updateStatus(
                1L, PurchaseRequestStatus.REJECTED);

        assertEquals(PurchaseRequestStatus.REJECTED, response.getStatus());
    }

    // --- MARK PURCHASE CREATED ---

    @Test
    void markPurchaseCreated_solicitudExiste_marcaComoCreada() {
        PurchaseRequest request = PurchaseRequest.builder()
                .id(1L)
                .product(mockProduct)
                .requestedBy("Carlos Logística")
                .quantity(20)
                .status(PurchaseRequestStatus.APPROVED)
                .purchaseCreated(false)
                .createdAt(LocalDateTime.now())
                .build();

        PurchaseRequest saved = PurchaseRequest.builder()
                .id(1L)
                .product(mockProduct)
                .requestedBy("Carlos Logística")
                .quantity(20)
                .status(PurchaseRequestStatus.APPROVED)
                .purchaseCreated(true)
                .createdAt(LocalDateTime.now())
                .build();

        when(purchaseRequestRepository.findById(1L)).thenReturn(Optional.of(request));
        when(purchaseRequestRepository.save(any(PurchaseRequest.class))).thenReturn(saved);

        PurchaseRequestResponse response = purchaseRequestService.markPurchaseCreated(1L);

        assertTrue(response.getPurchaseCreated());
    }

    @Test
    void markPurchaseCreated_solicitudNoExiste_lanzaExcepcion() {
        when(purchaseRequestRepository.findById(99L)).thenReturn(Optional.empty());

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> purchaseRequestService.markPurchaseCreated(99L));
        assertEquals("Solicitud no encontrada", ex.getMessage());
    }
}