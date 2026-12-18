package com.campus.delivery.server.dao;

import com.campus.delivery.common.model.Product;
import com.campus.delivery.server.db.JdbcSupport;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * 商品 DAO 的 JDBC 实现。库存扣减采用条件更新，便于事务内校验。
 */
public class ProductDaoJdbc implements ProductDao {

    private static final String BASE_SELECT =
            "SELECT p.id, p.merchant_id, p.category_id, p.name, p.price, p.stock, p.image_path, "
                    + "p.description, p.on_sale, p.created_at, p.updated_at, "
                    + "c.name AS category_name, m.shop_name AS merchant_name "
                    + "FROM products p "
                    + "JOIN categories c ON p.category_id = c.id "
                    + "JOIN merchants m ON p.merchant_id = m.id ";

    @Override
    public List<Product> listByMerchant(Connection connection, long merchantId) throws SQLException {
        List<Product> products = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(
                BASE_SELECT + "WHERE p.merchant_id = ? ORDER BY c.sort_order, p.category_id, p.id")) {
            ps.setLong(1, merchantId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    products.add(mapRow(rs));
                }
            }
        }
        return products;
    }

    @Override
    public List<Product> listAvailable(Connection connection) throws SQLException {
        List<Product> products = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(
                BASE_SELECT + "WHERE p.on_sale = 1 AND m.is_open = 1 ORDER BY p.merchant_id, c.sort_order, p.id")) {
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    products.add(mapRow(rs));
                }
            }
        }
        return products;
    }

    @Override
    public Optional<Product> findById(Connection connection, long productId) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(BASE_SELECT + "WHERE p.id = ?")) {
            ps.setLong(1, productId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        }
    }

    @Override
    public long insert(Connection connection, Product product) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(
                "INSERT INTO products (merchant_id, category_id, name, price, stock, image_path, description, on_sale) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
                Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, product.getMerchantId());
            ps.setLong(2, product.getCategoryId());
            ps.setString(3, product.getName());
            ps.setBigDecimal(4, product.getPrice());
            ps.setInt(5, product.getStock());
            ps.setString(6, product.getImagePath());
            ps.setString(7, product.getDescription());
            ps.setBoolean(8, product.isOnSale());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getLong(1);
                }
            }
        }
        throw new SQLException("创建商品失败，未返回主键");
    }

    @Override
    public int update(Connection connection, Product product) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(
                "UPDATE products SET category_id = ?, name = ?, price = ?, stock = ?, image_path = ?, "
                        + "description = ?, on_sale = ?, updated_at = CURRENT_TIMESTAMP "
                        + "WHERE id = ? AND merchant_id = ?")) {
            ps.setLong(1, product.getCategoryId());
            ps.setString(2, product.getName());
            ps.setBigDecimal(3, product.getPrice());
            ps.setInt(4, product.getStock());
            ps.setString(5, product.getImagePath());
            ps.setString(6, product.getDescription());
            ps.setBoolean(7, product.isOnSale());
            ps.setLong(8, product.getId());
            ps.setLong(9, product.getMerchantId());
            return ps.executeUpdate();
        }
    }

    @Override
    public int delete(Connection connection, long productId, long merchantId) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(
                "DELETE FROM products WHERE id = ? AND merchant_id = ?")) {
            ps.setLong(1, productId);
            ps.setLong(2, merchantId);
            return ps.executeUpdate();
        }
    }

    @Override
    public int setOnSale(Connection connection, long productId, long merchantId, boolean onSale) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(
                "UPDATE products SET on_sale = ?, updated_at = CURRENT_TIMESTAMP WHERE id = ? AND merchant_id = ?")) {
            ps.setBoolean(1, onSale);
            ps.setLong(2, productId);
            ps.setLong(3, merchantId);
            return ps.executeUpdate();
        }
    }

    @Override
    public int updateStock(Connection connection, long productId, long merchantId, int stock) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(
                "UPDATE products SET stock = ?, updated_at = CURRENT_TIMESTAMP WHERE id = ? AND merchant_id = ?")) {
            ps.setInt(1, stock);
            ps.setLong(2, productId);
            ps.setLong(3, merchantId);
            return ps.executeUpdate();
        }
    }

    @Override
    public int decreaseStock(Connection connection, long productId, int quantity) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(
                "UPDATE products SET stock = stock - ?, updated_at = CURRENT_TIMESTAMP WHERE id = ? AND stock >= ?")) {
            ps.setInt(1, quantity);
            ps.setLong(2, productId);
            ps.setInt(3, quantity);
            return ps.executeUpdate();
        }
    }

    @Override
    public int increaseStock(Connection connection, long productId, int quantity) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(
                "UPDATE products SET stock = stock + ?, updated_at = CURRENT_TIMESTAMP WHERE id = ?")) {
            ps.setInt(1, quantity);
            ps.setLong(2, productId);
            return ps.executeUpdate();
        }
    }

    private Product mapRow(ResultSet rs) throws SQLException {
        Product product = new Product();
        product.setId(rs.getLong("id"));
        product.setMerchantId(rs.getLong("merchant_id"));
        product.setCategoryId(rs.getLong("category_id"));
        product.setName(rs.getString("name"));
        product.setPrice(rs.getBigDecimal("price"));
        product.setStock(rs.getInt("stock"));
        product.setImagePath(rs.getString("image_path"));
        product.setDescription(rs.getString("description"));
        product.setOnSale(rs.getBoolean("on_sale"));
        product.setCreatedAt(JdbcSupport.getDateTime(rs, "created_at"));
        product.setUpdatedAt(JdbcSupport.getDateTime(rs, "updated_at"));
        product.setCategoryName(rs.getString("category_name"));
        product.setMerchantName(rs.getString("merchant_name"));
        return product;
    }
}
