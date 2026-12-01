package controlador;

import bd.EditorialDAO;
import bd.PagoDAO;
import bd.ReservacionDAO;
import bd.StandDAO;
import excepciones.ConflictoReservacionException;
import excepciones.FileyException;
import excepciones.RegistroDuplicadoException;
import excepciones.RegistroNoEncontradoException;
import excepciones.ValidacionException;
import java.sql.SQLException;
import java.util.List;
import modelo.EstadoStand;
import modelo.Reservacion;
import modelo.Stand;

/**
 * CONTROLADOR de reservaciones. Coordina varias tablas: reservacion, stand,
 * editorial y pago.
 */
public class ReservacionController {
    private final ReservacionDAO reservacionDAO = new ReservacionDAO();
    private final StandDAO standDAO = new StandDAO();
    private final EditorialDAO editorialDAO = new EditorialDAO();
    private final PagoDAO pagoDAO = new PagoDAO();

    // ---- READ ----
    public List<Reservacion> listar() throws SQLException {
        return reservacionDAO.listarTodos();
    }

    // ---- CREATE ----
    /**
     * Solo se puede reservar un stand DISPONIBLE; al reservar, el stand pasa a RESERVADO.
     * El costo total de la reservacion es el precio del stand.
     */
    public void crear(Reservacion r) throws SQLException, FileyException {
        validar(r);
        if (reservacionDAO.obtenerPorId(r.getIdReservacion()) != null) {
            throw new RegistroDuplicadoException("reservacion", r.getIdReservacion());
        }
        Stand stand = standDAO.obtenerPorId(r.getIdStand());
        if (stand == null) {
            throw new RegistroNoEncontradoException("stand", r.getIdStand());
        }
        if (editorialDAO.obtenerPorId(r.getIdEditorial()) == null) {
            throw new RegistroNoEncontradoException("editorial", r.getIdEditorial());
        }
        if (stand.getEstado() != EstadoStand.DISPONIBLE) {
            throw new ConflictoReservacionException("El stand " + stand.getIdStand()
                    + " no esta disponible (estado actual: " + stand.getEstado() + ")");
        }
        if (stand.getPrecio() <= 0) {
            throw new ValidacionException("El stand " + stand.getIdStand() + " no tiene precio asignado");
        }
        r.setCostoTotal(stand.getPrecio());
        reservacionDAO.insertar(r);
        stand.setEstado(EstadoStand.RESERVADO);
        standDAO.actualizar(stand);
    }

    // ---- UPDATE (vigencia y fecha limite de pago) ----
    public void actualizar(Reservacion r) throws SQLException, FileyException {
        validar(r);
        if (reservacionDAO.obtenerPorId(r.getIdReservacion()) == null) {
            throw new RegistroNoEncontradoException("reservacion", r.getIdReservacion());
        }
        reservacionDAO.actualizar(r);
    }

    // ---- DELETE ----
    /** Si tiene pagos no se borra; si no, el stand se libera (vuelve a DISPONIBLE). */
    public void eliminar(int idReservacion) throws SQLException, FileyException {
        Reservacion r = reservacionDAO.obtenerPorId(idReservacion);
        if (r == null) {
            throw new RegistroNoEncontradoException("reservacion", idReservacion);
        }
        if (pagoDAO.contarPorReservacion(idReservacion) > 0) {
            throw new ConflictoReservacionException("No se puede borrar la reservacion " + idReservacion
                    + ": tiene pagos registrados");
        }
        reservacionDAO.eliminar(idReservacion);
        Stand stand = standDAO.obtenerPorId(r.getIdStand());
        if (stand != null && stand.getEstado() != EstadoStand.BLOQUEADO) {
            stand.setEstado(EstadoStand.DISPONIBLE);
            standDAO.actualizar(stand);
        }
    }

    // ---- reglas internas ----
    private void validar(Reservacion r) throws ValidacionException {
        if (r.getIdReservacion() <= 0) {
            throw new ValidacionException("El id de la reservacion debe ser mayor a 0");
        }
        if (r.getIdStand() == null || r.getIdStand().isBlank()
                || r.getIdEditorial() == null || r.getIdEditorial().isBlank()) {
            throw new ValidacionException("La reservacion necesita un stand y una editorial");
        }
        if (r.getFechaReservacion() == null) {
            throw new ValidacionException("La fecha de reservacion es obligatoria");
        }
        if (r.getVigenciaReserva() != null && r.getVigenciaReserva().isBefore(r.getFechaReservacion())) {
            throw new ValidacionException("La vigencia no puede ser anterior a la fecha de reservacion");
        }
        if (r.getFechaLimitePago() == null) {
            throw new ValidacionException("La fecha limite de pago es obligatoria");
        }
        if (r.getFechaLimitePago().isBefore(r.getFechaReservacion())) {
            throw new ValidacionException("La fecha limite de pago no puede ser anterior a la fecha de reservacion");
        }
    }
}
