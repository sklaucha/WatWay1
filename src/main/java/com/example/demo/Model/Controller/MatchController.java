package com.example.demo.Model.Controller;

import com.example.demo.Model.DTO.UsuarioMatchDTO;
import com.example.demo.Model.Services.MatchService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/match")
@RequiredArgsConstructor
public class MatchController {

    private final MatchService matchService;

    @GetMapping("/candidato")
    public ResponseEntity<?> getCandidato() {
        UsuarioMatchDTO candidato = matchService.getCandidato();
        if (candidato == null) {
            return ResponseEntity.ok("No hay más candidatos disponibles.");
        }
        return ResponseEntity.ok(candidato);
    }

    @PostMapping("/like/{usuarioId}")
    public ResponseEntity<String> like(@PathVariable Long usuarioId) {
        return ResponseEntity.ok(matchService.like(usuarioId));
    }

    @PostMapping("/dislike/{usuarioId}")
    public ResponseEntity<String> dislike(@PathVariable Long usuarioId) {
        return ResponseEntity.ok(matchService.dislike(usuarioId));
    }

    @GetMapping("/matches")
    public ResponseEntity<List<UsuarioMatchDTO>> getMatches() {
        return ResponseEntity.ok(matchService.getMatches());
    }

    // Matches que se formaron cuando el otro dio like y que yo todavía no vi
    @GetMapping("/nuevos")
    public ResponseEntity<List<UsuarioMatchDTO>> getMatchesNuevos() {
        return ResponseEntity.ok(matchService.getMatchesNuevos());
    }

    // Ya vi el aviso del match con este usuario: no se vuelve a mostrar
    @PostMapping("/nuevos/{usuarioId}/visto")
    public ResponseEntity<Void> marcarMatchVisto(@PathVariable Long usuarioId) {
        matchService.marcarMatchVisto(usuarioId);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{usuarioId}")
    public ResponseEntity<String> eliminarMatch(@PathVariable Long usuarioId) {
        return ResponseEntity.ok(matchService.eliminarMatch(usuarioId));
    }
}