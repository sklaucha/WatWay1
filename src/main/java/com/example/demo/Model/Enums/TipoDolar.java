package com.example.demo.Model.Enums;

// Tipos de dólar que ofrecemos. Cada uno sabe cómo se llama en la API externa
// y qué nombre mostrarle al usuario.
public enum TipoDolar {
    OFICIAL("oficial", "Oficial"),
    BLUE("blue", "Blue"),
    BOLSA("bolsa", "MEP");

    private final String ruta;
    private final String nombre;

    TipoDolar(String ruta, String nombre) {
        this.ruta = ruta;
        this.nombre = nombre;
    }

    public String getRuta() {
        return ruta;
    }

    public String getNombre() {
        return nombre;
    }
}
