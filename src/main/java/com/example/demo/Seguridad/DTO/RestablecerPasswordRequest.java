package com.example.demo.Seguridad.DTO;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class RestablecerPasswordRequest {

    @NotBlank(message = "Falta el código del link. Abrí de nuevo el link del mail.")
    @Size(max = 100, message = "El link no es válido")
    private String token;

    @NotBlank(message = "Ingresá la nueva contraseña")
    @Size(min = 6, max = 72, message = "La contraseña debe tener entre 6 y 72 caracteres")
    private String nueva;
}