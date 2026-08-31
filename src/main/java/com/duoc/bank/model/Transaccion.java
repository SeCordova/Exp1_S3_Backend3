package com.duoc.bank.model;

/**
 * Registro de transaccion diaria leido desde transacciones.csv.
 * El flag anomalia marca montos <= 0 (se persisten igual para el reporte).
 */
public class Transaccion {

    private Long id;
    private String fecha; // normalizada a yyyy-MM-dd
    private Double monto;
    private String tipo;
    private boolean anomalia;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getFecha() {
        return fecha;
    }

    public void setFecha(String fecha) {
        this.fecha = fecha;
    }

    public Double getMonto() {
        return monto;
    }

    public void setMonto(Double monto) {
        this.monto = monto;
    }

    public String getTipo() {
        return tipo;
    }

    public void setTipo(String tipo) {
        this.tipo = tipo;
    }

    public boolean isAnomalia() {
        return anomalia;
    }

    public void setAnomalia(boolean anomalia) {
        this.anomalia = anomalia;
    }

    @Override
    public String toString() {
        return "Transaccion{id=" + id + ", fecha=" + fecha + ", monto=" + monto
                + ", tipo=" + tipo + ", anomalia=" + anomalia + "}";
    }
}
