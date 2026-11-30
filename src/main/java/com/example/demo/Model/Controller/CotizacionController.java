package com.example.demo.Model.Controller;

import com.example.demo.Model.DTO.CotizacionDTO;
import com.example.demo.Model.Enums.TipoDolar;
import com.example.demo.Model.Services.cotizacion.CotizacionService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/cotizacion")
@RequiredArgsConstructor
public class CotizacionController {

    private final CotizacionService cotizacionService;

    // GET /cotizacion/BLUE (también OFICIAL o BOLSA, en mayúsculas o minúsculas).
    // Un tipo inválido responde 400.
    @GetMapping("/{tipo}")
    public ResponseEntity<CotizacionDTO> obtener(@PathVariable String tipo) {
        return ResponseEntity.ok(cotizacionService.obtener(TipoDolar.desde(tipo)));
    }
}
