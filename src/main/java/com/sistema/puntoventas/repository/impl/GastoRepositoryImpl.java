package com.sistema.puntoventas.repository.impl;

import com.sistema.puntoventas.conexion.DatabaseConfig;
import com.sistema.puntoventas.modelo.Gasto;
import com.sistema.puntoventas.repository.IGastoRepository;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class GastoRepositoryImpl implements IGastoRepository {

    private static final String url = DatabaseConfig.getUrl();

    @Override
    public void registrarGasto(Gasto gasto) {
        String sql = "INSERT INTO gastos (nombre, monto, fecha, idUsuario, descripcion) VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = DriverManager.getConnection(url);
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, gasto.getNombre());
            pstmt.setDouble(2, gasto.getMonto());
            pstmt.setString(3, gasto.getFecha());
            pstmt.setInt(4, gasto.getIdUsuario());
            pstmt.setString(5, gasto.getDescripcion());
            pstmt.executeUpdate();
        } catch (SQLException e) {
            System.err.println("Error al registrar gasto: " + e.getMessage());
        }
    }

    @Override
    public double obtenerTotalGastos(String periodo) {
        String sql = "SELECT COALESCE(SUM(monto), 0) AS total FROM gastos WHERE fecha LIKE ?";
        try (Connection conn = DriverManager.getConnection(url);
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, "%" + periodo.trim() + "%");
            ResultSet rs = pstmt.executeQuery();
            if (rs.next()) {
                return rs.getDouble("total");
            }
        } catch (SQLException e) {
            System.err.println("Error al obtener total gastos: " + e.getMessage());
        }
        return 0.0;
    }

    @Override
    public List<Gasto> obtenerTodosGastos() {
        List<Gasto> gastos = new ArrayList<>();
        String sql = "SELECT g.id, g.nombre, g.monto, g.fecha, g.idUsuario, g.descripcion, " +
                     "COALESCE(u.nombre || ' ' || u.apellido, 'Desconocido') AS nombreUsuario " +
                     "FROM gastos g LEFT JOIN usuario u ON u.id = g.idUsuario ORDER BY g.fecha DESC";
        try (Connection conn = DriverManager.getConnection(url);
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                Gasto g = new Gasto();
                g.setId(rs.getInt("id"));
                g.setNombre(rs.getString("nombre"));
                g.setMonto(rs.getDouble("monto"));
                g.setFecha(rs.getString("fecha"));
                g.setIdUsuario(rs.getInt("idUsuario"));
                g.setDescripcion(rs.getString("descripcion"));
                gastos.add(g);
            }
        } catch (SQLException e) {
            System.err.println("Error al obtener gastos: " + e.getMessage());
        }
        return gastos;
    }

    @Override
    public List<Gasto> obtenerUltimosGastos(int limite) {
        List<Gasto> gastos = new ArrayList<>();
        String sql = "SELECT g.id, g.nombre, g.monto, g.fecha, g.idUsuario, g.descripcion, " +
                     "COALESCE(u.nombre || ' ' || u.apellido, 'Desconocido') AS nombreUsuario " +
                     "FROM gastos g LEFT JOIN usuario u ON u.id = g.idUsuario " +
                     "ORDER BY g.fecha DESC LIMIT ?";
        try (Connection conn = DriverManager.getConnection(url);
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, limite);
            ResultSet rs = pstmt.executeQuery();
            while (rs.next()) {
                Gasto g = new Gasto();
                g.setId(rs.getInt("id"));
                g.setNombre(rs.getString("nombre"));
                g.setMonto(rs.getDouble("monto"));
                g.setFecha(rs.getString("fecha"));
                g.setIdUsuario(rs.getInt("idUsuario"));
                g.setDescripcion(rs.getString("descripcion"));
                gastos.add(g);
            }
        } catch (SQLException e) {
            System.err.println("Error al obtener ultimos gastos: " + e.getMessage());
        }
        return gastos;
    }
}
