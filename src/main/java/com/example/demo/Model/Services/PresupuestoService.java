package com.example.demo.Model.Services;

import com.example.demo.Model.DTO.PresupuestoDTO;
import com.example.demo.Model.Entities.PresupuestoEntity;
import com.example.demo.Model.Entities.UsuarioEntity;
import com.example.demo.Model.Excepciones.UsuarioNotFoundException;
import com.example.demo.Model.Repository.PresupuestoRepository;
import com.example.demo.Model.Repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class PresupuestoService {

    // Categorías de gasto que se pueden presupuestar (las mismas del front)
    public static final Set<String> CATEGORIAS = Set.of("CASA", "COMIDA", "TRANSPORTE", "SALIDAS", "OTROS");

    // Valores de base: los ve quien todavía no armó su presupuesto
    private static final Map<String, BigDecimal> LIMITES_BASE = new LinkedHashMap<>();
    static {
        LIMITES_BASE.put("CASA", new BigDecimal("600"));
        LIMITES_BASE.put("COMIDA", new BigDecimal("300"));
        LIMITES_BASE.put("TRANSPORTE", new BigDecimal("460"));
        LIMITES_BASE.put("SALIDAS", new BigDecimal("150"));
    }
    private static final BigDecimal META_BASE = new BigDecimal("2500");

    private final PresupuestoRepository presupuestoRepository;
    private final UsuarioRepository usuarioRepository;
    private final UsuarioActualProvider usuarioActual;

    // GET: el del usuario, o los valores de base si nunca lo guardó
    @Transactional(readOnly = true)
    public PresupuestoDTO obtener() {
        Long id = usuarioActual.getUsuario().getId();
        return presupuestoRepository.findByUsuario_Id(id)
                .map(this::toDTO)
                .orElseGet(() -> new PresupuestoDTO(new LinkedHashMap<>(LIMITES_BASE), META_BASE, false));
    }

    // PUT: crea o reemplaza el presupuesto del usuario.
    // Bloqueo pesimista sobre el usuario: si llegan dos guardados a la vez (doble click),
    // se ejecutan de a uno y no se crean dos presupuestos.
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public PresupuestoDTO guardar(PresupuestoDTO dto) {
        Map<String, BigDecimal> limites = normalizar(dto.getLimites());

        UsuarioEntity usuario = usuarioRepository.bloquear(usuarioActual.getUsuario().getId())
                .orElseThrow(() -> new UsuarioNotFoundException("Usuario no encontrado"));

        PresupuestoEntity presupuesto = presupuestoRepository.findByUsuario_Id(usuario.getId())
                .orElseGet(() -> new PresupuestoEntity(usuario));
        presupuesto.reemplazar(limites, dto.getMetaAhorro());

        return toDTO(presupuestoRepository.save(presupuesto));
    }

    // "casa " -> "CASA". Una categoría que no existe -> IllegalArgumentException (400)
    private Map<String, BigDecimal> normalizar(Map<String, BigDecimal> entrada) {
        Map<String, BigDecimal> resultado = new LinkedHashMap<>();
        entrada.forEach((categoria, limite) -> {
            String clave = categoria == null ? "" : categoria.trim().toUpperCase();
            if (!CATEGORIAS.contains(clave)) {
                throw new IllegalArgumentException("Categoría de presupuesto inválida: " + categoria);
            }
            resultado.put(clave, limite);
        });
        return resultado;
    }

    private PresupuestoDTO toDTO(PresupuestoEntity p) {
        return new PresupuestoDTO(new LinkedHashMap<>(p.getLimites()), p.getMetaAhorro(), true);
    }
}
