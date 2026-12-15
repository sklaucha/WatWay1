package com.example.demo.Model.Entities;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

// El presupuesto mensual que arma cada usuario: un límite por categoría de gasto
// y una meta de ahorro. Hay uno solo por usuario (unique en usuario_id).
@Entity
@Table(name = "presupuesto")
@Getter
@Setter
@NoArgsConstructor
public class PresupuestoEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(optional = false)
    @JoinColumn(name = "usuario_id", nullable = false, unique = true)
    private UsuarioEntity usuario;

    @Column(name = "meta_ahorro", nullable = false, precision = 12, scale = 2)
    private BigDecimal metaAhorro;

    // Tabla aparte "presupuesto_limite": (presupuesto_id, categoria, limite)
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "presupuesto_limite", joinColumns = @JoinColumn(name = "presupuesto_id"))
    @MapKeyColumn(name = "categoria", length = 30)
    @Column(name = "limite", nullable = false, precision = 12, scale = 2)
    private Map<String, BigDecimal> limites = new HashMap<>();

    public PresupuestoEntity(UsuarioEntity usuario) {
        this.usuario = usuario;
    }

    // EXPERTO (GRASP): el presupuesto sabe actualizarse a sí mismo
    public void reemplazar(Map<String, BigDecimal> nuevosLimites, BigDecimal nuevaMeta) {
        this.limites.clear();
        this.limites.putAll(nuevosLimites);
        this.metaAhorro = nuevaMeta;
    }
}
