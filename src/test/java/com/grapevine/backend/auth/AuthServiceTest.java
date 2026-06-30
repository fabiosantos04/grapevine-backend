package com.grapevine.backend.auth;

import com.grapevine.backend.email.EmailService;
import com.grapevine.backend.security.JwtService;
import com.grapevine.backend.user.Role;
import com.grapevine.backend.user.User;
import com.grapevine.backend.user.UserRepository;
import com.grapevine.backend.audit.AuditLogService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock private UserRepository  userRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private JwtService      jwtService;
    @Mock private EmailService    emailService;
    @Mock private com.grapevine.backend.audit.AuditLogService auditLogService;

    @InjectMocks
    private AuthService authService;

    private User mockUser;

    @BeforeEach
    void setUp() {
        mockUser = User.builder()
                .id(1L)
                .fullName("Leonardo Jaramillo")
                .email("leonardo@test.com")
                .password("hashedPassword")
                .role(Role.ADMIN)
                .enabled(true)
                .mustChangePassword(false)
                .build();
    }

    // --- LOGIN ---

    @Test
    void login_credencialesCorrectas_retornaLoginResponse() {
        LoginRequest request = new LoginRequest();
        request.setEmail("leonardo@test.com");
        request.setPassword("password123");

        when(userRepository.findByEmail("leonardo@test.com"))
                .thenReturn(Optional.of(mockUser));
        when(passwordEncoder.matches("password123", "hashedPassword"))
                .thenReturn(true);
        when(jwtService.generateToken("leonardo@test.com"))
                .thenReturn("token-generado");

        LoginResponse response = authService.login(request);

        assertNotNull(response);
        assertEquals("token-generado",     response.getToken());
        assertEquals("leonardo@test.com",  response.getEmail());
        assertEquals("Leonardo Jaramillo", response.getFullName());
        assertEquals(Role.ADMIN,           response.getRole());
        assertFalse(response.getMustChangePassword());
    }

    @Test
    void login_emailNoExiste_lanzaExcepcion() {
        LoginRequest request = new LoginRequest();
        request.setEmail("noexiste@test.com");
        request.setPassword("cualquier");

        when(userRepository.findByEmail("noexiste@test.com"))
                .thenReturn(Optional.empty());

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> authService.login(request));
        assertEquals("Invalid credentials", ex.getMessage());
    }

    @Test
    void login_passwordIncorrecta_lanzaExcepcion() {
        LoginRequest request = new LoginRequest();
        request.setEmail("leonardo@test.com");
        request.setPassword("wrongPassword");

        when(userRepository.findByEmail("leonardo@test.com"))
                .thenReturn(Optional.of(mockUser));
        when(passwordEncoder.matches("wrongPassword", "hashedPassword"))
                .thenReturn(false);

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> authService.login(request));
        assertEquals("Invalid credentials", ex.getMessage());
    }

    // --- FORGOT PASSWORD ---

    @Test
    void forgotPassword_emailExiste_guardaNuevaPasswordYEnviaEmail() throws Exception {
        when(userRepository.findByEmail("leonardo@test.com"))
                .thenReturn(Optional.of(mockUser));
        when(passwordEncoder.encode(anyString()))
                .thenReturn("nuevaHasheada");

        authService.forgotPassword("leonardo@test.com");

        verify(userRepository).save(mockUser);
        assertTrue(mockUser.getMustChangePassword());
        verify(emailService).sendPasswordReset(
                eq("leonardo@test.com"),
                eq("Leonardo Jaramillo"),
                anyString()
        );
    }

    @Test
    void forgotPassword_emailNoExiste_lanzaExcepcion() {
        when(userRepository.findByEmail("noexiste@test.com"))
                .thenReturn(Optional.empty());

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> authService.forgotPassword("noexiste@test.com"));
        assertEquals("Email no registrado", ex.getMessage());
    }

    @Test
    void forgotPassword_errorAlEnviarEmail_noLanzaExcepcion() throws Exception {
        when(userRepository.findByEmail("leonardo@test.com"))
                .thenReturn(Optional.of(mockUser));
        when(passwordEncoder.encode(anyString()))
                .thenReturn("nuevaHasheada");
        doThrow(new RuntimeException("SMTP error"))
                .when(emailService).sendPasswordReset(anyString(), anyString(), anyString());

        assertDoesNotThrow(() -> authService.forgotPassword("leonardo@test.com"));
        verify(userRepository).save(mockUser);
    }
}