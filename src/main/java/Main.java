import bd.InicializadorBD;
import controlador.EditorialController;
import controlador.NotificacionController;
import controlador.PagoController;
import controlador.ReservacionController;
import controlador.StandController;
import excepciones.FileyException;
import java.sql.SQLException;
import java.time.LocalDate;
import modelo.Configuracion;
import modelo.Editorial;
import modelo.EstadoStand;
import modelo.Pago;
import modelo.Reservacion;
import modelo.Stand;
import vista.ConsolaVista;

/**
 * Punto de entrada. Solo "arma" las piezas MVC: no tiene logica de negocio,
 * no escribe SQL y no imprime directamente (eso lo hace la Vista).
 */
public class Main {

    /** Una operacion de la demo; puede lanzar errores logicos o tecnicos. */
    private interface Operacion {
        void ejecutar() throws SQLException, FileyException;
    }

    public static void main(String[] args) {
        ConsolaVista vista = new ConsolaVista();
        vista.mostrarTitulo("SISTEMA ADMINISTRATIVO FILEY (MVC + JDBC + CRUD + PAGOS)");

        try {
            // 1. Capa de BD: preparar (si es BD en memoria) y probar la conexion
            InicializadorBD.inicializar();
            vista.mostrarConexionExitosa(InicializadorBD.probarConexion());

            LocalDate hoy = LocalDate.now();
            Configuracion config = new Configuracion(
                    500.0,              // costo por metro cuadrado
                    hoy.plusDays(2),    // fecha limite por defecto para cubrir el costo
                    0.50,               // porcentaje minimo para pasar de reserva a ocupado
                    hoy.plusDays(5),    // fecha de pronto pago
                    0.10);              // descuento por pronto pago

            // 2. Controladores (uno por entidad)
            StandController standController = new StandController();
            EditorialController editorialController = new EditorialController();
            ReservacionController reservacionController = new ReservacionController();
            PagoController pagoController = new PagoController(config);

            // 3. READ: listas iniciales de las cuatro tablas
            vista.mostrarTitulo("LISTAS INICIALES (READ)");
            vista.mostrarStands(standController.listar());
            vista.mostrarEditoriales(editorialController.listar());
            vista.mostrarReservaciones(reservacionController.listar());
            vista.mostrarPagos("PAGOS", pagoController.listar());

            // 4. CREATE / UPDATE / DELETE + errores logicos
            demostrarCrud(vista, config, standController, editorialController, reservacionController);
            demostrarPagos(vista, pagoController, reservacionController);

            // 5. Listas finales (deben quedar igual que al inicio)
            vista.mostrarTitulo("LISTAS DESPUES DE LAS OPERACIONES");
            vista.mostrarStands(standController.listar());
            vista.mostrarEditoriales(editorialController.listar());
            vista.mostrarReservaciones(reservacionController.listar());
            vista.mostrarPagos("PAGOS", pagoController.listar());

            vista.mostrarResumenEditoriales("EDITORIALES QUE CUMPLIERON SU PAGO",
                    pagoController.listarEditorialesPagadas());
            vista.mostrarResumenEditoriales("SALDOS PENDIENTES POR EDITORIAL",
                    pagoController.listarSaldosPendientes());

            // 6. Notificaciones, con datos leidos de la BD
            NotificacionController notificaciones = new NotificacionController(
                    standController, editorialController, reservacionController, pagoController);
            vista.mostrarAvisos("VENCIMIENTO DE RESERVAS", notificaciones.verificarVencimientoReservas());
            vista.mostrarAvisos("PRONTO PAGO", notificaciones.verificarProntoPago(config));
            vista.mostrarAvisos("FECHA LIMITE DE COSTO (SALDOS PENDIENTES)",
                    notificaciones.verificarFechaLimiteCosto());

        } catch (SQLException | FileyException e) {
            vista.mostrarError("Fallo la ejecucion del sistema", e);
        }
    }

