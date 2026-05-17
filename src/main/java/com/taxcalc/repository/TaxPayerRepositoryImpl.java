package com.taxcalc.repository;

import com.taxcalc.exception.DatabaseException;
import com.taxcalc.model.FopGroup;
import com.taxcalc.model.TaxPayer;
import com.taxcalc.util.AppLogger;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * SQLite-реалізація {@link TaxPayerRepository}.
 * Використовує "SELECT last_insert_rowid()" замість getGeneratedKeys(),
 * бо SQLite JDBC не підтримує Statement.RETURN_GENERATED_KEYS через модульну систему.
 */
public class TaxPayerRepositoryImpl implements TaxPayerRepository {

    private static final AppLogger log = AppLogger.getInstance();
    private final DatabaseConfig db = DatabaseConfig.getInstance();

    @Override
    public TaxPayer save(TaxPayer payer) {
        String sql = "INSERT INTO tax_payers (full_name, tax_id, children_count, is_exempt, fop_group) "
                   + "VALUES (?, ?, ?, ?, ?)";
        try {
            Connection conn = db.getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                bindPayerParams(ps, payer);
                ps.executeUpdate();
            }
            // SQLite-специфічний спосіб отримання останнього id
            try (Statement st = conn.createStatement();
                 ResultSet rs = st.executeQuery("SELECT last_insert_rowid()")) {
                if (rs.next()) {
                    payer.setId(rs.getLong(1));
                }
            }
            log.info("Платника збережено: {} (id={})", payer.getFullName(), payer.getId());
            return payer;
        } catch (SQLException e) {
            throw new DatabaseException("Помилка збереження платника: " + e.getMessage(), e);
        }
    }

    @Override
    public void update(TaxPayer payer) {
        String sql = "UPDATE tax_payers "
                   + "SET full_name=?, tax_id=?, children_count=?, is_exempt=?, fop_group=? "
                   + "WHERE id=?";
        try (PreparedStatement ps = db.getConnection().prepareStatement(sql)) {
            bindPayerParams(ps, payer);
            ps.setLong(6, payer.getId());
            int rows = ps.executeUpdate();
            if (rows == 0) {
                throw new DatabaseException("Платника з id=" + payer.getId() + " не знайдено.");
            }
            log.info("Платника оновлено: id={}", payer.getId());
        } catch (SQLException e) {
            throw new DatabaseException("Помилка оновлення платника: " + e.getMessage(), e);
        }
    }

    @Override
    public void deleteById(long id) {
        String sql = "DELETE FROM tax_payers WHERE id=?";
        try (PreparedStatement ps = db.getConnection().prepareStatement(sql)) {
            ps.setLong(1, id);
            ps.executeUpdate();
            log.info("Платника видалено: id={}", id);
        } catch (SQLException e) {
            throw new DatabaseException("Помилка видалення платника: " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<TaxPayer> findById(long id) {
        String sql = "SELECT * FROM tax_payers WHERE id=?";
        try (PreparedStatement ps = db.getConnection().prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return Optional.of(mapRow(rs));
            }
        } catch (SQLException e) {
            throw new DatabaseException("Помилка пошуку платника за id: " + e.getMessage(), e);
        }
        return Optional.empty();
    }

    @Override
    public Optional<TaxPayer> findByTaxId(String taxId) {
        String sql = "SELECT * FROM tax_payers WHERE tax_id=?";
        try (PreparedStatement ps = db.getConnection().prepareStatement(sql)) {
            ps.setString(1, taxId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return Optional.of(mapRow(rs));
            }
        } catch (SQLException e) {
            throw new DatabaseException("Помилка пошуку платника за ІПН: " + e.getMessage(), e);
        }
        return Optional.empty();
    }

    @Override
    public List<TaxPayer> findAll() {
        String sql = "SELECT * FROM tax_payers ORDER BY full_name";
        List<TaxPayer> result = new ArrayList<>();
        try (Statement st = db.getConnection().createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) result.add(mapRow(rs));
        } catch (SQLException e) {
            throw new DatabaseException("Помилка отримання платників: " + e.getMessage(), e);
        }
        return result;
    }

    // ── Приватні ─────────────────────────────────────────────────────────────

    private void bindPayerParams(PreparedStatement ps, TaxPayer p) throws SQLException {
        ps.setString(1, p.getFullName());
        ps.setString(2, p.getTaxId());
        ps.setInt(3, p.getChildrenCount());
        ps.setInt(4, p.isExempt() ? 1 : 0);
        ps.setString(5, p.getFopGroup().name());
    }

    private TaxPayer mapRow(ResultSet rs) throws SQLException {
        TaxPayer p = new TaxPayer();
        p.setId(rs.getLong("id"));
        p.setFullName(rs.getString("full_name"));
        p.setTaxId(rs.getString("tax_id"));
        p.setChildrenCount(rs.getInt("children_count"));
        p.setExempt(rs.getInt("is_exempt") == 1);
        p.setFopGroup(FopGroup.valueOf(rs.getString("fop_group")));
        return p;
    }
}
