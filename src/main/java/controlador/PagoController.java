package controlador;

import bd.PagoDAO;
import bd.ReservacionDAO;
import bd.StandDAO;
import excepciones.FileyException;
import excepciones.PagoInvalidoException;
import excepciones.RegistroDuplicadoException;
import excepciones.RegistroNoEncontradoException;
import excepciones.ValidacionException;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import modelo.Configuracion;
import modelo.EstadoStand;
import modelo.Pago;
import modelo.ResumenPagoEditorial;
import modelo.Reservacion;
import modelo.Stand;

/**
 * CONTROLADOR de pagos: valida los abonos, aplica las reglas (saldo, fecha limite)
 * y mantiene sincronizado el estado del stand (RESERVADO <-> OCUPADO).
 */
public class PagoController {
    private static final double TOLERANCIA = 0.005;   // evita errores de redondeo en doubles

    private final PagoDAO pagoDAO = new PagoDAO();
    private final ReservacionDAO reservacionDAO = new ReservacionDAO();
    private final StandDAO standDAO = new StandDAO();
    private final Configuracion config;

    public PagoController(Configuracion config) {
        this.config = config;
    }

    // ---------------- READ ----------------
    public List<Pago> listar() throws SQLException {
        return pagoDAO.listarTodos();
    }

    /** Lista de pagos realizados en un mes especifico. */
    public List<Pago> listarPorMes(int anio, int mes) throws SQLException, ValidacionException {
        if (mes < 1 || mes > 12) {
            throw new ValidacionException("El mes debe estar entre 1 y 12");
        }
        if (anio < 2000 || anio > 2100) {
            throw new ValidacionException("El anio no es valido");
        }
        return pagoDAO.listarPorMes(anio, mes);
    }

    /** Lista de pagos de UNA reservacion de UNA editorial especifica. */
    public List<Pago> listarPorReservacion(String idEditorial, int idReservacion)
            throws SQLException, FileyException {
        Reservacion r = exigirReservacion(idReservacion);
        if (!r.getIdEditorial().equals(idEditorial)) {
            throw new RegistroNoEncontradoException(
                    "reservacion " + idReservacion + " de la editorial", idEditorial);
        }
        return pagoDAO.listarPorReservacion(idReservacion);
    }

    public double totalPagado(int idReservacion) throws SQLException {
        return pagoDAO.totalPagado(idReservacion);
    }

    /** Saldo pendiente = costo total de la reservacion - lo abonado. */
    public double saldo(int idReservacion) throws SQLException, RegistroNoEncontradoException {
        Reservacion r = exigirReservacion(idReservacion);
        return r.getCostoTotal() - pagoDAO.totalPagado(idReservacion);
    }

    /** Editoriales que liquidaron todas sus reservaciones (100%, no solo el minimo). */
    public List<ResumenPagoEditorial> listarEditorialesPagadas() throws SQLException {
        return pagoDAO.listarResumenPorEditorial().stream()
                .filter(r -> r.saldoPendiente() == 0).toList();
    }

    /** Editoriales con al menos una reservacion pendiente de liquidar. */
    public List<ResumenPagoEditorial> listarSaldosPendientes() throws SQLException {
        return pagoDAO.listarResumenPorEditorial().stream()
                .filter(r -> r.saldoPendiente() > 0).toList();
    }

    // ---------------- CREATE ----------------
    public void crear(Pago pago) throws SQLException, FileyException {
        validar(pago);
        if (pagoDAO.obtenerPorId(pago.getIdPago()) != null) {
            throw new RegistroDuplicadoException("pago", pago.getIdPago());
        }
        Reservacion r = exigirReservacion(pago.getIdReservacion());
        validarReglasDePago(r, pago, pagoDAO.totalPagado(r.getIdReservacion()));
        pagoDAO.insertar(pago);
        sincronizarEstadoStand(r);
    }

