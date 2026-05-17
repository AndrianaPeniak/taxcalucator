package com.taxcalc.repository;

import com.taxcalc.exception.DatabaseException;
import com.taxcalc.model.Income;
import com.taxcalc.util.AppLogger;
import com.taxcalc.util.IncomeTypeMapper;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * SQLite-реалізація {@link IncomeRepository}.
 */
public class IncomeRepositoryImpl implements IncomeRepository {

    private static final AppLogger log = AppLogger.getInstance();
    private final DatabaseConfig db = DatabaseConfig.getInstance();

    @Override
    public Income save(Income income) {
        String sql = "INSERT INTO incomes "
                + "(payer_id, income_type, amount, income_date, description, kved_code, vehicle_year, sale_number) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try {
            Connection conn = db.getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                bindIncomeParams(ps, income);
                ps.executeUpdate();
            }
            try (Statement st = conn.createStatement();
                 ResultSet rs = st.executeQuery("SELECT last_insert_rowid()")) {
                if (rs.next()) income.setId(rs.getLong(1));
            }
            log.info("Дохід збережено: тип={}, сума={}", income.getIncomeTypeName(), income.getAmount());
            return income;
        } catch (SQLException e) {
            throw new DatabaseException("Помилка збереження доходу: " + e.getMessage(), e);
        }
    }

    @Override
    public void update(Income income) {
        String sql = "UPDATE incomes "
                + "SET payer_id=?, income_type=?, amount=?, income_date=?, "
                + "description=?, kved_code=?, vehicle_year=?, sale_number=? "
                + "WHERE id=?";
        try (PreparedStatement ps = db.getConnection().prepareStatement(sql)) {
            bindIncomeParams(ps, income);
            ps.setLong(9, income.getId());
            int rows = ps.executeUpdate();
            if (rows == 0) throw new DatabaseException("Дохід з id=" + income.getId() + " не знайдено.");
            log.info("Дохід оновлено: id={}", income.getId());
        } catch (SQLException e) {
            throw new DatabaseException("Помилка оновлення доходу: " + e.getMessage(), e);
        }
    }

    @Override
    public void deleteById(long id) {
        String sql = "DELETE FROM incomes WHERE id=?";
        try (PreparedStatement ps = db.getConnection().prepareStatement(sql)) {
            ps.setLong(1, id);
            ps.executeUpdate();
            log.info("Дохід видалено: id={}", id);
        } catch (SQLException e) {
            throw new DatabaseException("Помилка видалення доходу: " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<Income> findById(long id) {
        String sql = "SELECT * FROM incomes WHERE id=?";
        try (PreparedStatement ps = db.getConnection().prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return Optional.of(mapRow(rs));
            }
        } catch (SQLException e) {
            throw new DatabaseException("Помилка пошуку доходу: " + e.getMessage(), e);
        }
        return Optional.empty();
    }

    @Override
    public List<Income> findAllByPayerId(long payerId) {
        String sql = "SELECT * FROM incomes WHERE payer_id=? ORDER BY income_date DESC";
        List<Income> result = new ArrayList<>();
        try (PreparedStatement ps = db.getConnection().prepareStatement(sql)) {
            ps.setLong(1, payerId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) result.add(mapRow(rs));
            }
        } catch (SQLException e) {
            throw new DatabaseException("Помилка отримання доходів: " + e.getMessage(), e);
        }
        return result;
    }

    @Override
    public void deleteAllByPayerId(long payerId) {
        String sql = "DELETE FROM incomes WHERE payer_id=?";
        try (PreparedStatement ps = db.getConnection().prepareStatement(sql)) {
            ps.setLong(1, payerId);
            int rows = ps.executeUpdate();
            log.info("Видалено {} записів доходів для payerId={}", rows, payerId);
        } catch (SQLException e) {
            throw new DatabaseException("Помилка видалення доходів: " + e.getMessage(), e);
        }
    }

    private void bindIncomeParams(PreparedStatement ps, Income income) throws SQLException {
        ps.setLong(1, income.getPayerId());
        ps.setString(2, IncomeTypeMapper.toDbType(income));
        ps.setDouble(3, income.getAmount());
        ps.setString(4, income.getDate() != null ? income.getDate().toString() : null);
        ps.setString(5, income.getDescription());

        if (income instanceof com.taxcalc.model.FopIncome fop) {
            ps.setString(6, fop.getKvedCode());
        } else {
            ps.setNull(6, Types.VARCHAR);
        }

        int vehicleYear = 0;
        if (income instanceof com.taxcalc.model.VehicleTax vt) {
            vehicleYear = vt.getVehicleYear();
        }
        ps.setInt(7, vehicleYear);

        int saleNumber = 1;
        if (income instanceof com.taxcalc.model.PropertySaleIncome psi) {
            saleNumber = psi.getSaleNumberThisYear();
        }
        ps.setInt(8, saleNumber);
    }

    private Income mapRow(ResultSet rs) throws SQLException {
        String    type        = rs.getString("income_type");
        double    amount      = rs.getDouble("amount");
        String    dateStr     = rs.getString("income_date");
        LocalDate date        = dateStr != null ? LocalDate.parse(dateStr) : LocalDate.now();
        String    desc        = rs.getString("description");
        String    kved        = rs.getString("kved_code");
        int       vehicleYear = rs.getInt("vehicle_year");
        int       saleNumber  = rs.getInt("sale_number");

        Income income = IncomeTypeMapper.fromDbRow(type, amount, date, desc, kved, vehicleYear, saleNumber);
        income.setId(rs.getLong("id"));
        income.setPayerId(rs.getLong("payer_id"));
        return income;
    }
}