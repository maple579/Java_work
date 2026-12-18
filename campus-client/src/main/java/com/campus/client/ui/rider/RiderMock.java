package com.campus.client.ui.rider;

import com.campus.client.net.MockTransport;
import com.campus.client.AppContext;
import com.campus.client.ui.merchant.MerchantMock;
import com.campus.common.dto.IdReq;
import com.campus.common.model.OrderStatus;
import com.campus.common.protocol.MessageType;

import java.util.Objects;

/** 骑手端假数据（负责人 D）：AVAILABLE_ORDERS、CLAIM_ORDER、MY_DELIVERIES、CONFIRM_DELIVERED。 */
public final class RiderMock {
    private RiderMock() {
    }

    public static void install(MockTransport mock) {
        mock.on(MessageType.AVAILABLE_ORDERS, req -> MerchantMock.orders().stream()
                .filter(o -> o.riderId() == null && o.status() == OrderStatus.WAITING_DELIVERY).toList());
        mock.on(MessageType.MY_DELIVERIES, req -> MerchantMock.orders().stream()
                .filter(o -> Objects.equals(o.riderId(), AppContext.currentUser().id())).toList());
        mock.on(MessageType.CLAIM_ORDER, (IdReq req) -> MerchantMock.change(mock, req.id(),
                OrderStatus.WAITING_DELIVERY, OrderStatus.DELIVERING, AppContext.currentUser().id()));
        mock.on(MessageType.CONFIRM_DELIVERED, (IdReq req) -> MerchantMock.change(mock, req.id(),
                OrderStatus.DELIVERING, OrderStatus.DELIVERED, AppContext.currentUser().id()));
    }
}
