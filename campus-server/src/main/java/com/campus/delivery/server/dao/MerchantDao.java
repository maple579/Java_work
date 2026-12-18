package com.campus.delivery.server.dao;

import com.campus.delivery.common.model.Merchant;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Optional;

/**
 * 商家店铺资料 DAO。
 */
public interface MerchantDao {

    Optional<Merchant> findById(Connection connection, long merchantId) throws SQLException;

    int updateShop(Connection connection, long merchantId, String shopName, boolean open) throws SQLException;
}
