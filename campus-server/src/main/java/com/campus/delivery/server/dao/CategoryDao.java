package com.campus.delivery.server.dao;

import com.campus.delivery.common.model.Category;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/**
 * 商品分类 DAO。
 */
public interface CategoryDao {

    List<Category> listByMerchant(Connection connection, long merchantId) throws SQLException;

    Optional<Category> findById(Connection connection, long categoryId) throws SQLException;

    boolean existsByName(Connection connection, long merchantId, String name, Long excludeId) throws SQLException;

    long insert(Connection connection, Category category) throws SQLException;

    int update(Connection connection, Category category) throws SQLException;

    int delete(Connection connection, long categoryId, long merchantId) throws SQLException;

    long countProducts(Connection connection, long categoryId) throws SQLException;
}
