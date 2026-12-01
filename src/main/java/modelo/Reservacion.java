package modelo;

import java.time.LocalDate;

/**
 * MODELO: una reservacion une una Editorial con un Stand.
 * Guarda el costo total a cubrir y la fecha limite para cubrirlo; lo ya pagado
 * NO se guarda aqui: se calcula sumando los pagos de la tabla pago.
 */
public class Reservacion {
    private int idReservacion;
    private String idStand;
    private String idEditorial;
    private LocalDate fechaReservacion;
    private LocalDate vigenciaReserva;   // puede ser null (stand ya ocupado)
    private double costoTotal;           // lo calcula el controlador a partir del precio del stand
    private LocalDate fechaLimitePago;   // fecha limite para cubrir el costo total

    public Reservacion(int idReservacion, String idStand, String idEditorial,
                       LocalDate fechaReservacion, LocalDate vigenciaReserva,
                       double costoTotal, LocalDate fechaLimitePago) {
        this.idReservacion = idReservacion;
        this.idStand = idStand;
        this.idEditorial = idEditorial;
        this.fechaReservacion = fechaReservacion;
        this.vigenciaReserva = vigenciaReserva;
        this.costoTotal = costoTotal;
        this.fechaLimitePago = fechaLimitePago;
    }

    /** Para reservaciones nuevas: el costo total lo fija el controlador (precio del stand). */
    public Reservacion(int idReservacion, String idStand, String idEditorial,
                       LocalDate fechaReservacion, LocalDate vigenciaReserva,
                       LocalDate fechaLimitePago) {
        this(idReservacion, idStand, idEditorial, fechaReservacion, vigenciaReserva, 0.0, fechaLimitePago);
    }

    public int getIdReservacion() { return idReservacion; }
    public String getIdStand() { return idStand; }
    public String getIdEditorial() { return idEditorial; }
    public LocalDate getFechaReservacion() { return fechaReservacion; }
    public LocalDate getVigenciaReserva() { return vigenciaReserva; }
    public double getCostoTotal() { return costoTotal; }
    public LocalDate getFechaLimitePago() { return fechaLimitePago; }

    public void setCostoTotal(double costoTotal) { this.costoTotal = costoTotal; }
}
