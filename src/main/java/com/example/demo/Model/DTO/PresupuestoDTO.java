package com.example.demo.Model.DTO;

import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.Map;

// Lo que viaja entre el front y el back. Los montos son en dólares.
// Las validaciones de los valores del Map se aplican a cada límite.
@Data
@NoArgsConstructor
@AllArgsConstructor
public class PresupuestoDTO {

    @NotNull(message = "Faltan los límites del presupuesto")
    @Size(max = 10, message = "Demasiadas categorías")
    private Map<String,
            @NotNull(message = "Cada límite tiene que tener un valor")
            @DecimalMin(value = "0", message = "Un límite no puede ser negativo")
            @DecimalMax(value = "10000000", message = "Un límite es demasiado alto")
            @Digits(integer = 8, fraction = 2, message = "Los límites pueden tener hasta 2 decimales")
            BigDecimal> limites;

    @NotNull(message = "Falta la meta de ahorro")
    @DecimalMin(value = "0", message = "La meta de ahorro no puede ser negativa")
    @DecimalMax(value = "10000000", message = "La meta de ahorro es demasiado alta")
    @Digits(integer = 8, fraction = 2, message = "La meta puede tener hasta 2 decimales")
    private BigDecimal metaAhorro;

    // false = el usuario todavía no lo personalizó y está viendo los valores de base
    private boolean personalizado;
}
