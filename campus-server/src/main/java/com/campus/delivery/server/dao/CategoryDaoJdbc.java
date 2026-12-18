package com.campus.delivery.server.dao;

import com.campus.delivery.common.model.Category;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * 分类 DAO 的 JDBC 实现。
 */
public class CategoryDaoJdbc implements CategoryDao {

    @Override
    public List<Category> listByMerchant(Connection connection, long merchantId) throws SQLException {
        List<Category> categories = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(
                "SELECT id, merchant_id, name, sort_order FROM categories WHERE merchant_id = ? ORDER BY sort_order, id")) {
            ps.setLong(1, merchantId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    categories.add(mapRow(rs));
                }
            }
        }
        return categories;
    }

    @Override
    public Optional<Category> findById(Connection connection, long categoryId) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(
                "SELECT id, merchant_id, name, sort_order FROM categories WHERE id = ?")) {
            ps.setLong(1, categoryId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        }
    }

    @Override
    public boolean existsByName(Connection connection, long merchantId, String name, Long excludeId) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(
                "SELECT 1 FROM categories WHERE merchant_id = ? AND name = ? AND id <> ?")) {
            ps.setLong(1, merchantId);
            ps.setString(2, name);
            ps.setLong(3, excludeId == null ? -1L : excludeId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    @Override
    public long insert(Connection connection, Category category) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(
                "INSERT INTO categories (merchant_id, name, sort_order) VALUES (?, ?, ?)",
                Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, category.getMerchantId());
            ps.setString(2, category.getName());
            ps.setInt(3, category.getSortOrder());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getLong(1);
                }
            }
        }
        throw new SQLException("创建分类失败，未返回主键");
    }

    @Override
    public int update(Connection connection, Category category) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(
                "UPDATE categories SET name = ?, sort_order = ? WHERE id = ? AND merchant_id = ?")) {
            ps.setString(1, category.getName());
            ps.setInt(2, category.getSortOrder());
            ps.setLong(3, category.getId());
            ps.setLong(4, category.getMerchantId());
            return ps.executeUpdate();
        }
    }

    @Override
    public int delete(Connection connection, long categoryId, long merchantId) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(
                "DELETE FROM categories WHERE id = ? AND merchant_id = ?")) {
            ps.setLong(1, categoryId);
            ps.setLong(2, merchantId);
            return ps.executeUpdate();
        }
    }

    @Override
    public long countProducts(Connection connection, long categoryId) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(
                "SELECT COUNT(*) FROM products WHERE category_id = ?")) {
            ps.setLong(1, categoryId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getLong(1);
            }
        }
    }

    private Category mapRow(ResultSet rs) throws SQLException {
        return new Category(rs.getLong("id"), rs.getLong("merchant_id"),
                rs.getString("name"), rs.getInt("sort_order"));
    }
}
