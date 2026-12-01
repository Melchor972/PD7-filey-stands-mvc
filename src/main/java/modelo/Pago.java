package modelo;

import java.time.LocalDate;

/**
 * MODELO: un pago parcial (abono) asociado a UNA reservacion.
 * La editorial se obtiene a traves de la reservacion.
 */
public class Pago {
    private int idPago;
    private int idReservacion;
    private LocalDate fechaPago;
    private double monto;

    public Pago(int idPago, int idReservacion, LocalDate fechaPago, double monto) {
        this.idPago = idPago;
        this.idReservacion = idReservacion;
        this.fechaPago = fechaPago;
        this.monto = monto;
    }

    public int getIdPago() { return idPago; }
    public int getIdReservacion() { return idReservacion; }
    public LocalDate getFechaPago() { return fechaPago; }
    public double getMonto() { return monto; }
}
