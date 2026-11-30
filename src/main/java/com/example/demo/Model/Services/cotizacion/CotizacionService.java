package com.example.demo.Model.Services.cotizacion;

import com.example.demo.Model.DTO.CotizacionDTO;
import com.example.demo.Model.Enums.TipoDolar;
import com.example.demo.Model.Excepciones.CotizacionNoDisponibleException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

// Pide la cotización al proveedor y la guarda unos minutos en memoria (caché),
// así no consultamos la API externa cada vez que alguien abre Finanzas.
@Service
@RequiredArgsConstructor
public class CotizacionService {

    private static final Duration VIGENCIA = Duration.ofMinutes(10);

    // Recibe la interfaz: no sabe que por detrás está DolarApi (DIP)
    private final CotizacionProvider proveedor;

    private record Guardada(CotizacionDTO cotizacion, Instant cuando) {}

    // ConcurrentHashMap: varios usuarios pueden pedir la cotización al mismo tiempo
    private final Map<TipoDolar, Guardada> cache = new ConcurrentHashMap<>();

    public CotizacionDTO obtener(TipoDolar tipo) {
        Guardada guardada = cache.get(tipo);
        if (guardada != null && guardada.cuando().plus(VIGENCIA).isAfter(Instant.now())) {
            return guardada.cotizacion();
        }

        try {
            CotizacionDTO nueva = proveedor.obtener(tipo);
            cache.put(tipo, new Guardada(nueva, Instant.now()));
            return nueva;
        } catch (CotizacionNoDisponibleException e) {
            // Si la API se cayó pero tenemos una cotización anterior, mostramos esa
            // (trae su fechaActualizacion, así el usuario ve de cuándo es).
            if (guardada != null) {
                return guardada.cotizacion();
            }
            throw e;
        }
    }
}
