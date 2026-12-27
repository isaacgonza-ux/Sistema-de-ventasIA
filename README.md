# Sistema de punto de venta, control de inventario y presencia digital para la cafetería Eluney.

## Descripción
ELUNEY es un ecosistema digital compuesto por una aplicación de escritorio (JavaFX + SQLite) para la gestión operativa del negocio y una página web informativa (carta digital) para los clientes. El sistema integra autenticación con roles, control de inventario en tiempo real, punto de venta, auditoría de movimientos, respaldos automáticos y un módulo de inteligencia artificial predictiva (Prophet) para proyectar demanda y stock crítico.

El objetivo es resolver la falta de control de inventario y la pérdida de ventas por desabastecimiento o sobrestock, entregando al dueño visibilidad analítica del negocio.

# Problema y solución
Problema	Solución
Falta de control de stock (quiebres y sobrestock)	Inventario con trazabilidad completa y alertas de stock crítico
Ventas registradas sin orden ni respaldo	Módulo POS con descuento automático de stock y anulación controlada
Sin visibilidad del negocio	Dashboard con estadísticas, ranking de productos y predicción con IA
Personal sin separación de funciones	RBAC con roles Administrador y Vendedor
Riesgo de pérdida de datos	Respaldos automáticos diarios con restauración < 2 horas
Baja presencia digital	Página web Mobile-First con carta digital y contacto.

# Stack tecnológico
Capa	Tecnología
Aplicación de escritorio	Java 17 + JavaFX
Base de datos	SQLite
Arquitectura	MVC + N-tier (Service / Repository)
Seguridad	BCrypt (hash de contraseñas) + RBAC
IA predictiva	Python + Prophet (integración vía script)
Página web	Arquitectura basada en componentes, diseño Mobile-First
Gestión	Scrum (Trello, dailys, registro de impedimentos)

# Funcionalidades principales
Autenticación y roles (RBAC): login con RUT y contraseña cifrada, separación Administrador / Vendedor, sesiones con cierre por inactividad.

Gestión de productos y platillos: CRUD completo, recetas con ingredientes, cálculo automático de costo de producción, borrado lógico cuando hay historial de ventas.

Inventario: entradas de mercadería, ajustes manuales con motivo obligatorio, mermas, alertas de stock crítico y log de auditoría por cada movimiento.

Punto de venta: registro de ventas con validación de stock en tiempo real, descuento automático de productos e ingredientes, anulación con reversa de inventario.

Estadísticas e IA: ingresos, utilidad neta, ranking de productos y vendedores, análisis de riesgo de stock y predicción de demanda con Prophet.

Auditoría: registro de cada acción sensible (usuario, fecha, módulo, detalle).

Respaldo automático: copias diarias de la base de datos.

Página web: carta digital siempre actualizada, diseño 100% responsivo, enlaces a redes sociales y formulario de contacto con notificación al administrador.

# Arquitectura
text
AppVentasInventario
├── MVC (JavaFX)          → Vista / Controlador / Modelo
└── N-tier                → Service (negocio) + Repository (acceso a datos)



Separación estricta de responsabilidades entre capa de negocio y acceso a datos.

Validaciones implementadas en dos capas (UI y Service) según matriz de validaciones.

Transaccionalidad en ventas: todo o nada.

Integración con IA mediante exportación de dataset (CSV/JSON) con estructura ds / y requerida por Prophet, con modo de respaldo local si falla la API externa.
