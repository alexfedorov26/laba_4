package org.atv.club.repository;

import org.atv.club.exception.DataAccessException;
import org.atv.club.exception.DuplicateATVException;
import org.atv.club.model.*;
import java.io.InputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

// Все SQL-запросы находятся в репозитории, а не в контроллере.
public class ATVRepository {
    private final String url;

    public ATVRepository(String url) {
        this.url = url;
    }

    private Connection connect() throws SQLException {
        return DriverManager.getConnection(url, "sa", "");
    }

    public void initDatabase() {
        try (InputStream input = getClass().getResourceAsStream("/schema.sql");
             Connection connection = connect()) {
            if (input == null) throw new IOException("schema.sql не найден");
            String schema = new String(input.readAllBytes(), StandardCharsets.UTF_8);
            for (String sql : schema.split(";")) {
                if (!sql.isBlank()) {
                    try (PreparedStatement ps = connection.prepareStatement(sql)) {
                        ps.execute();
                    }
                }
            }
        } catch (SQLException | IOException e) {
            throw new DataAccessException("Не удалось создать базу данных: " + e.getMessage(), e);
        }
    }

    public void save(String email, ATV atv) throws DuplicateATVException {
        String sql = "INSERT INTO rentals(email, phone, atv_name, owner_name, rental_type, tariff, "
                + "base_price, licenses, balance, promo_code, promo_discount, promo_expiration) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection connection = connect()) {
            connection.setAutoCommit(false);
            try (PreparedStatement ps = connection.prepareStatement(sql)) {
                ps.setString(1, email);
                ps.setString(2, atv.getPhone());
                ps.setString(3, atv.getName());
                ps.setString(4, atv.getOwnerName());
                boolean corporate = atv instanceof CorporateATV;
                ps.setString(5, corporate ? "CORPORATE" : "PERSONAL");
                ps.setString(6, atv.getTariff());
                ps.setDouble(7, atv.getBasePrice());
                ps.setInt(8, corporate ? ((CorporateATV) atv).getActiveLicensesCount() : 1);
                ps.setDouble(9, atv.getBalance());
                PromoCode promo = atv.getPromoCode();
                if (promo == null) {
                    ps.setNull(10, Types.VARCHAR);
                    ps.setNull(11, Types.DOUBLE);
                    ps.setNull(12, Types.DATE);
                } else {
                    ps.setString(10, promo.getCode());
                    ps.setDouble(11, promo.getDiscount());
                    ps.setDate(12, Date.valueOf(promo.getExpirationDate()));
                }
                ps.executeUpdate();
                String gearSql = "INSERT INTO gear(rental_email, gear_name, price, hours, expiration_date) VALUES (?, ?, ?, ?, ?)";
                try (PreparedStatement gs = connection.prepareStatement(gearSql)) {
                    for (ProtectiveGear gear : atv.getAppliedOptions()) {
                        gs.setString(1, email);
                        gs.setString(2, gear.getName());
                        gs.setDouble(3, gear.getPrice());
                        gs.setInt(4, gear.getHours());
                        gs.setDate(5, Date.valueOf(gear.getExpirationDate()));
                        gs.executeUpdate();
                    }
                }
                connection.commit();
            } catch (SQLException e) {
                connection.rollback();
                if ("23505".equals(e.getSQLState())) {
                    throw new DuplicateATVException("Email уже зарегистрирован: " + email);
                }
                throw e;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Ошибка сохранения: " + e.getMessage(), e);
        }
    }

    public ATV findByEmail(String email) {
        String sql = "SELECT * FROM rentals WHERE email = ?";
        try (Connection connection = connect();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, email);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(connection, rs) : null;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Ошибка поиска: " + e.getMessage(), e);
        }
    }

    public List<ATV> findAll() {
        List<ATV> result = new ArrayList<>();
        try (Connection connection = connect();
             PreparedStatement ps = connection.prepareStatement("SELECT * FROM rentals ORDER BY email");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) result.add(mapRow(connection, rs));
            return result;
        } catch (SQLException e) {
            throw new DataAccessException("Ошибка чтения базы: " + e.getMessage(), e);
        }
    }

    private ATV mapRow(Connection connection, ResultSet rs) throws SQLException {
        String name = rs.getString("atv_name");
        String owner = rs.getString("owner_name");
        double price = rs.getDouble("base_price");
        String tariff = rs.getString("tariff");
        ATV atv;
        if ("CORPORATE".equals(rs.getString("rental_type"))) {
            atv = new CorporateATV(name, owner, price, tariff, rs.getInt("licenses"));
        } else {
            atv = new PersonalATV(name, owner, price, tariff);
        }
        atv.setEmail(rs.getString("email"));
        atv.setPhone(rs.getString("phone"));
        atv.setBalance(rs.getDouble("balance"));
        atv.setPaid(rs.getBoolean("paid"));
        if (rs.getString("promo_code") != null) {
            atv.setPromoCode(new PromoCode(rs.getString("promo_code"), rs.getDouble("promo_discount"),
                    rs.getDate("promo_expiration").toLocalDate()));
        }
        try (PreparedStatement ps = connection.prepareStatement("SELECT * FROM gear WHERE rental_email = ? ORDER BY id")) {
            ps.setString(1, atv.getEmail());
            try (ResultSet gs = ps.executeQuery()) {
                while (gs.next()) {
                    atv.addGear(new ProtectiveGear(gs.getString("gear_name"), gs.getDouble("price"),
                            gs.getInt("hours"), gs.getDate("expiration_date").toLocalDate()));
                }
            }
        }
        return atv;
    }

    // Баланс и статус меняются одним SQL-запросом.
    public boolean markPaid(String email, double amount) {
        String sql = "UPDATE rentals SET balance = ROUND(balance - ?, 2), paid = TRUE, paid_amount = ? "
                + "WHERE email = ? AND paid = FALSE AND balance >= ?";
        try (Connection connection = connect();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setDouble(1, amount);
            ps.setDouble(2, amount);
            ps.setString(3, email);
            ps.setDouble(4, amount);
            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            throw new DataAccessException("Ошибка оплаты: " + e.getMessage(), e);
        }
    }
}
