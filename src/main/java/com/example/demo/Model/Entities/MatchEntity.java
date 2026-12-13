package com.example.demo.Model.Entities;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "matches")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MatchEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "usuario_origen_id", nullable = false)
    private UsuarioEntity usuarioOrigen;

    @ManyToOne
    @JoinColumn(name = "usuario_destino_id", nullable = false)
    private UsuarioEntity usuarioDestino;

    @Column(nullable = false)
    private boolean liked;

    @Column(nullable = false)
    private boolean matched;

    // ¿El usuario ORIGEN ya vio el aviso "¡Tenés un match!"?
    // - false: el match se formó con el like del otro y este usuario todavía no se enteró.
    // - true: ya lo vio (o fue él quien dio el último like y lo vio en la respuesta).
    // - null: filas viejas, de antes de este campo; se toman como ya vistas.
    // Es Boolean (y no boolean) para que la columna nueva acepte null en las filas existentes.
    @Column(name = "avisado")
    private Boolean avisado;
}