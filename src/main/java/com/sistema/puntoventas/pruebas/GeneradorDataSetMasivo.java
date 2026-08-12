package com.sistema.puntoventas.pruebas;

import com.sistema.puntoventas.conexion.DatabaseConfig;
import com.sistema.puntoventas.conexion.DbManager;
import com.sistema.puntoventas.modelo.Role;
import com.sistema.puntoventas.modelo.TipoMovimiento;
import com.sistema.puntoventas.modelo.moduloProducto.TipoProducto;
import com.sistema.puntoventas.modelo.moduloProducto.UnidadMedida;
import com.sistema.puntoventas.util.PasswordHasher;
import net.datafaker.Faker;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;

public class GeneradorDataSetMasivo {

    private static final int TOTAL_DIRECTO = 200;
    private static final int TOTAL_INVENTARIO = 200;
    private static final int TOTAL_PLATILLOS = 100;
    private static final String URL = DatabaseConfig.getUrl();
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final Faker faker = new Faker(new Locale("es", "CL"));
    private final Random random = new Random();

    private static final String[] PREFIJOS_INGREDIENTES = {
        "Harina de", "Aceite de", "Extracto de", "Polvo de", "Crema de",
        "Salsa de", "Jugo de", "Mermelada de", "Pasta de", "Jarabe de",
        "Mantequilla de", "Leche de", "Queso de", "Miel de", "Azucar de",
        "Sal de", "Vinagre de", "Cafe de", "Chocolate de", "Vainilla de"
    };

    private static final String[] SUFIJOS_INGREDIENTES = {
        "Premium", "Granel", "Refinado", "Natural", "Integral",
        "Organico", "Artesanal", "Selecto", "Extra", "Superior",
        "Puro", "Fino", "Clasico", "Especial", "Tradicion"
    };

    private static final String[] INGREDIENTES_BASE = {
        "Trigo", "Maiz", "Arroz", "Avena", "Cebada",
        "Soja", "Almendra", "Coco", "Oliva", "Girasol",
        "Cacao", "Canela", "Nuez", "Avellana", "Pistacho",
        "Tomate", "Cebolla", "Ajo", "Pimiento", "Chile",
        "Limón", "Naranja", "Mango", "Fresa", "Durazno",
        "Manzana", "Pera", "Platano", "Uva", "Cereza",
        "Mora", "Frambuesa", "Arandano", "Kiwi", "Papaya",
        "Pollo", "Res", "Cerdo", "Pavo", "Salmón",
        "Atún", "Camarón", "Bacalao", "Merluza", "Tilapia"
    };

    private static final String[] PREFIJOS_PRODUCTOS = {
        "Galletas", "Barras", "Dulces", "Caramelos", "Chocolates",
        "Jugos", "Refrescos", "Agua", "Leche", "Yogurt",
        "Pan", "Tortas", "Pasteles", "Muffins", "Donas",
        "Helados", "Paletas", "Papas", "Snacks", "Frutos",
        "Ensaladas", "Sopas", "Salsas", "Conservas", "Encurtidos",
        "Cereales", "Granola", "Mix", "Semillas", "Frutos Secos"
    };

    private static final String[] SUFIJOS_PRODUCTOS = {
        "500ml", "1L", "250g", "500g", "1kg",
        "Pack x3", "Pack x6", "Pack x12", "Unidad", "Caja",
        "Bolsa", "Lata", "Botella", "Frasco", "Tubo",
        "Mini", "Mega", "Familiar", "Individual", "XL",
        "Clasico", "Light", "Zero", "Max", "Plus"
    };