    private static void demostrarCrud(ConsolaVista vista, Configuracion config,
                                      StandController stands, EditorialController editoriales,
                                      ReservacionController reservaciones) {
        LocalDate hoy = LocalDate.now();
        vista.mostrarTitulo("CRUD DE EDITORIALES, STANDS Y RESERVACIONES");

        // ---- Editorial ----
        probar(vista, "CREATE editorial E-004", () ->
                editoriales.crear(new Editorial("E-004", "Ediciones del Sureste", "info@sureste.com")));
        probar(vista, "CREATE editorial E-004 otra vez (id duplicado)", () ->
                editoriales.crear(new Editorial("E-004", "Repetida", "x@x.com")));
        probar(vista, "CREATE editorial con correo invalido", () ->
                editoriales.crear(new Editorial("E-005", "Sin correo valido", "correo-malo")));
        probar(vista, "UPDATE editorial E-004 (nuevo correo)", () ->
                editoriales.actualizar(new Editorial("E-004", "Ediciones del Sureste", "ventas@sureste.com")));
        probar(vista, "UPDATE editorial E-999 (no existe)", () ->
                editoriales.actualizar(new Editorial("E-999", "Fantasma", "f@f.com")));

        // ---- Stand ----
        Stand nuevo = new Stand("S-06", "3x3", 9.0, 0, EstadoStand.DISPONIBLE);
        nuevo.setPrecio(stands.calcularPrecio(nuevo, config));
        probar(vista, "CREATE stand S-06", () -> stands.crear(nuevo));
        probar(vista, "CREATE stand con metros negativos", () ->
                stands.crear(new Stand("S-07", "3x3", -4.0, 0, EstadoStand.DISPONIBLE)));
        probar(vista, "UPDATE estado del stand S-04: BLOQUEADO -> DISPONIBLE", () ->
                stands.cambiarEstado("S-04", EstadoStand.DISPONIBLE));
        probar(vista, "UPDATE estado del stand S-04: vuelve a BLOQUEADO", () ->
                stands.cambiarEstado("S-04", EstadoStand.BLOQUEADO));

        // ---- Reservacion (el costo total sale del precio del stand) ----
        probar(vista, "CREATE reservacion 4: stand S-06 para E-004", () ->
                reservaciones.crear(new Reservacion(4, "S-06", "E-004", hoy, hoy.plusDays(7), hoy.plusDays(30))));
        probar(vista, "CREATE reservacion 5 sobre S-06 (ya reservado: conflicto)", () ->
                reservaciones.crear(new Reservacion(5, "S-06", "E-001", hoy, hoy.plusDays(7), hoy.plusDays(30))));
        probar(vista, "CREATE reservacion 6 sobre S-04 (bloqueado: conflicto)", () ->
                reservaciones.crear(new Reservacion(6, "S-04", "E-001", hoy, hoy.plusDays(7), hoy.plusDays(30))));
        probar(vista, "CREATE reservacion 1 (id duplicado)", () ->
                reservaciones.crear(new Reservacion(1, "S-03", "E-001", hoy, hoy.plusDays(7), hoy.plusDays(30))));
        probar(vista, "UPDATE reservacion 4 (nueva fecha limite de pago)", () ->
                reservaciones.actualizar(new Reservacion(4, "S-06", "E-004", hoy, hoy.plusDays(7), hoy.plusDays(40))));
        probar(vista, "UPDATE reservacion 99 (no existe)", () ->
                reservaciones.actualizar(new Reservacion(99, "S-06", "E-004", hoy, hoy.plusDays(7), hoy.plusDays(40))));

        // ---- DELETE (se limpia lo creado y se prueban los conflictos) ----
        probar(vista, "DELETE editorial E-004 (tiene reservaciones: conflicto)", () ->
                editoriales.eliminar("E-004"));
        probar(vista, "DELETE stand S-06 (tiene reservaciones: conflicto)", () ->
                stands.eliminar("S-06"));
        probar(vista, "DELETE reservacion 4 (libera el stand)", () -> reservaciones.eliminar(4));
        probar(vista, "DELETE reservacion 4 otra vez (no existe)", () -> reservaciones.eliminar(4));
        probar(vista, "DELETE stand S-06", () -> stands.eliminar("S-06"));
        probar(vista, "DELETE editorial E-004", () -> editoriales.eliminar("E-004"));
        vista.mostrarMensaje("");
    }

