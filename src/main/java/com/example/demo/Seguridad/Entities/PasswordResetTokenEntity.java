package com.example.demo.Seguridad.Entities;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
@Entity
@Table(name = "password_reset_token")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PasswordResetTokenEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "token_hash", nullable = false, unique = true, length = 64)
    private String tokenHash;

    // De quién es el pedido
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "credential_id", nullable = false)
    private CredentialsEntity credentials;

    // Después de esta fecha el link ya no sirve
    @Column(nullable = false)
    private LocalDateTime expiracion;

    // Un link sirve una sola vez
    @Column(nullable = false)
    @Builder.Default
    private boolean usado = false;
}