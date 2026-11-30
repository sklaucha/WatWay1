package com.example.demo.Model.Services.cotizacion;

import com.example.demo.Model.DTO.CotizacionDTO;
import com.example.demo.Model.Enums.TipoDolar;
import com.example.demo.Model.Excepciones.CotizacionNoDisponibleException;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.math.BigDecimal;

// Adapter (GoF) + Fabricación Pura (GRASP): traduce la respuesta de
// https://dolarapi.com a nuestro CotizacionDTO. Es la ÚNICA clase que conoce
// la URL y el formato de esa API.
@Component
public class DolarApiAdapter implements CotizacionProvider {

    private static final String URL_BASE = "https://dolarapi.com/v1/dolares/";

    private final RestClient restClient;

    public DolarApiAdapter() {
        // Si la API tarda más de 5 segundos, cortamos: no queremos colgar al usuario
        SimpleClientHttpRequestFactory fabrica = new SimpleClientHttpRequestFactory();
        fabrica.setConnectTimeout(5000);
        fabrica.setReadTimeout(5000);
        this.restClient = RestClient.builder()
                .baseUrl(URL_BASE)
                .requestFactory(fabrica)
                .build();
    }

    // Así responde DolarApi (solo los campos que usamos)
    record RespuestaDolarApi(BigDecimal compra, BigDecimal venta, String nombre, String fechaActualizacion) {}

    @Override
    public CotizacionDTO obtener(TipoDolar tipo) {
        RespuestaDolarApi respuesta;
        try {
            respuesta = restClient.get()
                    .uri(tipo.getRuta())
                    .retrieve()
                    .body(RespuestaDolarApi.class);
        } catch (RestClientException e) {
            throw new CotizacionNoDisponibleException("No se pudo consultar la cotización del dólar");
        }

        if (respuesta == null || respuesta.compra() == null || respuesta.venta() == null) {
            throw new CotizacionNoDisponibleException("La fuente de la cotización respondió vacía");
        }

        return CotizacionDTO.builder()
                .tipo(tipo.name())
                .nombre(tipo.getNombre())
                .compra(respuesta.compra())
                .venta(respuesta.venta())
                .fechaActualizacion(respuesta.fechaActualizacion())
                .fuente("DolarApi")
                .build();
    }
}
