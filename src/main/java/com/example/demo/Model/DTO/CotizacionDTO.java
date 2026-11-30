package com.example.demo.Model.DTO;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

// Lo que el back le devuelve al front. Es NUESTRO formato: no depende de
// cómo responda la API externa (eso lo resuelve el adaptador).
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CotizacionDTO {
    private String tipo;               // OFICIAL, BLUE, BOLSA
    private String nombre;             // "Blue", "MEP"...
    private BigDecimal compra;         // pesos que te dan por 1 dólar
    private BigDecimal venta;          // pesos que pagás por 1 dólar
    private String fechaActualizacion; // la fecha que informa la fuente
    private String fuente;             // "DolarApi"
}
