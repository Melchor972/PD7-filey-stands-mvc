package bd;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import modelo.Reservacion;

/** CAPA DE BD: CRUD de la tabla reservacion. Solo SQL; lo unico que lanza es SQLException. */
public class ReservacionDAO {
    private static final String SELECT =
            "SELECT id_reservacion, id_stand, id_editorial, fecha_reservacion, "
          + "vigencia_reserva, costo_total, fecha_limite_pago FROM reservacion";

    // ---- READ ----
    public List<Reservacion> listarTodos() throws SQLException {
        List<Reservacion> lista = new ArrayList<>();
        try (Connection con = ConexionBD.getConexion();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery(SELECT + " ORDER BY id_reservacion")) {
            while (rs.next()) {
                lista.add(construir(rs));
            }
        }
        return lista;
    }

    /** Devuelve null si no existe. */
    public Reservacion obtenerPorId(int idReservacion) throws SQLException {
        try (Connection con = ConexionBD.getConexion();
             PreparedStatement ps = con.prepareStatement(SELECT + " WHERE id_reservacion = ?")) {
            ps.setInt(1, idReservacion);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? construir(rs) : null;
            }
        }
    }

    /** Cuantas reservaciones tiene un stand (para validar borrados). */
    public int contarPorStand(String idStand) throws SQLException {
        return contar("SELECT COUNT(*) FROM reservacion WHERE id_stand = ?", idStand);
    }

    /** Cuantas reservaciones tiene una editorial (para validar borrados). */
    public int contarPorEditorial(String idEditorial) throws SQLException {
        return contar("SELECT COUNT(*) FROM reservacion WHERE id_editorial = ?", idEditorial);
    }

    private int contar(String sql, String id) throws SQLException {
        try (Connection con = ConexionBD.getConexion();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    // ---- CREATE ----
    public void insertar(Reservacion r) throws SQLException {
        String sql = "INSERT INTO reservacion (id_reservacion, id_stand, id_editorial, "
                   + "fecha_reservacion, vigencia_reserva, costo_total, fecha_limite_pago) "
                   + "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection con = ConexionBD.getConexion();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, r.getIdReservacion());
            ps.setString(2, r.getIdStand());
            ps.setString(3, r.getIdEditorial());
            ps.setDate(4, Date.valueOf(r.getFechaReservacion()));
            asignarFecha(ps, 5, r.getVigenciaReserva());
            ps.setDouble(6, r.getCostoTotal());
            ps.setDate(7, Date.valueOf(r.getFechaLimitePago()));
            ps.executeUpdate();
        }
    }

    // ---- UPDATE (solo vigencia y fecha limite de pago; stand, editorial y costo no cambian) ----
    public void actualizar(Reservacion r) throws SQLException {
        String sql = "UPDATE reservacion SET vigencia_reserva = ?, fecha_limite_pago = ? "
                   + "WHERE id_reservacion = ?";
        try (Connection con = ConexionBD.getConexion();
             PreparedStatement ps = con.prepareStatement(sql)) {
            asignarFecha(ps, 1, r.getVigenciaReserva());
            ps.setDate(2, Date.valueOf(r.getFechaLimitePago()));
            ps.setInt(3, r.getIdReservacion());
            ps.executeUpdate();
        }
    }

    // ---- DELETE ----
    public void eliminar(int idReservacion) throws SQLException {
        try (Connection con = ConexionBD.getConexion();
             PreparedStatement ps = con.prepareStatement("DELETE FROM reservacion WHERE id_reservacion = ?")) {
            ps.setInt(1, idReservacion);
            ps.executeUpdate();
        }
    }

    private void asignarFecha(PreparedStatement ps, int posicion, LocalDate fecha) throws SQLException {
        if (fecha == null) {
            ps.setNull(posicion, Types.DATE);
        } else {
            ps.setDate(posicion, Date.valueOf(fecha));
        }
    }

    private Reservacion construir(ResultSet rs) throws SQLException {
        Date vigencia = rs.getDate("vigencia_reserva");   // puede ser NULL
        return new Reservacion(
                rs.getInt("id_reservacion"),
                rs.getString("id_stand"),
                rs.getString("id_editorial"),
                rs.getDate("fecha_reservacion").toLocalDate(),
                vigencia == null ? null : vigencia.toLocalDate(),
                rs.getDouble("costo_total"),
                rs.getDate("fecha_limite_pago").toLocalDate());
    }
}
