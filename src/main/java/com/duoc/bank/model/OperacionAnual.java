package com.duoc.bank.model;

/**
 * Operacion anual de una cuenta, leida desde cuentas_anuales.csv.
 */
public class OperacionAnual {

    private Long cuentaId;
    private String fecha; // normalizada a yyyy-MM-dd
    private String transaccion; // normalizada: deposito/retiro/compra/pago
    private Double monto;
    private String descripcion;

    public Long getCuentaId() {
        return cuentaId;
    }

    public void setCuentaId(Long cuentaId) {
        this.cuentaId = cuentaId;
    }

    public String getFecha() {
        return fecha;
    }

    public void setFecha(String fecha) {
        this.fecha = fecha;
    }

    public String getTransaccion() {
        return transaccion;
    }

    public void setTransaccion(String transaccion) {
        this.transaccion = transaccion;
    }

    public Double getMonto() {
        return monto;
    }

    public void setMonto(Double monto) {
        this.monto = monto;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    @Override
    public String toString() {
        return "OperacionAnual{cuentaId=" + cuentaId + ", fecha=" + fecha + ", transaccion="
                + transaccion + ", monto=" + monto + ", descripcion=" + descripcion + "}";
    }
}
