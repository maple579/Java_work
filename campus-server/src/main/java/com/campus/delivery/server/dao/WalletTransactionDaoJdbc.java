package com.campus.delivery.server.dao;

import com.campus.delivery.common.enums.WalletBizType;
import com.campus.delivery.common.model.WalletTransaction;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;

/**
 * 钱包流水 DAO 的 JDBC 实现。
 */
public class WalletTransactionDaoJdbc implements WalletTransactionDao {

    @Override
    public long insert(Connection connection, WalletTransaction transaction) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(
                "INSERT INTO wallet_transactions (user_id, order_id, biz_type, amount, balance_after) "
                        + "VALUES (?, ?, ?, ?, ?)",
                Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, transaction.getUserId());
            if (transaction.getOrderId() == null) {
                ps.setNull(2, Types.BIGINT);
            } else {
                ps.setLong(2, transaction.getOrderId());
            }
            ps.setString(3, transaction.getBizType().name());
            ps.setBigDecimal(4, transaction.getAmount());
            ps.setBigDecimal(5, transaction.getBalanceAfter());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getLong(1);
                }
            }
        }
        throw new SQLException("创建钱包流水失败，未返回主键");
    }

    @Override
    public boolean existsByOrderAndType(Connection connection, long orderId, WalletBizType bizType) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(
                "SELECT 1 FROM wallet_transactions WHERE order_id = ? AND biz_type = ?")) {
            ps.setLong(1, orderId);
            ps.setString(2, bizType.name());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    @Override
    public BigDecimal sumByUserAndType(Connection connection, long userId, WalletBizType bizType) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(
                "SELECT COALESCE(SUM(amount), 0) FROM wallet_transactions WHERE user_id = ? AND biz_type = ?")) {
            ps.setLong(1, userId);
            ps.setString(2, bizType.name());
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getBigDecimal(1);
            }
        }
    }
}
