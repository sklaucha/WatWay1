package com.example.demo.Model.Excepciones;

// La API externa no respondió y no hay ninguna cotización guardada para mostrar -> 503
public class CotizacionNoDisponibleException extends RuntimeException {
    public CotizacionNoDisponibleException(String message) {
        super(message);
    }
}
