package com.campus.delivery.server.dao;

import com.campus.delivery.common.model.Address;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/**
 * 收货地址 DAO。
 */
public interface AddressDao {

    List<Address> listByUserId(Connection connection, long userId) throws SQLException;

    Optional<Address> findByIdAndUserId(Connection connection, long addressId, long userId) throws SQLException;
}
