package com.example.cotizapro;

public class Producto {

    private int id;
    private String nombre;
    private String descripcion;
    private String precio;
    private String medidas;
    private String porcentaje;
    private String precioVenta;

    public Producto(
            int id,
            String nombre,
            String descripcion,
            String precio,
            String medidas,
            String porcentaje,
            String precioVenta
    ) {
        this.id = id;
        this.nombre = nombre;
        this.descripcion = descripcion;
        this.precio = precio;
        this.medidas = medidas;
        this.porcentaje = porcentaje;
        this.precioVenta = precioVenta;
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
}