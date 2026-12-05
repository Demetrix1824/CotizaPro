package com.example.cotizapro;

public class Producto {

    private int id;
    private String nombre;
    private String descripcion;
    private String precio;
    private String medidas;
    private String porcentaje;
    private String precioVenta;
    private String unidadMedida;

    // CONSTRUCTOR COMPLETO
    public Producto(
            int id,
            String nombre,
            String descripcion,
            String precio,
            String medidas,
            String porcentaje,
            String precioVenta,
            String unidadMedida
    ) {
        this.id = id;
        this.nombre = nombre;
        this.descripcion = descripcion;
        this.precio = precio;
        this.medidas = medidas;
        this.porcentaje = porcentaje;
        this.precioVenta = precioVenta;
        this.unidadMedida = unidadMedida;
    }

    // CONSTRUCTOR COMPATIBLE CON EL FORMATO ANTERIOR
    public Producto(
            int id,
            String nombre,
            String descripcion,
            String precio,
            String medidas,
            String porcentaje,
            String precioVenta
    ) {
        this(
                id,
                nombre,
                descripcion,
                precio,
                medidas,
                porcentaje,
                precioVenta,
                "pza"
        );
    }

    public int getId() {
        return id;
    }

    public String getNombre() {
        return nombre;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public String getPrecio() {
        return precio;
    }

    public String getMedidas() {
        return medidas;
    }

    public String getPorcentaje() {
        return porcentaje;
    }

    public String getPrecioVenta() {
        return precioVenta;
    }

    public String getUnidadMedida() {
        return unidadMedida;
    }
}