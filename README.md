# PD7.- Implementar dos listados 
1.- listado uno:editoriales que ya cumplieron su pago  
2.- listado dos: lista de saldo para cumplir el saldo

# Explicacion (a Texto) 

Para agregar los nuevos listados de editoriales pagadas y con saldo pendiente, se aprovechó la estructura existente del sistema siguiendo la arquitectura MVC. Primero, se relacionaron las tablas de editoriales, reservaciones y pagos mediante consultas SQL que permitieron calcular el costo total, el monto pagado y el saldo pendiente de cada editorial. Después, se creó una clase para almacenar esta información resumida y un método en la capa de acceso a datos que genera dichos cálculos. En el controlador se implementaron dos métodos que clasifican las editoriales según su saldo pendiente: las que ya liquidaron todos sus pagos y las que aún presentan adeudos. Finalmente, se modificó la vista y el programa principal para mostrar ambos listados. Con esta implementación se añadieron nuevas funcionalidades sin modificar la base de datos ni duplicar código, reutilizando la misma lógica de cálculo para generar ambos reportes.

Pasos para la implementación de las listas 

1.-Agregación de la información de los pagos lo primero que se realizo fue relacionar la información de tres tablas existentes en nuestra base de datos: editorial, reservación y pago, no era suficiente consultar los pagos individualmente, sino que necesitamos agruparlos y realizar una sumatoria para determinar la situación de cada editorial, para realizar esta agregación utilizamos las siguientes funciones e instrucciones de SQL:
SUM: permite sumar los costos de las reservaciones y los abonos realizados.
GROUP BY: permite agrupar los registros correspondientes a una misma reservación y posteriormente a una misma editorial.
JOIN: permite relacionar las editoriales con sus reservaciones.
LEFT JOIN: permite incluir las reservaciones que todavía no tienen ningún pago registrado.  
COALESCE: permite considerar como cero el monto pagado cuando no existen abonos registrados.
CASE WHEN: permite calcular los saldos pendientes por reservación sin generar saldos negativos 

2.- Creación de una nueva clase en el modeloSe agregó la clase ResumenPagoEditorial.java, cuya finalidad es representar la información obtenida después de realizar las consultas a la base de datos. Esta clase contiene los siguientes atributos: AtributoDescripciónidEditorialIdentificador de la editorial.nombreNombre de la editorial.costoTotalCosto acumulado de sus reservaciones.totalPagadoSumatoria de los pagos realizados.saldoPendienteCantidad que todavía debe cubrir. No fue necesario crear una nueva tabla en la base de datos, debido a que existen registros existentes y los aprovechamos, y solo las llamamos.

3.- A datosDentro de la clase PagoDAO.java, agregamos un nuevo método denominado listarResumenPorEditorial(), obtener la información de las editoriales, calcular sus costos y pagos acumulados y convertir los resultados en una lista de objetos de tipo ResumenPagoEditorial. Para determinar el saldo pendiente de cada reservación se utiliza la siguiente operación: [ Saldo\ pendiente=Costo\ total-Total\ pagado] Posteriormente, se acumulan los saldos pendientes de todas las reservaciones pertenecientes a una misma editorial.

4. Modificación del controlador de pagos, agregamos dos métodos que permiten clasificar las editoriales, lista de editoriales que cumplieron su pago: 
•	El método listarEditorialesPagadas(), el cual obtiene el resumen de las editoriales y utiliza la función filter() de los Streams de Java para seleccionar únicamente aquellas cuyo saldo pendiente sea igual a cero.
•	El método listarSaldosPendientes(), que funciona de manera similar al anterior, pero selecciona aquellas editoriales cuyo saldo pendiente sea mayor que cero. Con esto conseguimos reutilizar una misma consulta a la base de datos para generar dos listados diferentes, evitando duplicar la lógica de cálculo. 

5. Dentro de la clase ConsolaVista.java, agregamos el método mostrarResumenEditoriales(), encargado de recibir las listas generadas por el controlador y presentar la información de manera organizada en la consola, este método es reutilizado para mostrar ambos listados, incluyendo el nombre de la editorial, su identificador, costo total, monto pagado y saldo pendiente. También muestra la cantidad de editoriales que pertenecen a cada lista y la sumatoria de los saldos pendientes.

6. El archivo Main.java para invocar los dos nuevos métodos del controlador y presentar sus resultados mediante la vista.

Conclusión de la modificación con esta implementación logramos ampliar las funcionalidades del sistema sin modificar la estructura original de la base de datos ni afectar las operaciones existentes. aplicamos conceptos: la encapsulación, la abstracción, la reutilización de código. Como resultado, el sistema permite identificar automáticamente qué editoriales han cumplido con sus obligaciones de pago y cuáles todavía tienen un saldo pendiente, facilitando el control administrativo y financiero de las reservaciones de stands de la FILEY. Los listados se calculan cada vez que son consultados, por lo que reflejan los pagos registrados en la base de datos en ese momento. 


# Requisitos
Requisitos Funcionales (RF)

RF-01. Gestión de Conexión a Base de Datos: El sistema debe establecer, comprobar y validar una conexión activa con la base de datos relacional (H2) mediante JDBC usando parámetros externalizados en db.properties y gestionados a través de ConexionBD y Configuracion.

RF-02. Gestión de Stands: El sistema debe permitir consultar, listar, registrar y actualizar stands y su estado (EstadoStand), reconstruyendo instancias de Stand desde la base de datos mediante StandDAO y StandController.

RF-03. Gestión de Editoriales: El sistema debe permitir consultar, listar, registrar y administrar editoriales en la base de datos y mapearlas a objetos Editorial mediante EditorialDAO y EditorialController.

