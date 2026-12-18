package com.campus.delivery.server.dao;

import com.campus.delivery.common.model.Rider;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

/**
 * 骑手 DAO 的 JDBC 实现。
 */
public class RiderDaoJdbc implements RiderDao {

    @Override
    public Optional<Rider> findById(Connection connection, long riderId) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(
                "SELECT id, user_id, online FROM riders WHERE id = ?")) {
            ps.setLong(1, riderId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                Rider rider = new Rider();
                rider.setId(rs.getLong("user_id"));
                rider.setRiderId(rs.getLong("id"));
                rider.setOnline(rs.getBoolean("online"));
                return Optional.of(rider);
            }
        }
    }

    @Override
    public int updateOnline(Connection connection, long riderId, boolean online) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(
                "UPDATE riders SET online = ? WHERE id = ?")) {
            ps.setBoolean(1, online);
            ps.setLong(2, riderId);
            return ps.executeUpdate();
        }
    }
}
