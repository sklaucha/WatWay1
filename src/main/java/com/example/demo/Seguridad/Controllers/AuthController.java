    package com.example.demo.Seguridad.Controllers;
    import com.example.demo.Seguridad.DTO.OlvidePasswordRequest;
    import com.example.demo.Seguridad.DTO.RestablecerPasswordRequest;
    import com.example.demo.Seguridad.Services.PasswordResetService;
    import java.util.Map;
    import com.example.demo.Seguridad.DTO.AuthResponse;
    import com.example.demo.Seguridad.DTO.BajaCuentaRequest;
    import com.example.demo.Seguridad.DTO.RefreshTokenRequest;
    import com.example.demo.Seguridad.Services.AuthService;
    import com.example.demo.Seguridad.Services.JwtService;
    import com.example.demo.Seguridad.Services.TokenBlacklistService;
    import com.example.demo.Seguridad.Entities.CredentialsEntity;
    import com.example.demo.Model.DTO.LoginRequestDTO;
    import com.example.demo.Model.DTO.RegisterRequestDTO;
    import com.example.demo.Model.Services.UsuarioService;
    import jakarta.validation.Valid;
    import lombok.RequiredArgsConstructor;
    import org.springframework.http.ResponseEntity;
    import org.springframework.web.bind.annotation.*;

    @RestController
    @RequestMapping("/auth")
    @RequiredArgsConstructor
    public class AuthController {

        private final AuthService authService;
        private final JwtService jwtService;
        private final TokenBlacklistService tokenBlacklistService;
        private final UsuarioService usuarioService;
        private final PasswordResetService passwordResetService;

        @PostMapping("/login")
        public ResponseEntity<AuthResponse> login(@RequestBody LoginRequestDTO request) {
            return ResponseEntity.ok(authService.login(request));
        }

        @PostMapping("/register")
        public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequestDTO request) {
            return ResponseEntity.ok(authService.register(request));
        }

        @PostMapping("/refresh")
        public ResponseEntity<AuthResponse> refresh(@RequestBody RefreshTokenRequest request) {
            String token = request.getRefreshToken();
            if (token == null || token.isBlank())
                return ResponseEntity.status(401).build();

            // Si el refresh token ya se cerró con logout/baja, no sirve más
            if (tokenBlacklistService.isBlacklisted(token))
                return ResponseEntity.status(401).build();

            // Acá solo se acepta un refresh token, no uno de acceso
            if (jwtService.isAccessToken(token))
                return ResponseEntity.status(401).build();

            String email = jwtService.extractUsername(request.getRefreshToken());
            CredentialsEntity credentials = (CredentialsEntity) authService.loadUserByUsername(email);

            if (!jwtService.isTokenValid(request.getRefreshToken(), credentials))
                return ResponseEntity.status(401).build();

            return ResponseEntity.ok(new AuthResponse(
                    jwtService.generateToken(credentials),
                    jwtService.generateRefreshToken(credentials)
            ));
        }
        @PostMapping("/olvide-password")
        public ResponseEntity<Map<String, String>> olvidePassword(@Valid @RequestBody OlvidePasswordRequest request) {
            passwordResetService.solicitar(request.getEmail());
            return ResponseEntity.ok(Map.of("mensaje",
                    "Si el email está registrado, te enviamos un link para restablecer la contraseña."));
        }

        // Paso 2: desde el link del mail, el usuario elige la contraseña nueva
        @PostMapping("/restablecer-password")
        public ResponseEntity<Map<String, String>> restablecerPassword(@Valid @RequestBody RestablecerPasswordRequest request) {
            passwordResetService.restablecer(request.getToken(), request.getNueva());
            return ResponseEntity.ok(Map.of("mensaje", "Contraseña actualizada. Ya podés iniciar sesión."));
        }
        @PostMapping("/logout")
        public ResponseEntity<String> logout(@RequestHeader("Authorization") String authHeader,
                                             @RequestBody RefreshTokenRequest request) {
            if (authHeader != null && authHeader.startsWith("Bearer ")) {
                tokenBlacklistService.blacklist(authHeader.substring(7));
            }
            if (request.getRefreshToken() != null) {
                tokenBlacklistService.blacklist(request.getRefreshToken());
            }
            return ResponseEntity.ok("Sesión cerrada correctamente.");
        }

        @DeleteMapping("/baja")
        public ResponseEntity<String> eliminarCuenta(@RequestHeader("Authorization") String authHeader,
                                                     @RequestBody BajaCuentaRequest request) {
            // Primero se verifica la contraseña y se da de baja.
            // Recién después se invalidan los tokens: si la contraseña está mal, la sesión sigue.
            usuarioService.eliminarCuenta(request.getPassword());

            if (authHeader != null && authHeader.startsWith("Bearer ")) {
                tokenBlacklistService.blacklist(authHeader.substring(7));
            }
            if (request.getRefreshToken() != null) {
                tokenBlacklistService.blacklist(request.getRefreshToken());
            }
            return ResponseEntity.ok("Cuenta eliminada correctamente.");
        }
    }