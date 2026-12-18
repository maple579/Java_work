package com.campus.delivery.server.dao;

import com.campus.delivery.common.model.Merchant;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

/**
 * 商家 DAO 的 JDBC 实现。
 */
public class MerchantDaoJdbc implements MerchantDao {

    @Override
    public Optional<Merchant> findById(Connection connection, long merchantId) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(
                "SELECT id, user_id, shop_name, pickup_node_id, is_open FROM merchants WHERE id = ?")) {
            ps.setLong(1, merchantId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                Merchant merchant = new Merchant();
                merchant.setId(rs.getLong("user_id"));
                merchant.setMerchantId(rs.getLong("id"));
                merchant.setShopName(rs.getString("shop_name"));
                merchant.setPickupNodeId(rs.getLong("pickup_node_id"));
                merchant.setOpen(rs.getBoolean("is_open"));
                return Optional.of(merchant);
            }
        }
    }

    @Override
    public int updateShop(Connection connection, long merchantId, String shopName, boolean open) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(
                "UPDATE merchants SET shop_name = ?, is_open = ? WHERE id = ?")) {
            ps.setString(1, shopName);
            ps.setBoolean(2, open);
            ps.setLong(3, merchantId);
            return ps.executeUpdate();
        }
    }
}
