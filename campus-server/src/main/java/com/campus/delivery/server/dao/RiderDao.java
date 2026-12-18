package com.campus.delivery.server.dao;

import com.campus.delivery.common.model.Rider;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Optional;

/**
 * 骑手资料与在线状态 DAO。
 */
public interface RiderDao {

    Optional<Rider> findById(Connection connection, long riderId) throws SQLException;

    int updateOnline(Connection connection, long riderId, boolean online) throws SQLException;
}