    private static final String[] NOMBRES_PLATILLOS = {
        "Empanada", "Hamburguesa", "Pizza", "Ensalada", "Sandwich",
        "Wrap", "Taco", "Burrito", "Quesadilla", "Nachos",
        "Pasta", "Risotto", "Ramen", "Sopa", "Crema",
        "Pollo", "Carne", "Pescado", "Mariscos", "Cerdo",
        "Torta", "Brownie", "Muffin", "Panqueque", "Waffle",
        "Helado", "Mousse", "Flan", "Tiramisu", "Cheesecake",
        "Smoothie", "Batido", "Jugo", "Cafe", "Te",
        "Croissant", "Bagel", "Tostada", "Bruschetta", "Canape",
        "Ceviche", "Tiradito", "Causa", "Tiradito", "Anticucho",
        "Churrasco", "Lomo", "Costillar", "Pechuga", "Filete"
    };

    private static final String[] ADJETIVOS_PLATILLOS = {
        "Clasico", "Especial", "Supremo", "Deluxe", "Premium",
        "Rustico", "Artesanal", "Gourmet", "Casero", "Tradicional",
        "Crujiente", "Jugoso", "Doble", "Triple", "Mega",
        "Picante", "Suave", "Ahumado", "Asado", "Fresco",
        "de Pollo", "de Res", "de Cerdo", "de Queso", "de Mariscos",
        "con Salsa", "con Verduras", "con Papas", "con Arroz", "con Ensalada"
    };

    private static class ProductoSeed {
        int id;
        String nombre;
        double precioCompra;
        double precioVenta;
        TipoProducto tipo;
        UnidadMedida unidadMedida;
        int stock;
        double capacidadPaquete;
        double cantidadRestante;

        ProductoSeed(int id, String nombre, double precioCompra, double precioVenta,
                     TipoProducto tipo, UnidadMedida unidadMedida, int stock, double capacidadPaquete) {
            this.id = id;
            this.nombre = nombre;
            this.precioCompra = precioCompra;
            this.precioVenta = precioVenta;
            this.tipo = tipo;
            this.unidadMedida = unidadMedida;
            this.stock = stock;
            this.capacidadPaquete = capacidadPaquete;
            this.cantidadRestante = capacidadPaquete;
        }
    }

    public static void main(String[] args) {
        new GeneradorDataSetMasivo().generar();
    }

    public void generar() {
        long inicio = System.currentTimeMillis();
        DbManager dbManager = new DbManager();
        dbManager.crearTodasLasTablas();

        try (Connection conn = DriverManager.getConnection(URL)) {
            conn.setAutoCommit(false);
            ejecutar(conn, "PRAGMA foreign_keys = ON");

            limpiarTablas(conn);

            List<Integer> categorias = insertarCategorias(conn);
            List<Integer> usuarios = insertarUsuarios(conn);
            List<ProductoSeed> productosInventario = insertarProductosInventario(conn, categorias);
            List<ProductoSeed> productosDirectos = insertarProductosDirectos(conn, categorias);
            List<ProductoSeed> platillos = insertarPlatillos(conn, categorias);

            List<ProductoSeed> todosProductos = new ArrayList<>();
            todosProductos.addAll(productosInventario);
            todosProductos.addAll(productosDirectos);

            insertarDetallePlatillo(conn, platillos, productosInventario);
            generarActividad6Meses(conn, usuarios, todosProductos, platillos);

            conn.commit();

            long duracion = System.currentTimeMillis() - inicio;
            System.out.println("Dataset masivo generado correctamente en " + duracion + "ms");
            System.out.println("  - Categorias: " + categorias.size());
            System.out.println("  - Usuarios: " + usuarios.size());
            System.out.println("  - Productos (solo inventario): " + productosInventario.size());
            System.out.println("  - Productos (venta directa): " + productosDirectos.size());
            System.out.println("  - Platillos: " + platillos.size());
            System.out.println("  - Total productos: " + todosProductos.size());
        } catch (Exception e) {
            System.err.println("Error al generar dataset masivo: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void limpiarTablas(Connection conn) throws SQLException {
        System.out.println("Limpiando tablas...");
        ejecutar(conn, "DELETE FROM detalle_venta");
        ejecutar(conn, "DELETE FROM historial_inventario");
        ejecutar(conn, "DELETE FROM auditoria_eventos");
        ejecutar(conn, "DELETE FROM detalle_platillo");
        ejecutar(conn, "DELETE FROM sesion");
        ejecutar(conn, "DELETE FROM gastos");
        ejecutar(conn, "DELETE FROM historial_predicciones");
        ejecutar(conn, "DELETE FROM llm");
        ejecutar(conn, "DELETE FROM venta");
        ejecutar(conn, "DELETE FROM platillo");
        ejecutar(conn, "DELETE FROM producto");
        ejecutar(conn, "DELETE FROM categoria");
        ejecutar(conn, "DELETE FROM usuario");
        ejecutar(conn, "DELETE FROM sqlite_sequence");
    }

    private List<Integer> insertarCategorias(Connection conn) throws SQLException {
        List<Integer> ids = new ArrayList<>();
        String sql = "INSERT INTO categoria(nombreCategoria, descripcion, activa) VALUES (?, ?, ?)";

        String[][] data = {
                {"Bebidas", "Bebidas frias y calientes"},
                {"Panaderia", "Pan y masas para elaboracion"},
                {"Comida Rapida", "Productos listos para venta"},
                {"Insumos", "Materia prima de cocina"},
                {"Proteinas", "Carnes y derivados"},
                {"Verduras", "Vegetales frescos"},
                {"Salsas", "Salsas y condimentos"},
                {"Postres", "Productos dulces"}
        };

        for (String[] c : data) {
            try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, c[0]);
                ps.setString(2, c[1]);
                ps.setInt(3, 1);
                ps.executeUpdate();
                ids.add(leerGeneratedKey(ps));
            }
        }
        return ids;
    }

