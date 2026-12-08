package org.delcom.ifs25053proyekpbo2026springboot.adapter.repository;

import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.Place;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.PlaceCategory;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.PlaceStatus;
import org.delcom.ifs25053proyekpbo2026springboot.domain.repository.IPlaceRepository;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Implementasi JDBC IPlaceRepository.
 */
public class JdbcPlaceRepository implements IPlaceRepository {

    private static final String SELECT_COLS = """
            id, user_id, name, category, area, address, avg_price, signature_dish,
            notes, status, rating, favorite, photo_path, visited_at, created_at, updated_at
            """;

    private final DataSource dataSource;

    public JdbcPlaceRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public Place save(Place entity) {
        if (entity.id() <= 0) {
            return insert(entity);
        }
        String sql = """
                UPDATE places SET name = ?, category = ?, area = ?, address = ?, avg_price = ?,
                signature_dish = ?, notes = ?, status = ?, rating = ?, favorite = ?, photo_path = ?,
                visited_at = ?, updated_at = ? WHERE id = ?
                """;
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            bindPlaceFields(ps, entity);
            ps.setTimestamp(13, Timestamp.valueOf(entity.updatedAt()));
            ps.setInt(14, entity.id());
            ps.executeUpdate();
            return entity;
        } catch (SQLException e) {
            throw new IllegalStateException("Gagal memperbarui data tempat makan", e);
        }
    }

    private Place insert(Place entity) {
        String sql = """
                INSERT INTO places (name, category, area, address, avg_price, signature_dish,
                notes, status, rating, favorite, photo_path, visited_at, user_id, created_at, updated_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bindPlaceFields(ps, entity);
            ps.setInt(13, entity.userId());
            ps.setTimestamp(14, Timestamp.valueOf(entity.createdAt()));
            ps.setTimestamp(15, Timestamp.valueOf(entity.updatedAt()));
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return entity.withId(keys.getInt(1));
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Gagal menyimpan tempat makan baru", e);
        }
    }

    @Override
    public Optional<Place> findById(Integer id) {
        String sql = "SELECT " + SELECT_COLS + " FROM places WHERE id = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Gagal membaca tempat makan", e);
        }
    }

    @Override
    public List<Place> findAll() {
        String sql = "SELECT " + SELECT_COLS + " FROM places ORDER BY id";
        return queryList(sql, ps -> {});
    }

    @Override
    public List<Place> findByUserId(int userId) {
        String sql = "SELECT " + SELECT_COLS + " FROM places WHERE user_id = ? ORDER BY updated_at DESC, id DESC";
        return queryList(sql, ps -> ps.setInt(1, userId));
    }

    @Override
    public long countByUserId(int userId) {
        String sql = "SELECT COUNT(*) FROM places WHERE user_id = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getLong(1);
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Gagal menghitung tempat makan pengguna", e);
        }
    }

    @Override
    public void deleteById(Integer id) {
        String sql = "DELETE FROM places WHERE id = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Gagal menghapus tempat makan", e);
        }
    }

    private List<Place> queryList(String sql, StatementBinder binder) {
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            binder.bind(ps);
            try (ResultSet rs = ps.executeQuery()) {
                List<Place> list = new ArrayList<>();
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
                return list;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Gagal memuat daftar tempat makan", e);
        }
    }

    private static void bindPlaceFields(PreparedStatement ps, Place p) throws SQLException {
        ps.setString(1, p.name());
        ps.setString(2, p.category().name());
        setNullableString(ps, 3, p.area());
        setNullableString(ps, 4, p.address());
        setNullableLong(ps, 5, p.avgPrice());
        setNullableString(ps, 6, p.signatureDish());
        ps.setString(7, p.notes());
        ps.setString(8, p.status().name());
        setNullableInt(ps, 9, p.rating());
        ps.setBoolean(10, p.favorite());
        setNullableString(ps, 11, p.photoPath());
        setNullableDate(ps, 12, p.visitedAt());
    }

    private static Place mapRow(ResultSet rs) throws SQLException {
        long rawPrice = rs.getLong("avg_price");
        Long avgPrice = rs.wasNull() ? null : rawPrice;
        int rawRating = rs.getInt("rating");
        Integer rating = rs.wasNull() ? null : rawRating;
        Date rawVisited = rs.getDate("visited_at");
        LocalDate visitedAt = rawVisited == null ? null : rawVisited.toLocalDate();

        return Place.reconstitute(
                rs.getInt("id"),
                rs.getInt("user_id"),
                rs.getString("name"),
                PlaceCategory.valueOf(rs.getString("category")),
                rs.getString("area"),
                rs.getString("address"),
                avgPrice,
                rs.getString("signature_dish"),
                rs.getString("notes"),
                PlaceStatus.valueOf(rs.getString("status")),
                rating,
                rs.getBoolean("favorite"),
                rs.getString("photo_path"),
                visitedAt,
                rs.getTimestamp("created_at").toLocalDateTime(),
                rs.getTimestamp("updated_at").toLocalDateTime()
        );
    }

    private static void setNullableString(PreparedStatement ps, int index, String value) throws SQLException {
        if (value == null) {
            ps.setNull(index, Types.VARCHAR);
        } else {
            ps.setString(index, value);
        }
    }

    private static void setNullableLong(PreparedStatement ps, int index, Long value) throws SQLException {
        if (value == null) {
            ps.setNull(index, Types.BIGINT);
        } else {
            ps.setLong(index, value);
        }
    }

    private static void setNullableInt(PreparedStatement ps, int index, Integer value) throws SQLException {
        if (value == null) {
            ps.setNull(index, Types.INTEGER);
        } else {
            ps.setInt(index, value);
        }
    }

    private static void setNullableDate(PreparedStatement ps, int index, LocalDate value) throws SQLException {
        if (value == null) {
            ps.setNull(index, Types.DATE);
        } else {
            ps.setDate(index, Date.valueOf(value));
        }
    }

    @FunctionalInterface
    private interface StatementBinder {
        void bind(PreparedStatement ps) throws SQLException;
    }
}
