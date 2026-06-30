package com.grapevine.backend.cash;

import com.grapevine.backend.audit.AuditLogService;
import com.grapevine.backend.bank.BankAccount;
import com.grapevine.backend.bank.BankAccountRepository;
import com.grapevine.backend.cash.dto.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CashServiceTest {

    @Mock
    private CashRegisterRepository cashRegisterRepository;
    @Mock
    private CashMovementRepository cashMovementRepository;
    @Mock
    private BankAccountRepository bankAccountRepository;
    @Mock
    private AuditLogService auditLogService;

    @InjectMocks
    private CashService cashService;

    private CashRegister mockCashRegister;

    @BeforeEach
    void setUp() {
        mockCashRegister = CashRegister.builder()
                .id(1L)
                .openingAmount(new BigDecimal("500.00"))
                .currentBalance(new BigDecimal("500.00"))
                .status(CashRegisterStatus.OPEN)
                .openedAt(LocalDateTime.now())
                .movements(new ArrayList<>())
                .build();
    }

    // --- OPEN ---

    @Test
    void open_noHayCajaAbierta_abreCajaCorrectamente() {
        OpenCashRegisterRequest request = new OpenCashRegisterRequest();
        request.setOpeningAmount(new BigDecimal("500.00"));

        when(cashRegisterRepository.findByStatus(CashRegisterStatus.OPEN))
                .thenReturn(Optional.empty());
        when(cashRegisterRepository.save(any(CashRegister.class)))
                .thenReturn(mockCashRegister);

        CashRegisterResponse response = cashService.open(request);

        assertNotNull(response);
        assertEquals(new BigDecimal("500.00"), response.getOpeningAmount());
        assertEquals(CashRegisterStatus.OPEN, response.getStatus());
        verify(cashRegisterRepository).save(any(CashRegister.class));
    }

    @Test
    void open_yaExisteCajaAbierta_lanzaExcepcion() {
        OpenCashRegisterRequest request = new OpenCashRegisterRequest();
        request.setOpeningAmount(new BigDecimal("500.00"));

        when(cashRegisterRepository.findByStatus(CashRegisterStatus.OPEN))
                .thenReturn(Optional.of(mockCashRegister));

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> cashService.open(request));
        assertEquals("Ya existe una caja abierta", ex.getMessage());
        verify(cashRegisterRepository, never()).save(any());
    }

    // --- CLOSE ---

    @Test
    void close_cajaAbierta_cierraCajaCorrectamente() {
        CloseCashRegisterRequest request = new CloseCashRegisterRequest();
        request.setClosingAmount(new BigDecimal("650.00"));
        request.setBankAccountId(null);

        CashRegister closed = CashRegister.builder()
                .id(1L)
                .openingAmount(new BigDecimal("500.00"))
                .closingAmount(new BigDecimal("650.00"))
                .currentBalance(new BigDecimal("500.00"))
                .status(CashRegisterStatus.CLOSED)
                .openedAt(LocalDateTime.now())
                .closedAt(LocalDateTime.now())
                .movements(new ArrayList<>())
                .build();

        when(cashRegisterRepository.findByStatus(CashRegisterStatus.OPEN))
                .thenReturn(Optional.of(mockCashRegister));
        when(cashRegisterRepository.save(any(CashRegister.class))).thenReturn(closed);

        CashRegisterResponse response = cashService.close(request);

        assertNotNull(response);
        assertEquals(CashRegisterStatus.CLOSED, response.getStatus());
        assertEquals(new BigDecimal("650.00"), response.getClosingAmount());
    }

    @Test
    void close_conCuentaBancaria_transfiereSaldo() {
        CloseCashRegisterRequest request = new CloseCashRegisterRequest();
        request.setClosingAmount(new BigDecimal("650.00"));
        request.setBankAccountId(1L);

        BankAccount bankAccount = BankAccount.builder()
                .id(1L)
                .balance(new BigDecimal("1000.00"))
                .build();

        CashRegister closed = CashRegister.builder()
                .id(1L)
                .openingAmount(new BigDecimal("500.00"))
                .closingAmount(new BigDecimal("650.00"))
                .currentBalance(new BigDecimal("500.00"))
                .status(CashRegisterStatus.CLOSED)
                .openedAt(LocalDateTime.now())
                .movements(new ArrayList<>())
                .build();

        when(cashRegisterRepository.findByStatus(CashRegisterStatus.OPEN))
                .thenReturn(Optional.of(mockCashRegister));
        when(bankAccountRepository.findById(1L)).thenReturn(Optional.of(bankAccount));
        when(cashRegisterRepository.save(any(CashRegister.class))).thenReturn(closed);

        cashService.close(request);

        // saldo anterior 1000 + balance de caja 500 = 1500
        assertEquals(new BigDecimal("1500.00"), bankAccount.getBalance());
        verify(bankAccountRepository).save(bankAccount);
    }

    @Test
    void close_noHayCajaAbierta_lanzaExcepcion() {
        when(cashRegisterRepository.findByStatus(CashRegisterStatus.OPEN))
                .thenReturn(Optional.empty());

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> cashService.close(new CloseCashRegisterRequest()));
        assertEquals("No hay caja abierta", ex.getMessage());
    }
    @Test
    void createMovement_ingreso_aumentaBalance() {
        CreateCashMovementRequest request = new CreateCashMovementRequest();
        request.setType(MovementType.INCOME);
        request.setDescription("Venta al contado");
        request.setAmount(new BigDecimal("200.00"));
        request.setReceiptUrl(null);

        CashMovement savedMovement = CashMovement.builder()
                .id(1L)
                .type(MovementType.INCOME)
                .description("Venta al contado")
                .amount(new BigDecimal("200.00"))
                .status(MovementStatus.APPROVED)
                .affectsBalance(true)
                .createdAt(LocalDateTime.now())
                .cashRegister(mockCashRegister)
                .build();

        when(cashRegisterRepository.findByStatus(CashRegisterStatus.OPEN))
                .thenReturn(Optional.of(mockCashRegister));
        when(cashMovementRepository.save(any(CashMovement.class))).thenReturn(savedMovement);
        when(cashRegisterRepository.save(any(CashRegister.class))).thenReturn(mockCashRegister);

        CashMovementResponse response = cashService.createMovement(request);

        assertNotNull(response);
        assertEquals(MovementType.INCOME, response.getType());
        assertEquals(MovementStatus.APPROVED, response.getStatus());
        // balance debe aumentar: 500 + 200 = 700
        assertEquals(new BigDecimal("700.00"), mockCashRegister.getCurrentBalance());
    }

    @Test
    void createMovement_gastoConComprobante_quedaPendiente() {
        CreateCashMovementRequest request = new CreateCashMovementRequest();
        request.setType(MovementType.EXPENSE);
        request.setDescription("Compra de útiles");
        request.setAmount(new BigDecimal("50.00"));
        request.setReceiptUrl("https://comprobantes.com/recibo.pdf");

        CashMovement savedMovement = CashMovement.builder()
                .id(2L)
                .type(MovementType.EXPENSE)
                .description("Compra de útiles")
                .amount(new BigDecimal("50.00"))
                .receiptUrl("https://comprobantes.com/recibo.pdf")
                .status(MovementStatus.PENDING)
                .affectsBalance(true)
                .createdAt(LocalDateTime.now())
                .cashRegister(mockCashRegister)
                .build();

        when(cashRegisterRepository.findByStatus(CashRegisterStatus.OPEN))
                .thenReturn(Optional.of(mockCashRegister));
        when(cashMovementRepository.save(any(CashMovement.class))).thenReturn(savedMovement);
        when(cashRegisterRepository.save(any(CashRegister.class))).thenReturn(mockCashRegister);

        CashMovementResponse response = cashService.createMovement(request);

        assertEquals(MovementStatus.PENDING, response.getStatus());
    }

    @Test
    void createMovement_gastoSinComprobante_quedaAprobado() {
        CreateCashMovementRequest request = new CreateCashMovementRequest();
        request.setType(MovementType.EXPENSE);
        request.setDescription("Gasto sin comprobante");
        request.setAmount(new BigDecimal("30.00"));
        request.setReceiptUrl(null);

        CashMovement savedMovement = CashMovement.builder()
                .id(3L)
                .type(MovementType.EXPENSE)
                .description("Gasto sin comprobante")
                .amount(new BigDecimal("30.00"))
                .status(MovementStatus.APPROVED)
                .affectsBalance(true)
                .createdAt(LocalDateTime.now())
                .cashRegister(mockCashRegister)
                .build();

        when(cashRegisterRepository.findByStatus(CashRegisterStatus.OPEN))
                .thenReturn(Optional.of(mockCashRegister));
        when(cashMovementRepository.save(any(CashMovement.class))).thenReturn(savedMovement);
        when(cashRegisterRepository.save(any(CashRegister.class))).thenReturn(mockCashRegister);

        CashMovementResponse response = cashService.createMovement(request);

        assertEquals(MovementStatus.APPROVED, response.getStatus());
    }

    @Test
    void createMovement_noHayCajaAbierta_lanzaExcepcion() {
        when(cashRegisterRepository.findByStatus(CashRegisterStatus.OPEN))
                .thenReturn(Optional.empty());

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> cashService.createMovement(new CreateCashMovementRequest()));
        assertEquals("No hay caja abierta", ex.getMessage());
    }

    // --- GET CURRENT ---

    @Test
    void getCurrentCashRegister_cajaAbierta_retornaCaja() {
        when(cashRegisterRepository.findByStatus(CashRegisterStatus.OPEN))
                .thenReturn(Optional.of(mockCashRegister));

        CashRegisterResponse response = cashService.getCurrentCashRegister();

        assertNotNull(response);
        assertEquals(CashRegisterStatus.OPEN, response.getStatus());
        assertEquals(new BigDecimal("500.00"), response.getCurrentBalance());
    }

    @Test
    void getCurrentCashRegister_noHayCaja_lanzaExcepcion() {
        when(cashRegisterRepository.findByStatus(CashRegisterStatus.OPEN))
                .thenReturn(Optional.empty());

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> cashService.getCurrentCashRegister());
        assertEquals("No hay caja abierta", ex.getMessage());
    }
}