RF-04. Gestión de Reservaciones, Costo Total y Fecha Límite: El sistema debe permitir crear y administrar reservaciones de stands asociadas a una editorial, contemplando el costo total de la reservación y una fecha límite de pago, validando reglas de negocio y conflictos de disponibilidad/asignación mediante ReservacionDAO, ReservacionController y ConflictoReservacionException.

RF-05. Gestión de Pagos Parciales (Abonos): El sistema debe permitir registrar pagos parciales (abonos) asociados a la reservación de una editorial, validando montos, saldo pendiente y fecha/plazo respecto a la fecha límite establecida, mediante el modelo de pago correspondiente, PagoDAO y PagoController.

RF-06. Consultas y Listados de Pagos: El sistema debe permitir consultar:El historial/lista de pagos realizados para una reservación de una editorial en específico.La lista de pagos realizados en un mes específico.

RF-07. Procesamiento y Lógica de Negocio en Controladores: El sistema debe delegar la lógica operativa, cálculos de saldo/plazos y validaciones a las clases del paquete controlador (StandController, EditorialController, ReservacionController, PagoController y NotificacionController), manteniendo las clases del paquete modelo enfocadas en los datos y el estado del dominio.

RF-08. Gestión de Notificaciones a Editoriales: El sistema debe contar con NotificacionController para procesar y emitir notificaciones o avisos vinculados a operaciones, reservaciones o pagos/vencimientos de las editoriales.

RF-09. Inicialización y Carga de Esquema SQL: El sistema debe ejecutar scripts SQL (schema.sql y datos.sql) mediante InicializadorBD para crear la estructura de tablas (incluyendo la tabla de pagos y los campos de costo total y fecha límite) y cargar los datos iniciales.

RF-10. Verificación en Main.java y Menú Interactivo en Consola: Al ejecutar Main.java, el sistema debe comprobar/demostrar que es posible la conexión a la base de datos, inicializar el esquema y presentar en ConsolaVista las operaciones disponibles para cada entidad del sistema (Stands, Editoriales, Reservaciones y Pagos), mostrando resultados y mensajes de error.

RF-11. Manejo de Excepciones del Dominio: El sistema debe controlar errores operativos, de validación, de duplicidad, de inexistencia, de conflicto o de reglas de pago mediante excepciones específicas en el paquete excepciones (FileyException, ValidacionException, RegistroDuplicadoException, RegistroNoEncontradoException, ConflictoReservacionException y las que apliquen a pagos), documentando dónde se lanzan y qué argumentos reciben sus constructores.

Requisitos No Funcionales (RNF)

RNF-01. Arquitectura en Capas (MVC / DAO / Excepciones): El código fuente debe mantenerse organizado en paquetes diferenciados (modelo, vista, controlador, bd y excepciones), separando presentación, lógica de negocio, acceso a datos y manejo de errores.

RNF-02. Desacoplamiento y Estrategia CRUD con Patrón DAO: El acceso a datos debe encapsularse en clases DAO (StandDAO, EditorialDAO, ReservacionDAO, PagoDAO) para aislar JDBC y SQL del resto de las capas, definiendo de forma clara la estrategia de división de operaciones CRUD para PAGOS y explicitando si hubo cambios en las entidades o relaciones existentes.

RNF-03. Lecturas JDBC en Todas las Entidades: El acceso a datos mediante JDBC debe soportar operaciones de lectura para las cuatro entidades principales (Stands, Editorial, Reservacion y PAGOS).

RNF-04. Estándar de Conectividad y Scripts SQL: La persistencia debe implementarse mediante JDBC sobre H2, con configuración desacoplada en db.properties y scripts SQL externos (schema.sql y datos.sql).

RNF-05. Externalización de Configuración y Credenciales: Los parámetros de conexión y configuración no deben ir fijos dentro de la lógica de negocio, sino externalizados en db.properties y leídos mediante Configuracion / ConexionBD.

RNF-06. Integridad de Recursos de Base de Datos: El sistema debe cerrar adecuadamente conexiones, sentencias y resultados (Connection, PreparedStatement, ResultSet) tras las operaciones JDBC para evitar fugas de recursos o bloqueos.

RNF-07. Documentación Técnica, Diagramas y Entrega en Repositorio: El repositorio vinculado en GitHub debe contar con URL accesible y documentación completa en README.md y docs/ que incluya:Explicación de la implementación y el uso de MVC + BD (CRUD).Estrategia de división CRUD para PAGOS y análisis de cambios en entidades/relaciones.Detalle de excepciones del paquete excepciones (ubicación de lanzamiento y argumentos).Diagrama de clases (diagrama_clases.dot / diagrama_clases.png) mostrando la separación de conexiones y operaciones en BD e incluyendo PAGOS.Diagrama Entidad-Relación (diagrama_er.dot / diagrama_er.png) con Stands, Editorial, Reservacion y PAGOS.

RNF-08. Compatibilidad de Entorno y Gestión de Dependencias: El proyecto debe gestionarse con Apache Maven (pom.xml) para resolver dependencias y compilar/ejecutar de forma reproducible en Visual Studio Code.RNF-09. Coherencia de Tipos de Datos entre SQL y Java: El esquema relacional en schema.sql debe emplear tipos de datos compatibles con los tipos en Java (incluyendo montos/costos y fechas para el control de plazos y pagos mensuales) para evitar pérdidas de precisión o errores de mapeo.

# Diagrama de clases 
<img width="4247" height="1270" alt="diagrama_clases" src="https://github.com/user-attachments/assets/0d380289-5fb8-4aff-abad-e0ffc7c91157" />


# Diagrama Relacion-Entidad
<img width="1352" height="426" alt="diagrama_er" src="https://github.com/user-attachments/assets/562ef031-25f7-4ac3-aa6b-0068f0e3fdd5" />



