package com.example.demo.Model.Services.cotizacion;

import com.example.demo.Model.DTO.CotizacionDTO;
import com.example.demo.Model.Enums.TipoDolar;

// Abstracción (DIP): el servicio depende de esta interfaz, no de DolarApi.
// Si mañana cambiamos de proveedor, se crea otra clase que la implemente
// y el resto del sistema no se entera (Variaciones Protegidas).
public interface CotizacionProvider {

    // Trae la cotización actual. Si la fuente falla, lanza CotizacionNoDisponibleException.
    CotizacionDTO obtener(TipoDolar tipo);
}