    private static void demostrarPagos(ConsolaVista vista, PagoController pagos,
                                       ReservacionController reservaciones) throws SQLException {
        LocalDate hoy = LocalDate.now();
        vista.mostrarTitulo("PAGOS (ABONOS A RESERVACIONES)");
        // Reservacion 1: stand S-01 de E-001, costo 4500, limite hoy+2, aun sin pagos

        // ---- CREATE ----
        probar(vista, "CREATE pago 4: reservacion 1, abono de 1000", () ->
                pagos.crear(new Pago(4, 1, hoy, 1000.0)));
        probar(vista, "CREATE pago 4 otra vez (id duplicado)", () ->
                pagos.crear(new Pago(4, 1, hoy, 500.0)));
        probar(vista, "CREATE pago con monto negativo", () ->
                pagos.crear(new Pago(5, 1, hoy, -50.0)));
        probar(vista, "CREATE pago a una reservacion que no existe (99)", () ->
                pagos.crear(new Pago(5, 99, hoy, 500.0)));
        probar(vista, "CREATE pago que excede el saldo pendiente", () ->
                pagos.crear(new Pago(5, 1, hoy, 99999.0)));
        probar(vista, "CREATE pago posterior a la fecha limite", () ->
                pagos.crear(new Pago(5, 1, hoy.plusDays(30), 100.0)));
        probar(vista, "CREATE pago 5: reservacion 1, abono de 1500 (llega al 55%: S-01 pasa a OCUPADO)", () ->
                pagos.crear(new Pago(5, 1, hoy, 1500.0)));
        vista.mostrarResumenPagos(1, 4500.0, pagos.totalPagado(1));

        // ---- UPDATE ----
        probar(vista, "UPDATE pago 4: monto de 1000 a 800", () ->
                pagos.actualizar(new Pago(4, 1, hoy, 800.0)));
        probar(vista, "UPDATE pago 99 (no existe)", () ->
                pagos.actualizar(new Pago(99, 1, hoy, 800.0)));

        // ---- READ: lista por mes y por reservacion de una editorial ----
        try {
            vista.mostrarPagos("PAGOS REALIZADOS EN " + hoy.getMonthValue() + "/" + hoy.getYear(),
                    pagos.listarPorMes(hoy.getYear(), hoy.getMonthValue()));
            vista.mostrarPagos("PAGOS DE LA RESERVACION 1 DE LA EDITORIAL E-001",
                    pagos.listarPorReservacion("E-001", 1));
        } catch (FileyException e) {
            vista.mostrarErrorLogico(e);
        }
        probar(vista, "READ pagos de la reservacion 1 pidiendo la editorial E-002 (no le pertenece)", () ->
                pagos.listarPorReservacion("E-002", 1));
        probar(vista, "READ pagos del mes 13 (mes invalido)", () ->
                pagos.listarPorMes(hoy.getYear(), 13));

        // ---- DELETE ----
        probar(vista, "DELETE reservacion 1 (tiene pagos: conflicto)", () -> reservaciones.eliminar(1));
        probar(vista, "DELETE pago 5 (S-01 vuelve a RESERVADO al bajar del 50%)", () -> pagos.eliminar(5));
        probar(vista, "DELETE pago 4", () -> pagos.eliminar(4));
        probar(vista, "DELETE pago 4 otra vez (no existe)", () -> pagos.eliminar(4));
        vista.mostrarMensaje("");
    }

    /** Ejecuta una operacion: si funciona dice OK; si falla, la Vista muestra el motivo. */
    private static void probar(ConsolaVista vista, String titulo, Operacion operacion) {
        vista.mostrarMensaje("-> " + titulo);
        try {
            operacion.ejecutar();
            vista.mostrarMensaje("   [OK]");
        } catch (FileyException e) {
            vista.mostrarErrorLogico(e);
        } catch (SQLException e) {
            vista.mostrarError("Error de base de datos", e);
        }
    }
}
