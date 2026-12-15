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

    // Acepta "blue", "Blue" o "BLUE". Si no existe, IllegalArgumentException -> 400
    public static TipoDolar desde(String texto) {
        for (TipoDolar t : values()) {
            if (t.name().equalsIgnoreCase(texto)) {
                return t;
            }
        }
        throw new IllegalArgumentException("Tipo de dólar inválido. Usá OFICIAL, BLUE o BOLSA");
    }
}
