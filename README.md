# Sistema de punto de venta, control de inventario y presencia digital para la cafetería Eluney.

<div align="center" style="width: 80%; max-width: 800px; margin: 0 auto 2rem auto; border-radius: 12px; overflow: hidden; box-shadow: 0 8px 24px rgba(0, 0, 0, 0.15);">
  <img
    src="https://github.com/user-attachments/assets/e0b1a933-9931-409a-9db3-410c408ffb13" 
    alt="Portada del proyecto ELUNEY"
    style="width: 80%; height: auto; display: block; object-fit: cover;"
  />
</div>

## Descripción
ELUNEY es un ecosistema digital compuesto por una aplicación de escritorio (JavaFX + SQLite) para la gestión operativa del negocio y una página web informativa (carta digital) para los clientes. El sistema integra autenticación con roles, control de inventario en tiempo real, punto de venta, auditoría de movimientos, respaldos automáticos y un módulo de inteligencia artificial predictiva (Prophet) para proyectar demanda y stock crítico y una capa de Text-to-SQL que permite consultar la base de datos en lenguaje natural.

El objetivo es resolver la falta de control de inventario y la pérdida de ventas por desabastecimiento o sobrestock, entregando al dueño visibilidad analítica del negocio.

# Problema y solución
Problema	Solución
Falta de control de stock (quiebres y sobrestock)	Inventario con trazabilidad completa y alertas de stock crítico
Ventas registradas sin orden ni respaldo	Módulo POS con descuento automático de stock y anulación controlada
Sin visibilidad del negocio	Dashboard con estadísticas, ranking de productos y predicción con IA
Personal sin separación de funciones	RBAC con roles Administrador y Vendedor
Riesgo de pérdida de datos	Respaldos automáticos diarios con restauración < 2 horas
Consultas a la BD requieren conocimiento técnico	Capa Text-to-SQL: consultas en lenguaje natural traducidas a SQL


# Stack tecnológico
Capa	Tecnología
Aplicación de escritorio	Java 17 + JavaFX
Base de datos	SQLite
Arquitectura	MVC + N-tier (Service / Repository)
Seguridad	BCrypt (hash de contraseñas) + RBAC
IA predictiva	Python + Prophet (integración vía script)
Consultas en lenguaje natural	Text-to-SQL (LLM)
Gestión	Scrum (Trello, dailys, registro de impedimentos)

# Funcionalidades principales
Autenticación y roles (RBAC): login con RUT y contraseña cifrada, separación Administrador / Vendedor, sesiones con cierre por inactividad.

Gestión de productos y platillos: CRUD completo, recetas con ingredientes, cálculo automático de costo de producción, borrado lógico cuando hay historial de ventas.

Inventario: entradas de mercadería, ajustes manuales con motivo obligatorio, mermas, alertas de stock crítico y log de auditoría por cada movimiento.

Punto de venta: registro de ventas con validación de stock en tiempo real, descuento automático de productos e ingredientes, anulación con reversa de inventario.

Estadísticas e IA: ingresos, utilidad neta, ranking de productos y vendedores, análisis de riesgo de stock y predicción de demanda con Prophet.

Auditoría: registro de cada acción sensible (usuario, fecha, módulo, detalle).

Respaldo automático: copias diarias de la base de datos.

Consultas en lenguaje natural (Text-to-SQL): el administrador puede preguntar en español sobre ventas, stock o productos y el sistema traduce la consulta a SQL para ejecutarla sobre la base de datos.

# Arquitectura
<div align="center" style="width: 70%; max-width: 400px; margin: 1rem auto;">
  <img
    src="https://github.com/user-attachments/assets/6a91889d-799e-40bd-9151-e4706165e682"
    alt="Diagrama de arquitectura"
    style="width: 70%; height: auto; display: block; border-radius: 8px;"
  />
</div>





Separación estricta de responsabilidades entre capa de negocio y acceso a datos.

Validaciones implementadas en dos capas (UI y Service) según matriz de validaciones.

Transaccionalidad en ventas: todo o nada.

Integración con IA mediante exportación de dataset (CSV/JSON) con estructura ds / y requerida por Prophet, con modo de respaldo local si falla la API externa.
