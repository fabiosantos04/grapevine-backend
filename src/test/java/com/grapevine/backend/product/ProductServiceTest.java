package com.grapevine.backend.product;

import com.grapevine.backend.product.dto.CreateProductRequest;
import com.grapevine.backend.product.dto.ProductResponse;
import com.grapevine.backend.audit.AuditLogService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock private ProductRepository productRepository;
    @Mock private com.grapevine.backend.audit.AuditLogService auditLogService;

    @InjectMocks
    private ProductService productService;

    private Product mockProduct;

    @BeforeEach
    void setUp() {
        mockProduct = Product.builder()
                .id(1L)
                .name("Malbec Reserva")
                .description("Vino tinto de alta gama")
                .price(new BigDecimal("89.90"))
                .stock(100)
                .category(ProductCategory.VINO_TINTO)
                .volume(750)
                .year(2021)
                .imageUrl("https://img.test.com/malbec.jpg")
                .active(true)
                .build();
    }

    // --- CREATE ---

    @Test
    void create_datosValidos_retornaProductResponse() {
        CreateProductRequest request = new CreateProductRequest();
        request.setName("Malbec Reserva");
        request.setDescription("Vino tinto de alta gama");
        request.setPrice(new BigDecimal("89.90"));
        request.setStock(100);
        request.setCategory(ProductCategory.VINO_TINTO);
        request.setVolume(750);
        request.setYear(2021);

        when(productRepository.save(any(Product.class))).thenReturn(mockProduct);

        ProductResponse response = productService.create(request);

        assertNotNull(response);
        assertEquals("Malbec Reserva",          response.getName());
        assertEquals(new BigDecimal("89.90"),    response.getPrice());
        assertEquals(100,                        response.getStock());
        assertEquals(ProductCategory.VINO_TINTO, response.getCategory());
        assertTrue(response.getActive());
    }

    // --- FIND ALL ---

    @Test
    void findAll_retornaListaDeProductos() {
        when(productRepository.findAll()).thenReturn(List.of(mockProduct));

        List<ProductResponse> result = productService.findAll();

        assertEquals(1, result.size());
        assertEquals("Malbec Reserva", result.get(0).getName());
    }

    @Test
    void findAll_sinProductos_retornaListaVacia() {
        when(productRepository.findAll()).thenReturn(List.of());

        assertTrue(productService.findAll().isEmpty());
    }

    // --- FIND BY ID ---

    @Test
    void findById_productoExiste_retornaProductResponse() {
        when(productRepository.findById(1L)).thenReturn(Optional.of(mockProduct));

        ProductResponse response = productService.findById(1L);

        assertNotNull(response);
        assertEquals(1L,             response.getId());
        assertEquals("Malbec Reserva", response.getName());
    }

    @Test
    void findById_productoNoExiste_lanzaExcepcion() {
        when(productRepository.findById(99L)).thenReturn(Optional.empty());

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> productService.findById(99L));
        assertEquals("Producto no encontrado", ex.getMessage());
    }

    // --- UPDATE STOCK ---

    @Test
    void updateStock_productoExiste_actualizaStock() {
        when(productRepository.findById(1L)).thenReturn(Optional.of(mockProduct));
        when(productRepository.save(any(Product.class))).thenReturn(mockProduct);

        productService.updateStock(1L, 200);

        assertEquals(200, mockProduct.getStock());
        verify(productRepository).save(mockProduct);
    }

    @Test
    void updateStock_productoNoExiste_lanzaExcepcion() {
        when(productRepository.findById(99L)).thenReturn(Optional.empty());

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> productService.updateStock(99L, 50));
        assertEquals("Product not found", ex.getMessage());
    }

    @Test
    void updateStock_stockCero_actualizaCorrectamente() {
        when(productRepository.findById(1L)).thenReturn(Optional.of(mockProduct));
        when(productRepository.save(any(Product.class))).thenReturn(mockProduct);

        productService.updateStock(1L, 0);

        assertEquals(0, mockProduct.getStock());
    }
}