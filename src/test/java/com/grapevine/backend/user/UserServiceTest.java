package com.grapevine.backend.user;

import com.grapevine.backend.email.EmailService;
import com.grapevine.backend.user.dto.CreateUserRequest;
import com.grapevine.backend.user.dto.UpdateUserRequest;
import com.grapevine.backend.user.dto.UserResponse;
import com.grapevine.backend.audit.AuditLogService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock private UserRepository  userRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private EmailService    emailService;
    @Mock private com.grapevine.backend.audit.AuditLogService auditLogService;

    @InjectMocks
    private UserService userService;

    private User mockUser;

    @BeforeEach
    void setUp() {
        mockUser = User.builder()
                .id(1L)
                .fullName("Ana Torres")
                .email("ana@test.com")
                .password("hashed")
                .role(Role.CAJERO)
                .enabled(true)
                .mustChangePassword(true)
                .build();
    }

    // --- CREATE ---

    @Test
    void create_datosValidos_retornaUserResponse() throws Exception {
        CreateUserRequest request = new CreateUserRequest();
        request.setFullName("Ana Torres");
        request.setEmail("ana@test.com");
        request.setRole(Role.CAJERO);

        when(userRepository.existsByEmail("ana@test.com")).thenReturn(false);
        when(passwordEncoder.encode(anyString())).thenReturn("hashed");
        when(userRepository.save(any(User.class))).thenReturn(mockUser);

        UserResponse response = userService.create(request);

        assertNotNull(response);
        assertEquals("Ana Torres",  response.getFullName());
        assertEquals("ana@test.com", response.getEmail());
        assertEquals(Role.CAJERO,   response.getRole());
        assertTrue(response.getMustChangePassword());
        verify(emailService).sendUserCredentials(
                eq("ana@test.com"), eq("Ana Torres"), anyString());
    }

    @Test
    void create_emailDuplicado_lanzaExcepcion() {
        CreateUserRequest request = new CreateUserRequest();
        request.setEmail("ana@test.com");

        when(userRepository.existsByEmail("ana@test.com")).thenReturn(true);

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> userService.create(request));
        assertEquals("Email already exists", ex.getMessage());
        verify(userRepository, never()).save(any());
    }

    @Test
    void create_errorAlEnviarEmail_noLanzaExcepcion() throws Exception {
        CreateUserRequest request = new CreateUserRequest();
        request.setFullName("Ana Torres");
        request.setEmail("ana@test.com");
        request.setRole(Role.CAJERO);

        when(userRepository.existsByEmail("ana@test.com")).thenReturn(false);
        when(passwordEncoder.encode(anyString())).thenReturn("hashed");
        when(userRepository.save(any(User.class))).thenReturn(mockUser);
        doThrow(new RuntimeException("SMTP error"))
                .when(emailService).sendUserCredentials(anyString(), anyString(), anyString());

        assertDoesNotThrow(() -> userService.create(request));
    }

    // --- FIND ALL ---

    @Test
    void findAll_retornaListaDeUsuarios() {
        when(userRepository.findAll()).thenReturn(List.of(mockUser));

        List<UserResponse> result = userService.findAll();

        assertEquals(1, result.size());
        assertEquals("Ana Torres", result.get(0).getFullName());
    }

    @Test
    void findAll_sinUsuarios_retornaListaVacia() {
        when(userRepository.findAll()).thenReturn(List.of());

        List<UserResponse> result = userService.findAll();

        assertTrue(result.isEmpty());
    }

    // --- UPDATE ---

    @Test
    void update_usuarioExiste_actualizaCampos() {
        UpdateUserRequest request = new UpdateUserRequest();
        request.setFullName("Ana Torres Actualizada");
        request.setRole(Role.LOGISTICA);
        request.setEnabled(false);

        when(userRepository.findById(1L)).thenReturn(Optional.of(mockUser));
        when(userRepository.save(any(User.class))).thenReturn(mockUser);

        userService.update(1L, request);

        assertEquals("Ana Torres Actualizada", mockUser.getFullName());
        assertEquals(Role.LOGISTICA,           mockUser.getRole());
        assertFalse(mockUser.getEnabled());
        verify(userRepository).save(mockUser);
    }

    @Test
    void update_usuarioNoExiste_lanzaExcepcion() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        UpdateUserRequest request = new UpdateUserRequest();
        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> userService.update(99L, request));
        assertEquals("Usuario no encontrado", ex.getMessage());
    }
}