    // ---------------- UPDATE (fecha y monto) ----------------
    public void actualizar(Pago pago) throws SQLException, FileyException {
        validar(pago);
        Pago existente = pagoDAO.obtenerPorId(pago.getIdPago());
        if (existente == null) {
            throw new RegistroNoEncontradoException("pago", pago.getIdPago());
        }
        Reservacion r = exigirReservacion(existente.getIdReservacion());
        // el pago se evalua contra lo abonado SIN contar su propio monto anterior
        double pagadoSinEste = pagoDAO.totalPagado(r.getIdReservacion()) - existente.getMonto();
        Pago nuevo = new Pago(pago.getIdPago(), r.getIdReservacion(), pago.getFechaPago(), pago.getMonto());
        validarReglasDePago(r, nuevo, pagadoSinEste);
        pagoDAO.actualizar(nuevo);
        sincronizarEstadoStand(r);
    }

    // ---------------- DELETE ----------------
    public void eliminar(int idPago) throws SQLException, FileyException {
        Pago existente = pagoDAO.obtenerPorId(idPago);
        if (existente == null) {
            throw new RegistroNoEncontradoException("pago", idPago);
        }
        pagoDAO.eliminar(idPago);
        Reservacion r = reservacionDAO.obtenerPorId(existente.getIdReservacion());
        if (r != null) {
            sincronizarEstadoStand(r);
        }
    }

    // ---------------- reglas internas ----------------
    private Reservacion exigirReservacion(int idReservacion) throws SQLException, RegistroNoEncontradoException {
        Reservacion r = reservacionDAO.obtenerPorId(idReservacion);
        if (r == null) {
            throw new RegistroNoEncontradoException("reservacion", idReservacion);
        }
        return r;
    }

    private void validar(Pago p) throws ValidacionException {
        if (p.getIdPago() <= 0) {
            throw new ValidacionException("El id del pago debe ser mayor a 0");
        }
        if (p.getFechaPago() == null) {
            throw new ValidacionException("La fecha del pago es obligatoria");
        }
        if (p.getMonto() <= 0) {
            throw new ValidacionException("El monto del pago debe ser mayor a 0");
        }
    }

    /** Reglas: el pago no puede pasarse de la fecha limite ni exceder el saldo pendiente. */
    private void validarReglasDePago(Reservacion r, Pago pago, double yaPagado) throws PagoInvalidoException {
        LocalDate limite = r.getFechaLimitePago();
        if (pago.getFechaPago().isAfter(limite)) {
            throw new PagoInvalidoException("El pago es posterior a la fecha limite (" + limite
                    + ") de la reservacion " + r.getIdReservacion());
        }
        double saldo = r.getCostoTotal() - yaPagado;
        if (pago.getMonto() > saldo + TOLERANCIA) {
            throw new PagoInvalidoException(String.format(
                    "El monto %.2f excede el saldo pendiente %.2f de la reservacion %d",
                    pago.getMonto(), saldo, r.getIdReservacion()));
        }
    }

    /**
     * Regla del sistema: al cubrir el porcentaje minimo el stand pasa de RESERVADO a OCUPADO;
     * si por un cambio/borrado de pago baja del minimo, regresa a RESERVADO.
     */
    private void sincronizarEstadoStand(Reservacion r) throws SQLException {
        Stand stand = standDAO.obtenerPorId(r.getIdStand());
        if (stand == null || r.getCostoTotal() <= 0) {
            return;
        }
        double porcentaje = pagoDAO.totalPagado(r.getIdReservacion()) / r.getCostoTotal();
        boolean alcanzaMinimo = porcentaje + 1e-9 >= config.getPorcentajeMinimoOcupado();
        if (stand.getEstado() == EstadoStand.RESERVADO && alcanzaMinimo) {
            stand.setEstado(EstadoStand.OCUPADO);
            standDAO.actualizar(stand);
        } else if (stand.getEstado() == EstadoStand.OCUPADO && !alcanzaMinimo) {
            stand.setEstado(EstadoStand.RESERVADO);
            standDAO.actualizar(stand);
        }
    }
}
