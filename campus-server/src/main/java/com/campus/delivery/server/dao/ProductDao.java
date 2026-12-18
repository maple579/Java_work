package com.campus.delivery.server.dao;

import com.campus.delivery.common.model.Product;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/**
 * 商品 DAO。
 */
public interface ProductDao {

    List<Product> listByMerchant(Connection connection, long merchantId) throws SQLException;

    List<Product> listAvailable(Connection connection) throws SQLException;

    Optional<Product> findById(Connection connection, long productId) throws SQLException;

    long insert(Connection connection, Product product) throws SQLException;

    int update(Connection connection, Product product) throws SQLException;

    int delete(Connection connection, long productId, long merchantId) throws SQLException;

    int setOnSale(Connection connection, long productId, long merchantId, boolean onSale) throws SQLException;

    int updateStock(Connection connection, long productId, long merchantId, int stock) throws SQLException;

    int decreaseStock(Connection connection, long productId, int quantity) throws SQLException;

    int increaseStock(Connection connection, long productId, int quantity) throws SQLException;
}
