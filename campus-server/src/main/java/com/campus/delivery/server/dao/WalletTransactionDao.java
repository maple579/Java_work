package com.campus.delivery.server.dao;

import com.campus.delivery.common.enums.WalletBizType;
import com.campus.delivery.common.model.WalletTransaction;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;

/**
 * 钱包流水 DAO。
 */
public interface WalletTransactionDao {

    long insert(Connection connection, WalletTransaction transaction) throws SQLException;

    boolean existsByOrderAndType(Connection connection, long orderId, WalletBizType bizType) throws SQLException;

    BigDecimal sumByUserAndType(Connection connection, long userId, WalletBizType bizType) throws SQLException;
}
