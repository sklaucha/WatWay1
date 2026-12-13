package com.example.demo.Seguridad.Services;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.util.HtmlUtils;

import java.io.UnsupportedEncodingException;

// Manda los mails por SMTP (por defecto Gmail, se configura en el .env).
// Si no hay usuario de mail configurado, no manda nada y escribe el link
// en la consola: así se puede probar sin tener una cuenta de mail.
@Slf4j
@Service
@RequiredArgsConstructor
public class SmtpEmailService implements EmailService {

    private final JavaMailSender mailSender;

    @Value("${spring.mail.username:}")
    private String remitente;

    @Value("${app.reset-password.minutos:30}")
    private long minutosValidez;

    // @Async: el mail sale en otro hilo. La respuesta al usuario no espera
    // al servidor de mail, y tarda lo mismo exista o no el email.
    @Async
    @Override
    public void enviarLinkRecuperacion(String destinatario, String nombre, String link) {
        if (remitente == null || remitente.isBlank()) {
            log.warn("MAIL_USERNAME no está configurado: no se envió el mail a {}. Link para restablecer la contraseña: {}",
                    destinatario, link);
            return;
        }

        try {
            MimeMessage mensaje = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mensaje, true, "UTF-8");
            helper.setFrom(remitente, "WatWay");
            helper.setTo(destinatario);
            helper.setSubject("Restablecé tu contraseña de WatWay");
            // Se manda en texto plano y en HTML: cada programa de mail muestra el que puede
            helper.setText(textoPlano(nombre, link), html(nombre, link));
            mailSender.send(mensaje);
            log.info("Mail de recuperación enviado a {}", destinatario);
        } catch (MessagingException | MailException | UnsupportedEncodingException e) {
            // El usuario ya recibió la respuesta genérica: el error queda solo en la consola
            log.error("No se pudo enviar el mail de recuperación a {}: {}", destinatario, e.getMessage());
        }
    }

    private String textoPlano(String nombre, String link) {
        return "Hola " + nombre + ",\n\n"
                + "Recibimos un pedido para restablecer la contraseña de tu cuenta de WatWay.\n"
                + "Entrá a este link para elegir una nueva (vence en " + minutosValidez + " minutos):\n\n"
                + link + "\n\n"
                + "Si no fuiste vos, ignorá este mail: tu contraseña sigue siendo la misma.\n";
    }

    private String html(String nombre, String link) {
        // El nombre lo escribió el usuario: se escapa para que no se pueda meter HTML en el mail
        String nombreSeguro = HtmlUtils.htmlEscape(nombre == null ? "" : nombre);
        return """
                <div style="background:#e8eff7;padding:30px 0;font-family:Arial,sans-serif;">
                  <div style="max-width:440px;margin:0 auto;background:#fffdf8;border:2px solid #c5a45d;border-radius:12px;overflow:hidden;">
                    <div style="background:#102e59;color:#d8bd7a;text-align:center;padding:22px;">
                      <div style="font-size:11px;letter-spacing:3px;">REPÚBLICA DE WATWAY</div>
                      <div style="font-size:26px;letter-spacing:6px;font-weight:bold;margin-top:8px;">WATWAY</div>
                    </div>
                    <div style="padding:26px;color:#102e59;">
                      <p style="margin:0 0 14px;font-size:16px;">Hola %s,</p>
                      <p style="margin:0 0 22px;font-size:14px;color:#41506a;">
                        Recibimos un pedido para restablecer la contraseña de tu cuenta.
                        Tocá el botón para elegir una nueva. El link vence en %d minutos.
                      </p>
                      <p style="text-align:center;margin:0 0 22px;">
                        <a href="%s" style="display:inline-block;background:#102e59;color:#d8bd7a;border:1px solid #c5a45d;
                           border-radius:6px;padding:12px 24px;font-weight:bold;text-decoration:none;">Restablecer contraseña</a>
                      </p>
                      <p style="margin:0;font-size:12px;color:#697586;">
                        Si no fuiste vos, ignorá este mail: tu contraseña sigue siendo la misma.
                      </p>
                    </div>
                  </div>
                </div>
                """.formatted(nombreSeguro, minutosValidez, link);
    }
}