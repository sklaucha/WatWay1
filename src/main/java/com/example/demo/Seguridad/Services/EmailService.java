package com.example.demo.Seguridad.Services;



public interface EmailService {
    void enviarLinkRecuperacion(String destinatario, String nombre, String link);
}
