package bd;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import modelo.Pago;
import modelo.ResumenPagoEditorial;

/** CAPA DE BD: CRUD de la tabla pago + sus consultas propias. Solo SQL; lanza SQLException. */
public class PagoDAO {
    private static final String SELECT =
            "SELECT id_pago, id_reservacion, fecha_pago, monto FROM pago";

    // ---- READ ----
    public List<Pago> listarTodos() throws SQLException {
        List<Pago> lista = new ArrayList<>();
        try (Connection con = ConexionBD.getConexion();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery(SELECT + " ORDER BY id_pago")) {
            while (rs.next()) {
                lista.add(construir(rs));
            }
        }
        return lista;
    }

    /** Totales por editorial, sin duplicar el costo de reservaciones con varios abonos. */
    public List<ResumenPagoEditorial> listarResumenPorEditorial() throws SQLException {
        String sql = "SELECT e.id_editorial, e.nombre, SUM(r.costo_total) AS costo, "
                + "SUM(COALESCE(p.pagado, 0)) AS pagado, "
                + "SUM(CASE WHEN r.costo_total - COALESCE(p.pagado, 0) > 0.005 "
                + "THEN r.costo_total - COALESCE(p.pagado, 0) ELSE 0 END) AS saldo "
                + "FROM editorial e JOIN reservacion r ON e.id_editorial = r.id_editorial "
                + "LEFT JOIN (SELECT id_reservacion, SUM(monto) AS pagado FROM pago "
                + "GROUP BY id_reservacion) p ON r.id_reservacion = p.id_reservacion "
                + "GROUP BY e.id_editorial, e.nombre ORDER BY e.id_editorial";
        List<ResumenPagoEditorial> lista = new ArrayList<>();
        try (Connection con = ConexionBD.getConexion();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                lista.add(new ResumenPagoEditorial(rs.getString("id_editorial"), rs.getString("nombre"),
                        rs.getDouble("costo"), rs.getDouble("pagado"), rs.getDouble("saldo")));
            }
        }
        return lista;
    }

    /** Devuelve null si no existe. */
    public Pago obtenerPorId(int idPago) throws SQLException {
        try (Connection con = ConexionBD.getConexion();
             PreparedStatement ps = con.prepareStatement(SELECT + " WHERE id_pago = ?")) {
            ps.setInt(1, idPago);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? construir(rs) : null;
            }
        }
    }

    /** Pagos de una reservacion (consulta propia de la tabla pago). */
    public List<Pago> listarPorReservacion(int idReservacion) throws SQLException {
        List<Pago> lista = new ArrayList<>();
        try (Connection con = ConexionBD.getConexion();
             PreparedStatement ps = con.prepareStatement(
                     SELECT + " WHERE id_reservacion = ? ORDER BY fecha_pago, id_pago")) {
            ps.setInt(1, idReservacion);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(construir(rs));
                }
            }
        }
        return lista;
    }

    /** Pagos realizados en un mes: desde el dia 1 (incluido) hasta el dia 1 del mes siguiente (excluido). */
    public List<Pago> listarPorMes(int anio, int mes) throws SQLException {
        LocalDate inicio = LocalDate.of(anio, mes, 1);
        LocalDate fin = inicio.plusMonths(1);
        List<Pago> lista = new ArrayList<>();
        try (Connection con = ConexionBD.getConexion();
             PreparedStatement ps = con.prepareStatement(
                     SELECT + " WHERE fecha_pago >= ? AND fecha_pago < ? ORDER BY fecha_pago, id_pago")) {
            ps.setDate(1, Date.valueOf(inicio));
            ps.setDate(2, Date.valueOf(fin));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(construir(rs));
                }
            }
        }
        return lista;
    }

    /** Suma de los abonos de una reservacion (0 si no tiene). */
    public double totalPagado(int idReservacion) throws SQLException {
        try (Connection con = ConexionBD.getConexion();
             PreparedStatement ps = con.prepareStatement(
                     "SELECT COALESCE(SUM(monto), 0) FROM pago WHERE id_reservacion = ?")) {
            ps.setInt(1, idReservacion);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getDouble(1);
            }
        }
    }

    public int contarPorReservacion(int idReservacion) throws SQLException {
        try (Connection con = ConexionBD.getConexion();
             PreparedStatement ps = con.prepareStatement(
                     "SELECT COUNT(*) FROM pago WHERE id_reservacion = ?")) {
            ps.setInt(1, idReservacion);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    // ---- CREATE ----
    public void insertar(Pago p) throws SQLException {
        String sql = "INSERT INTO pago (id_pago, id_reservacion, fecha_pago, monto) VALUES (?, ?, ?, ?)";
        try (Connection con = ConexionBD.getConexion();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, p.getIdPago());
            ps.setInt(2, p.getIdReservacion());
            ps.setDate(3, Date.valueOf(p.getFechaPago()));
            ps.setDouble(4, p.getMonto());
            ps.executeUpdate();
        }
    }

    // ---- UPDATE (fecha y monto; la reservacion de un pago no cambia) ----
    public void actualizar(Pago p) throws SQLException {
        String sql = "UPDATE pago SET fecha_pago = ?, monto = ? WHERE id_pago = ?";
        try (Connection con = ConexionBD.getConexion();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(p.getFechaPago()));
            ps.setDouble(2, p.getMonto());
            ps.setInt(3, p.getIdPago());
            ps.executeUpdate();
        }
    }

    // ---- DELETE ----
    public void eliminar(int idPago) throws SQLException {
        try (Connection con = ConexionBD.getConexion();
             PreparedStatement ps = con.prepareStatement("DELETE FROM pago WHERE id_pago = ?")) {
            ps.setInt(1, idPago);
            ps.executeUpdate();
        }
    }

    private Pago construir(ResultSet rs) throws SQLException {
        return new Pago(
                rs.getInt("id_pago"),
                rs.getInt("id_reservacion"),
                rs.getDate("fecha_pago").toLocalDate(),
                rs.getDouble("monto"));
    }
}
