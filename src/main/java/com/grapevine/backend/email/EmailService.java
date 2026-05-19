package com.grapevine.backend.email;

import lombok.RequiredArgsConstructor;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class EmailService {

    private final JavaMailSender mailSender;

    public void sendUserCredentials(
            String to,
            String fullName,
            String password
    ) {

        SimpleMailMessage message =
                new SimpleMailMessage();

        message.setTo(to);

        message.setSubject(
                "Credenciales de acceso - Grapevine ERP"
        );

        message.setText(
                """
                Hola %s,

                Tu cuenta ha sido creada correctamente.

                Credenciales:

                Email:
                %s

                Contraseña:
                %s

                Te recomendamos cambiar tu contraseña
                después de iniciar sesión.

                Grapevine ERP
                """
                        .formatted(
                                fullName,
                                to,
                                password
                        )
        );

        mailSender.send(message);
    }
}