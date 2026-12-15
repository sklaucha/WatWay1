package com.example.demo.Seguridad.DTO;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;


@Data
@NoArgsConstructor
@AllArgsConstructor
public class OlvidePasswordRequest {

    @NotBlank(message = "Ingresá tu email")
    @Email(message = "Ingresá un email válido")
    @Size(max = 100, message = "El email no puede superar los 100 caracteres")
    private String email;
}