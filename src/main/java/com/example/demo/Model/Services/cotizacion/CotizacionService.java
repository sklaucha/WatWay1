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

    // Cuánto dura una cotización buscada con éxito
    private static final Duration VIGENCIA = Duration.ofMinutes(10);
    // Si la API falló, no la volvemos a consultar hasta que pase este tiempo
    // (así, si DolarApi está caída, los usuarios no esperan el timeout en cada visita)
    private static final Duration ESPERA_TRAS_FALLO = Duration.ofMinutes(1);

    // Recibe la interfaz: no sabe que por detrás está DolarApi (DIP)
    private final CotizacionProvider proveedor;

    // cotizacion puede ser null si nunca pudimos obtenerla
    private record Guardada(CotizacionDTO cotizacion, Instant venceEn) {}

    // ConcurrentHashMap: varios usuarios pueden pedir la cotización al mismo tiempo
    private final Map<TipoDolar, Guardada> cache = new ConcurrentHashMap<>();
    // Un "candado" por tipo de dólar: si 50 personas piden el Blue con la caché vencida,
    // solo una consulta a DolarApi y las demás esperan y usan ese resultado
    private final Map<TipoDolar, Object> candados = new ConcurrentHashMap<>();

    public CotizacionDTO obtener(TipoDolar tipo) {
        Guardada guardada = cache.get(tipo);
        if (vigente(guardada)) {
            return devolver(guardada);
        }

        synchronized (candados.computeIfAbsent(tipo, t -> new Object())) {
            // Otro hilo pudo haberla actualizado mientras esperábamos el candado
            guardada = cache.get(tipo);
            if (vigente(guardada)) {
                return devolver(guardada);
            }

            try {
                CotizacionDTO nueva = proveedor.obtener(tipo);
                cache.put(tipo, new Guardada(nueva, Instant.now().plus(VIGENCIA)));
                return nueva;
            } catch (CotizacionNoDisponibleException e) {
                // Recordamos el fallo un rato. Si teníamos una cotización anterior la
                // seguimos mostrando (trae su fecha, así el usuario sabe de cuándo es).
                CotizacionDTO anterior = guardada != null ? guardada.cotizacion() : null;
                cache.put(tipo, new Guardada(anterior, Instant.now().plus(ESPERA_TRAS_FALLO)));
                if (anterior != null) {
                    return anterior;
                }
                throw e;
            }
        }
    }

    private boolean vigente(Guardada guardada) {
        return guardada != null && guardada.venceEn().isAfter(Instant.now());
    }

    private CotizacionDTO devolver(Guardada guardada) {
        if (guardada.cotizacion() == null) {
            throw new CotizacionNoDisponibleException("La cotización no está disponible en este momento");
        }
        return guardada.cotizacion();
    }
}
