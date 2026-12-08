package org.delcom.ifs25053proyekpbo2026springboot.adapter.repository;

import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.Recommendation;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.RecommendationMode;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.RecommendationSource;
import org.delcom.ifs25053proyekpbo2026springboot.domain.repository.IRecommendationRepository;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Implementasi JDBC IRecommendationRepository.
 */
public class JdbcRecommendationRepository implements IRecommendationRepository {

    private static final String SELECT_COLS =
            "id, user_id, generation_id, mode, source, place_id, title, reason, search_query, created_at";

    private final DataSource dataSource;

    public JdbcRecommendationRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public Recommendation save(Recommendation entity) {
        String sql = """
                INSERT INTO recommendations (user_id, generation_id, mode, source, place_id, title, reason, search_query, created_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, entity.userId());
            ps.setString(2, entity.generationId());
            ps.setString(3, entity.mode().name());
            ps.setString(4, entity.source().name());
            if (entity.placeId() == null) {
                ps.setNull(5, Types.INTEGER);
            } else {
                ps.setInt(5, entity.placeId());
            }
            ps.setString(6, entity.title());
            ps.setString(7, entity.reason());
            if (entity.searchQuery() == null) {
                ps.setNull(8, Types.VARCHAR);
            } else {
                ps.setString(8, entity.searchQuery());
            }
            ps.setTimestamp(9, Timestamp.valueOf(entity.createdAt()));
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return entity.withId(keys.getInt(1));
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Gagal menyimpan riwayat rekomendasi", e);
        }
    }

    @Override
    public Optional<Recommendation> findById(Integer id) {
        String sql = "SELECT " + SELECT_COLS + " FROM recommendations WHERE id = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Gagal membaca rekomendasi", e);
        }
    }

    @Override
    public List<Recommendation> findAll() {
        String sql = "SELECT " + SELECT_COLS + " FROM recommendations ORDER BY id";
        return queryList(sql, ps -> {});
    }

    @Override
    public List<Recommendation> findByUserId(int userId) {
        String sql = "SELECT " + SELECT_COLS + " FROM recommendations WHERE user_id = ? ORDER BY created_at DESC, id DESC";
        return queryList(sql, ps -> ps.setInt(1, userId));
    }

    @Override
    public long countAiGenerationsSince(int userId, LocalDateTime since) {
        String sql = """
                SELECT COUNT(DISTINCT generation_id) FROM recommendations
                WHERE user_id = ? AND source = ? AND created_at >= ?
                """;
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setString(2, RecommendationSource.AI.name());
            ps.setTimestamp(3, Timestamp.valueOf(since));
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getLong(1);
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Gagal menghitung penggunaan kuota AI", e);
        }
    }

    @Override
    public void deleteById(Integer id) {
        String sql = "DELETE FROM recommendations WHERE id = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Gagal menghapus riwayat rekomendasi", e);
        }
    }

    private List<Recommendation> queryList(String sql, StatementBinder binder) {
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            binder.bind(ps);
            try (ResultSet rs = ps.executeQuery()) {
                List<Recommendation> list = new ArrayList<>();
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
                return list;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Gagal memuat riwayat rekomendasi", e);
        }
    }

    private static Recommendation mapRow(ResultSet rs) throws SQLException {
        int rawPlaceId = rs.getInt("place_id");
        Integer placeId = rs.wasNull() ? null : rawPlaceId;
        return new Recommendation(
                rs.getInt("id"),
                rs.getInt("user_id"),
                rs.getString("generation_id"),
                RecommendationMode.valueOf(rs.getString("mode")),
                RecommendationSource.valueOf(rs.getString("source")),
                placeId,
                rs.getString("title"),
                rs.getString("reason"),
                rs.getString("search_query"),
                rs.getTimestamp("created_at").toLocalDateTime()
        );
    }

    @FunctionalInterface
    private interface StatementBinder {
        void bind(PreparedStatement ps) throws SQLException;
    }
}
