package com.example.demo.Model.Controller;

import com.example.demo.Model.DTO.PresupuestoDTO;
import com.example.demo.Model.Services.PresupuestoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

// Presupuesto mensual del usuario logueado (cada uno ve y edita solo el suyo)
@RestController
@RequestMapping("/presupuesto")
@RequiredArgsConstructor
public class PresupuestoController {

    private final PresupuestoService presupuestoService;

    @GetMapping
    public ResponseEntity<PresupuestoDTO> obtener() {
        return ResponseEntity.ok(presupuestoService.obtener());
    }

    @PutMapping
    public ResponseEntity<PresupuestoDTO> guardar(@Valid @RequestBody PresupuestoDTO dto) {
        return ResponseEntity.ok(presupuestoService.guardar(dto));
    }
}
