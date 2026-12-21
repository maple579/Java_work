package com.campus.server.auth;

import com.campus.common.dto.Requests.Empty;
import com.campus.common.dto.Requests.RegisterReq;
import com.campus.common.dto.MapData.MapNode;
import com.campus.common.model.Role;
import com.campus.common.protocol.ResultCode;
import com.campus.server.core.BizException;
import com.campus.server.core.Session;
import com.campus.server.db.Db;
import com.campus.server.log.OpLog;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

final class Registration {
    private Registration() {}

    static List<MapNode> pickupPoints(Session session, Empty req) throws SQLException {
        return Db.withConnection(Registration::pickupPoints);
    }

    // 孤立节点不能作为取餐点。注册时重新验证，不依赖客户端的选择列表。
    private static List<MapNode> pickupPoints(Connection conn) throws SQLException {
        String sql = """
                SELECT id, name, x, y FROM map_nodes n
                WHERE EXISTS (SELECT 1 FROM map_edges e WHERE e.from_node = n.id OR e.to_node = n.id)
                ORDER BY id
                """;
        List<MapNode> nodes = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                nodes.add(new MapNode(rs.getInt("id"), rs.getString("name"), rs.getDouble("x"), rs.getDouble("y")));
            }
        }
        return nodes;
    }

    static Empty create(Session session, RegisterReq req) throws SQLException {
        if (session.isLoggedIn()) throw invalid("请先退出当前账号");
        String username = clean(req.username());
        String displayName = clean(req.displayName());
        if (!username.matches("[\\p{L}\\p{N}_.-]{3,32}")) {
            throw invalid("账号需为 3～32 位，可使用中文、字母、数字、下划线、点和短横线");
        }
        if (displayName.isBlank() || displayName.length() > 32) throw invalid("昵称需为 1～32 个字符");
        if (req.password() == null || req.password().isBlank()
                || req.password().length() < 8 || req.password().length() > 128) {
            throw invalid("密码需为 8～128 个字符，不能全为空格");
        }
        if (req.role() == null) throw invalid("请选择身份");
        String shop = clean(req.shopName());
        if (req.role() == Role.MERCHANT && (shop.isBlank() || shop.length() > 64 || req.pickupNodeId() == null)) {
            throw invalid("请输入 1～64 个字符的店铺名并选择取餐点");
        }

        String hash = PasswordUtil.hash(req.password());
        Db.inTransaction(conn -> {
            long userId = insertUser(conn, username, displayName, req.role(), hash);
            if (req.role() == Role.MERCHANT) {
                insertShop(conn, userId, shop, req.pickupNodeId());
            }
            return null;
        });
        OpLog.record(username, "REGISTER", req.role().label() + "注册成功");
        return Empty.INSTANCE;
    }

    private static void insertShop(Connection conn, long userId, String name, int pickupId) throws SQLException {
        boolean found = false;
        for (MapNode node : pickupPoints(conn)) {
            if (node.id() == pickupId) {
                found = true;
                break;
            }
        }
        if (!found) throw invalid("取餐点不可用，请重新选择");

        String sql = "INSERT INTO shops (owner_id, name, pickup_node_id) VALUES (?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, userId);
            ps.setString(2, name);
            ps.setInt(3, pickupId);
            ps.executeUpdate();
        }
    }

    private static long insertUser(Connection conn, String username, String displayName,
                                   Role role, String hash) throws SQLException {
        String sql = "INSERT INTO users (username, password_hash, display_name, role, balance) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, username);
            ps.setString(2, hash);
            ps.setString(3, displayName);
            ps.setString(4, role.name());
            ps.setBigDecimal(5, role == Role.STUDENT ? new BigDecimal("100.00") : BigDecimal.ZERO);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (!keys.next()) throw new SQLException("未取得用户编号");
                return keys.getLong(1);
            }
        } catch (SQLException e) {
            // 由 users.username 唯一索引裁决同时提交的同名注册。
            if (e.getErrorCode() == 1062) throw invalid("账号已存在，请更换账号或直接登录");
            throw e;
        }
    }

    private static String clean(String text) {
        return text == null ? "" : text.strip();
    }

    private static BizException invalid(String message) {
        return new BizException(ResultCode.BAD_REQUEST, message);
    }
}
