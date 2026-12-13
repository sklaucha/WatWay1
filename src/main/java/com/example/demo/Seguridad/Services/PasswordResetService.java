package com.example.demo.Seguridad.Services;

import com.example.demo.Model.Entities.UsuarioEntity;
import com.example.demo.Model.Repository.UsuarioRepository;
import com.example.demo.Seguridad.Entities.CredentialsEntity;
import com.example.demo.Seguridad.Entities.PasswordResetTokenEntity;
import com.example.demo.Seguridad.Repositories.CredentialsRepository;
import com.example.demo.Seguridad.Repositories.PasswordResetTokenRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;

// "Olvidé mi contraseña":
// 1) solicitar(): genera un token al azar, guarda su hash y manda el link por mail.
// 2) restablecer(): con el token del link, cambia la contraseña.
@Slf4j
@Service
@RequiredArgsConstructor
public class PasswordResetService {

    private static final String LINK_INVALIDO =
            "El link para restablecer la contraseña no es válido o ya venció. Pedí uno nuevo.";
    private static final SecureRandom RANDOM = new SecureRandom();

    private final CredentialsRepository credentialsRepository;
    private final UsuarioRepository usuarioRepository;
    private final PasswordResetTokenRepository tokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmailService emailService;

    @Value("${app.frontend-url:http://localhost:4200}")
    private String frontendUrl;

    @Value("${app.reset-password.minutos:30}")
    private long minutosValidez;

    @Transactional
    public void solicitar(String emailIngresado) {
        // Igual que en el login: se ignoran los espacios que se cuelan al copiar y pegar
        String email = emailIngresado == null ? "" : emailIngresado.trim();

        Optional<CredentialsEntity> encontrado = credentialsRepository.findByEmail(email);
        // Email inexistente o cuenta dada de baja: no se hace nada, pero el
        // controller responde lo mismo que si existiera (no se revela nada).
        if (encontrado.isEmpty() || !encontrado.get().isEnabled()) {
            log.info("Pedido de recuperación para un email sin cuenta activa");
            return;
        }
        CredentialsEntity credentials = encontrado.get();

        // Solo sirve el último link pedido
        tokenRepository.borrarDeCredencial(credentials);

        String token = generarToken();
        tokenRepository.save(PasswordResetTokenEntity.builder()
                .tokenHash(sha256(token))
                .credentials(credentials)
                .expiracion(LocalDateTime.now().plusMinutes(minutosValidez))
                .build());

        String link = frontendUrl + "/restablecer-password?token=" + token;
        UsuarioEntity usuario = credentials.getUsuario();
        String nombre = usuario != null ? usuario.getNombre() : "";
        emailService.enviarLinkRecuperacion(credentials.getEmail(), nombre, link);
    }

    @Transactional
    public void restablecer(String token, String nuevaPassword) {
        LocalDateTime ahora = LocalDateTime.now();
        PasswordResetTokenEntity pedido = tokenRepository.findByTokenHash(sha256(token == null ? "" : token.trim()))
                .filter(t -> !t.isUsado() && t.getExpiracion().isAfter(ahora))
                .orElseThrow(() -> new IllegalArgumentException(LINK_INVALIDO));

        CredentialsEntity credentials = pedido.getCredentials();
        // Si la cuenta se dio de baja después de pedir el link, ya no se puede usar
        if (!credentials.isEnabled())
            throw new IllegalArgumentException(LINK_INVALIDO);

        // Igual que en cambiarPassword: la contraseña está en credentials y en usuario,
        // se guardan las dos con el mismo hash BCrypt
        String hash = passwordEncoder.encode(nuevaPassword);
        credentials.setPassword(hash);
        credentialsRepository.save(credentials);

        UsuarioEntity usuario = credentials.getUsuario();
        if (usuario != null) {
            usuario.setPassword(hash);
            usuarioRepository.save(usuario);
        }

        pedido.setUsado(true);
        tokenRepository.save(pedido);
    }

    // Cada una hora borra los links vencidos o ya usados, así la tabla no crece sin fin
    @Scheduled(fixedRate = 60 * 60 * 1000)
    @Transactional
    public void limpiarVencidos() {
        tokenRepository.borrarVencidosOUsados(LocalDateTime.now());
    }

    private String generarToken() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String sha256(String valor) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(valor.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 no disponible", e);
        }
    }
}