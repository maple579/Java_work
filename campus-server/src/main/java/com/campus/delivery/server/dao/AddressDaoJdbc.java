package com.campus.delivery.server.dao;

import com.campus.delivery.common.model.Address;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * 地址 DAO 的 JDBC 实现。
 */
public class AddressDaoJdbc implements AddressDao {

    private static final String BASE_SELECT =
            "SELECT a.id, a.user_id, a.contact_name, a.phone, a.node_id, a.detail, a.is_default, "
                    + "n.name AS node_name FROM addresses a JOIN map_nodes n ON a.node_id = n.id ";

    @Override
    public List<Address> listByUserId(Connection connection, long userId) throws SQLException {
        List<Address> addresses = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(
                BASE_SELECT + "WHERE a.user_id = ? ORDER BY a.is_default DESC, a.id")) {
            ps.setLong(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    addresses.add(mapRow(rs));
                }
            }
        }
        return addresses;
    }

    @Override
    public Optional<Address> findByIdAndUserId(Connection connection, long addressId, long userId) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(
                BASE_SELECT + "WHERE a.id = ? AND a.user_id = ?")) {
            ps.setLong(1, addressId);
            ps.setLong(2, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        }
    }

    private Address mapRow(ResultSet rs) throws SQLException {
        Address address = new Address();
        address.setId(rs.getLong("id"));
        address.setUserId(rs.getLong("user_id"));
        address.setContactName(rs.getString("contact_name"));
        address.setPhone(rs.getString("phone"));
        address.setNodeId(rs.getLong("node_id"));
        address.setDetail(rs.getString("detail"));
        address.setDefaultAddress(rs.getBoolean("is_default"));
        address.setNodeName(rs.getString("node_name"));
        return address;
    }
}