    private List<Integer> insertarUsuarios(Connection conn) throws SQLException {
        List<Integer> ids = new ArrayList<>();
        String sql = "INSERT INTO usuario(nombre, apellido, rut, password, telefono, rol, estado) VALUES (?, ?, ?, ?, ?, ?, ?)";

        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, "Admin");
            ps.setString(2, "Sistema");
            ps.setString(3, "12345678-9");
            ps.setString(4, PasswordHasher.hash("admin"));
            ps.setString(5, "999999999");
            ps.setString(6, Role.ADMIN.name());
            ps.setInt(7, 1);
            ps.executeUpdate();
            ids.add(leerGeneratedKey(ps));
        }

        for (int i = 0; i < 6; i++) {
            try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                String rut = String.format("%08d-%d", 10000000 + i, (i + 1) % 10);
                ps.setString(1, faker.name().firstName());
                ps.setString(2, faker.name().lastName());
                ps.setString(3, rut);
                ps.setString(4, PasswordHasher.hash("1234"));
                ps.setString(5, faker.phoneNumber().cellPhone());
                ps.setString(6, Role.VENDEDOR.name());
                ps.setInt(7, 1);
                ps.executeUpdate();
                ids.add(leerGeneratedKey(ps));
            }
        }

        return ids;
    }

    private List<ProductoSeed> insertarProductosInventario(Connection conn, List<Integer> categorias) throws SQLException {
        List<ProductoSeed> list = new ArrayList<>();
        String sql = "INSERT INTO producto(nombre, precioCompra, precioVenta, idCategoria, fechaVenc, stockActual, stockMinimo, activo, unidadMedida, cantidad, tipoProducto, cantidadDefault) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        Set<String> nombresUsados = new HashSet<>();
        int generados = 0;
        int intentos = 0;

        while (generados < TOTAL_INVENTARIO && intentos < TOTAL_INVENTARIO * 3) {
            intentos++;
            String nombre = generarNombreInventario();
            if (nombresUsados.contains(nombre)) continue;
            nombresUsados.add(nombre);

            UnidadMedida unidad = generarUnidadInventario();
            double capacidadPaquete = (unidad == UnidadMedida.UNIDAD) ? 1 : (500 + random.nextInt(1500));
            double compra = 500 + random.nextInt(8000);
            int stock = 40 + random.nextInt(200);
            int stockMin = 10 + random.nextInt(40);
            LocalDate venc = LocalDate.now().plusDays(30 + random.nextInt(180));
            int catIdx = generados % categorias.size();

            try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, nombre);
                ps.setDouble(2, redondear(compra));
                ps.setDouble(3, 0);
                ps.setInt(4, categorias.get(catIdx));
                ps.setString(5, venc.toString());
                ps.setInt(6, stock);
                ps.setInt(7, stockMin);
                ps.setInt(8, 1);
                ps.setString(9, unidad.name());
                ps.setDouble(10, capacidadPaquete);
                ps.setString(11, TipoProducto.SOLO_INVENTARIO.name());
                ps.setDouble(12, capacidadPaquete);
                ps.executeUpdate();

                int id = leerGeneratedKey(ps);
                list.add(new ProductoSeed(id, nombre, redondear(compra), 0,
                        TipoProducto.SOLO_INVENTARIO, unidad, stock, capacidadPaquete));
                generados++;
            }
        }

        System.out.println("Generados " + list.size() + " productos SOLO_INVENTARIO");
        return list;
    }

    private List<ProductoSeed> insertarProductosDirectos(Connection conn, List<Integer> categorias) throws SQLException {
        List<ProductoSeed> list = new ArrayList<>();
        String sql = "INSERT INTO producto(nombre, precioCompra, precioVenta, idCategoria, fechaVenc, stockActual, stockMinimo, activo, unidadMedida, cantidad, tipoProducto, cantidadDefault) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        Set<String> nombresUsados = new HashSet<>();
        int generados = 0;
        int intentos = 0;

        while (generados < TOTAL_DIRECTO && intentos < TOTAL_DIRECTO * 3) {
            intentos++;
            String nombre = generarNombreDirecto();
            if (nombresUsados.contains(nombre)) continue;
            nombresUsados.add(nombre);

            double compra = 500 + random.nextInt(6000);
            double precioVenta = compra * (1.3 + (random.nextDouble() * 0.7));
            int stock = 20 + random.nextInt(150);
            int stockMin = 5 + random.nextInt(25);
            LocalDate venc = LocalDate.now().plusDays(60 + random.nextInt(240));
            int catIdx = generados % categorias.size();

            try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, nombre);
                ps.setDouble(2, redondear(compra));
                ps.setDouble(3, redondear(precioVenta));
                ps.setInt(4, categorias.get(catIdx));
                ps.setString(5, venc.toString());
                ps.setInt(6, stock);
                ps.setInt(7, stockMin);
                ps.setInt(8, 1);
                ps.setString(9, UnidadMedida.UNIDAD.name());
                ps.setDouble(10, 1);
                ps.setString(11, TipoProducto.DIRECTO.name());
                ps.setDouble(12, 1);
                ps.executeUpdate();

                int id = leerGeneratedKey(ps);
                list.add(new ProductoSeed(id, nombre, redondear(compra), redondear(precioVenta),
                        TipoProducto.DIRECTO, UnidadMedida.UNIDAD, stock, 1));
                generados++;
            }
        }

        System.out.println("Generados " + list.size() + " productos DIRECTO");
        return list;
    }

    private List<ProductoSeed> insertarPlatillos(Connection conn, List<Integer> categorias) throws SQLException {
        List<ProductoSeed> list = new ArrayList<>();

        boolean tieneFabricables = existeColumna(conn, "platillo", "fabricables");
        boolean tieneStockActual = existeColumna(conn, "platillo", "stockActual");

        String sql;
        if (tieneFabricables) {
            sql = "INSERT INTO platillo(nombre, precio, idCategoria, estado, costoProduccion, fabricables, tipoProducto) VALUES (?, ?, ?, ?, ?, ?, ?)";
        } else if (tieneStockActual) {
            sql = "INSERT INTO platillo(nombre, precio, idCategoria, estado, costoProduccion, stockActual, tipoProducto) VALUES (?, ?, ?, ?, ?, ?, ?)";
        } else {
            sql = "INSERT INTO platillo(nombre, precio, idCategoria, estado, costoProduccion, tipoProducto) VALUES (?, ?, ?, ?, ?, ?)";
        }

        Set<String> nombresUsados = new HashSet<>();
        int generados = 0;
        int intentos = 0;

        while (generados < TOTAL_PLATILLOS && intentos < TOTAL_PLATILLOS * 3) {
            intentos++;
            String nombre = generarNombrePlatillo();
            if (nombresUsados.contains(nombre)) continue;
            nombresUsados.add(nombre);

            try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                double precio = 3000 + random.nextInt(12000);
                double costo = precio * (0.4 + random.nextDouble() * 0.25);
                int categoria = categorias.get(generados % categorias.size());

                ps.setString(1, nombre);
                ps.setDouble(2, redondear(precio));
                ps.setInt(3, categoria);
                ps.setInt(4, 1);
                ps.setDouble(5, redondear(costo));

                if (tieneFabricables || tieneStockActual) {
                    ps.setInt(6, 5 + random.nextInt(25));
                    ps.setString(7, TipoProducto.PLATILLO.name());
                } else {
                    ps.setString(6, TipoProducto.PLATILLO.name());
                }

                ps.executeUpdate();
                int id = leerGeneratedKey(ps);
                list.add(new ProductoSeed(id, nombre, redondear(costo), redondear(precio),
                        TipoProducto.PLATILLO, null, 0, 0));
                generados++;
            }
        }

        System.out.println("Generados " + list.size() + " platillos");
        return list;
    }

    private void insertarDetallePlatillo(Connection conn, List<ProductoSeed> platillos, List<ProductoSeed> productosInventario) throws SQLException {
        String sql = "INSERT INTO detalle_platillo(idPlatillo, idProducto, cantidadIngrediente) VALUES (?, ?, ?)";

        List<ProductoSeed> ingredientes = new ArrayList<>();
        for (ProductoSeed p : productosInventario) {
            if (p.tipo == TipoProducto.SOLO_INVENTARIO) {
                ingredientes.add(p);
            }
        }

        for (ProductoSeed platillo : platillos) {
            int cantidadIngredientes = 4 + random.nextInt(5);
            List<Integer> usados = new ArrayList<>();

            for (int i = 0; i < cantidadIngredientes && i < ingredientes.size(); i++) {
                int idxIngrediente;
                do {
                    idxIngrediente = random.nextInt(ingredientes.size());
                } while (usados.contains(idxIngrediente));
                usados.add(idxIngrediente);

                ProductoSeed ing = ingredientes.get(idxIngrediente);
                double cantidad;
                if (ing.unidadMedida == UnidadMedida.UNIDAD) {
                    cantidad = 1 + random.nextInt(6);
                } else {
                    cantidad = 50 + random.nextInt(300);
                }

                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setInt(1, platillo.id);
                    ps.setInt(2, ing.id);
                    ps.setDouble(3, cantidad);
                    ps.executeUpdate();
                }
            }
        }

        System.out.println("Recetas de platillo insertadas");
    }

    private void generarActividad6Meses(Connection conn, List<Integer> usuarios, List<ProductoSeed> productos, List<ProductoSeed> platillos) throws SQLException {
        List<ProductoSeed> vendibles = new ArrayList<>();
        for (ProductoSeed p : productos) {
            if (p.tipo == TipoProducto.DIRECTO) {
                vendibles.add(p);
            }
        }
        boolean detalleTienePlatillo = existeColumna(conn, "detalle_venta", "idPlatillo");
        LocalDate inicio = LocalDate.now().minusDays(179);
        int idUsuario = usuarios.get(0);

        System.out.println("Generando 180 dias de ventas...");

        for (int d = 0; d < 180; d++) {
            LocalDate fecha = inicio.plusDays(d);
            int ventasDelDia = 5 + random.nextInt(11);

            for (int v = 0; v < ventasDelDia; v++) {
                int hora = 8 + random.nextInt(12);
                int minuto = random.nextInt(60);
                LocalDateTime fechaHora = fecha.atTime(hora, minuto);

                int cantidadItems = 1 + random.nextInt(5);
                List<ProductoSeed> itemsVenta = new ArrayList<>();
                double totalVenta = 0;

                for (int c = 0; c < cantidadItems; c++) {
                    if (random.nextInt(10) < 7 && !vendibles.isEmpty()) {
                        ProductoSeed p = vendibles.get(random.nextInt(vendibles.size()));
                        itemsVenta.add(p);
                        totalVenta += p.precioVenta;
                    } else if (!platillos.isEmpty()) {
                        ProductoSeed pl = platillos.get(random.nextInt(platillos.size()));
                        if (tieneIngredientesSuficientes(conn, pl.id, productos)) {
                            itemsVenta.add(pl);
                            totalVenta += pl.precioVenta;
                        } else if (!vendibles.isEmpty()) {
                            ProductoSeed p = vendibles.get(random.nextInt(vendibles.size()));
                            itemsVenta.add(p);
                            totalVenta += p.precioVenta;
                        }
                    }
                }

                if (!itemsVenta.isEmpty()) {
                    int idVenta = insertarVenta(conn, fechaHora, idUsuario, totalVenta);
                    insertarDetalleVenta(conn, idVenta, itemsVenta, detalleTienePlatillo);
                    for (ProductoSeed p : itemsVenta) {
                        if (p.tipo == TipoProducto.PLATILLO) {
                            if (detalleTienePlatillo) {
                                descontarIngredientesPlatillo(conn, p.id, productos, fechaHora, idUsuario);
                            }
                        } else {
                            insertarMovimiento(conn, p.id, TipoMovimiento.SALIDA_VENTA, 1, fechaHora, "Venta IA", idUsuario);
                        }
                    }
                }
            }
        }

        System.out.println("Ajustando stock final para mostrar todos los niveles de riesgo...");

        for (int i = 0; i < vendibles.size(); i++) {
            ProductoSeed p = vendibles.get(i);
            int stockMagico;

            if (i % 5 == 0) {
                stockMagico = 0;
            } else if (i % 5 == 1) {
                stockMagico = 10;
            } else if (i % 5 == 2) {
                stockMagico = 25;
            } else if (i % 5 == 3) {
                stockMagico = 50;
            } else {
                stockMagico = 150;
            }

            actualizarStockProducto(conn, p.id, stockMagico);
            LocalDateTime fechaFin = inicio.plusDays(179).atTime(23, 59);
            insertarMovimiento(conn, p.id, TipoMovimiento.ENTRADA, stockMagico, fechaFin, "Ajuste inventario", idUsuario);
        }
    }

    private int insertarVenta(Connection conn, LocalDateTime fecha, int idUsuario, double total) throws SQLException {
        String sql = "INSERT INTO venta(fechaHora, idUsuario, totalVenta, tipoPago, descripcion, estado) VALUES (?, ?, ?, ?, ?, ?)";

        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, fecha.format(FMT));
            ps.setInt(2, idUsuario);
            ps.setDouble(3, redondear(total));
            ps.setString(4, metodoPagoRandom());
            ps.setString(5, "Venta generada automaticamente para pruebas");
            ps.setInt(6, 1);
            ps.executeUpdate();
            return leerGeneratedKey(ps);
        }
    }

    private void insertarDetalleVenta(Connection conn, int idVenta, List<ProductoSeed> items, boolean tieneIdPlatillo) throws SQLException {
        String sql = tieneIdPlatillo
                ? "INSERT INTO detalle_venta(idVenta, idProducto, idPlatillo) VALUES (?, ?, ?)"
                : "INSERT INTO detalle_venta(idVenta, idProducto) VALUES (?, ?)";

        for (ProductoSeed item : items) {
            if (!tieneIdPlatillo && item.tipo == TipoProducto.PLATILLO) {
                continue;
            }

            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, idVenta);

                if (tieneIdPlatillo && item.tipo == TipoProducto.PLATILLO) {
                    ps.setNull(2, java.sql.Types.INTEGER);
                    ps.setInt(3, item.id);
                } else {
                    ps.setInt(2, item.id);
                    if (tieneIdPlatillo) {
                        ps.setNull(3, java.sql.Types.INTEGER);
                    }
                }

                ps.executeUpdate();
            }
        }
    }

    private boolean tieneIngredientesSuficientes(Connection conn, int idPlatillo,
            List<ProductoSeed> productos) throws SQLException {
        String sql = "SELECT dp.idProducto, dp.cantidadIngrediente, p.unidadMedida "
                + "FROM detalle_platillo dp "
                + "INNER JOIN producto p ON p.id = dp.idProducto "
                + "WHERE dp.idPlatillo = ?";

        Map<Integer, ProductoSeed> mapaProductos = new java.util.HashMap<>();
        for (ProductoSeed p : productos) {
            mapaProductos.put(p.id, p);
        }

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idPlatillo);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int idProducto = rs.getInt("idProducto");
                    double cantidadRequerida = rs.getDouble("cantidadIngrediente");

                    ProductoSeed prod = mapaProductos.get(idProducto);
                    if (prod == null) return false;

                    if (prod.unidadMedida == UnidadMedida.UNIDAD) {
                        if (prod.stock < cantidadRequerida) return false;
                    } else {
                        if (prod.stock <= 0) return false;
                        if (prod.cantidadRestante < cantidadRequerida) {
                            if (prod.stock < 2) return false;
                        }
                    }
                }
            }
        }
        return true;
    }

    private void descontarIngredientesPlatillo(Connection conn, int idPlatillo,
            List<ProductoSeed> productos, LocalDateTime fecha, int idUsuario) throws SQLException {
        String sql = "SELECT idProducto, cantidadIngrediente FROM detalle_platillo WHERE idPlatillo = ?";

        Map<Integer, ProductoSeed> mapaProductos = new java.util.HashMap<>();
        for (ProductoSeed p : productos) {
            mapaProductos.put(p.id, p);
        }

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idPlatillo);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int idProducto = rs.getInt("idProducto");
                    double cantidadRequerida = rs.getDouble("cantidadIngrediente");

                    ProductoSeed prod = mapaProductos.get(idProducto);
                    if (prod == null) continue;

                    if (prod.unidadMedida == UnidadMedida.UNIDAD) {
                        prod.stock -= (int) cantidadRequerida;
                        actualizarStockProducto(conn, idProducto, prod.stock);
                        insertarMovimiento(conn, idProducto, TipoMovimiento.SALIDA_VENTA,
                                (int) cantidadRequerida, fecha, "Venta IA", idUsuario);
                    } else {
                        if (prod.cantidadRestante >= cantidadRequerida) {
                            prod.cantidadRestante -= cantidadRequerida;
                        } else {
                            double deficit = cantidadRequerida - prod.cantidadRestante;
                            prod.stock -= 1;
                            prod.cantidadRestante = prod.capacidadPaquete - deficit;
                        }
                        actualizarCantidadProducto(conn, idProducto, prod.cantidadRestante, prod.stock);
                        insertarMovimiento(conn, idProducto, TipoMovimiento.SALIDA_VENTA,
                                (int) cantidadRequerida, fecha, "Venta IA", idUsuario);
                    }
                }
            }
        }
    }

    private void insertarMovimiento(Connection conn, int idProducto, TipoMovimiento tipo, int cantidad,
                                    LocalDateTime fecha, String motivo, int idUsuario) throws SQLException {
        String sql = "INSERT INTO historial_inventario(idProducto, tipoMovimiento, cantidad, fecha, motivo, idUsuario) VALUES (?, ?, ?, ?, ?, ?)";

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idProducto);
            ps.setString(2, tipo.name());
            ps.setInt(3, cantidad);
            ps.setString(4, fecha.format(FMT));
            ps.setString(5, motivo);
            ps.setInt(6, idUsuario);
            ps.executeUpdate();
        }
    }

    private void actualizarStockProducto(Connection conn, int idProducto, int nuevoStock) throws SQLException {
        String sql = "UPDATE producto SET stockActual = ? WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, nuevoStock);
            ps.setInt(2, idProducto);
            ps.executeUpdate();
        }
    }

    private void actualizarCantidadProducto(Connection conn, int idProducto, double nuevaCantidad, int nuevoStock) throws SQLException {
        String sql = "UPDATE producto SET cantidad = ?, stockActual = ? WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDouble(1, nuevaCantidad);
            ps.setInt(2, nuevoStock);
            ps.setInt(3, idProducto);
            ps.executeUpdate();
        }
    }

    private boolean existeColumna(Connection conn, String tabla, String columna) throws SQLException {
        String sql = "PRAGMA table_info(" + tabla + ")";
        try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                if (columna.equalsIgnoreCase(rs.getString("name"))) {
                    return true;
                }
            }
        }
        return false;
    }

    private int leerGeneratedKey(PreparedStatement ps) throws SQLException {
        try (ResultSet rs = ps.getGeneratedKeys()) {
            if (rs.next()) {
                return rs.getInt(1);
            }
        }
        throw new SQLException("No se pudo leer el ID generado.");
    }

    private void ejecutar(Connection conn, String sql) throws SQLException {
        try (Statement st = conn.createStatement()) {
            st.execute(sql);
        }
    }

    private String metodoPagoRandom() {
        int n = random.nextInt(3);
        if (n == 0) return "EFECTIVO";
        if (n == 1) return "TARJETA";
        return "TRANSFERENCIA";
    }

    private double redondear(double n) {
        return Math.round(n * 100.0) / 100.0;
    }

    private String generarNombreInventario() {
        String base = INGREDIENTES_BASE[random.nextInt(INGREDIENTES_BASE.length)];
        String prefijo = random.nextInt(3) == 0 ? PREFIJOS_INGREDIENTES[random.nextInt(PREFIJOS_INGREDIENTES.length)] + " " : "";
        String sufijo = random.nextInt(3) == 0 ? " " + SUFIJOS_INGREDIENTES[random.nextInt(SUFIJOS_INGREDIENTES.length)] : "";
        return prefijo + base + sufijo;
    }

    private UnidadMedida generarUnidadInventario() {
        int r = random.nextInt(100);
        if (r < 15) return UnidadMedida.UNIDAD;
        if (r < 40) return UnidadMedida.MILILITROS;
        return UnidadMedida.GRAMOS;
    }

    private String generarNombreDirecto() {
        String prefijo = PREFIJOS_PRODUCTOS[random.nextInt(PREFIJOS_PRODUCTOS.length)];
        String sufijo = SUFIJOS_PRODUCTOS[random.nextInt(SUFIJOS_PRODUCTOS.length)];
        return prefijo + " " + sufijo;
    }

    private String generarNombrePlatillo() {
        String nombre = NOMBRES_PLATILLOS[random.nextInt(NOMBRES_PLATILLOS.length)];
        String adjetivo = ADJETIVOS_PLATILLOS[random.nextInt(ADJETIVOS_PLATILLOS.length)];
        return nombre + " " + adjetivo;
    }
}
