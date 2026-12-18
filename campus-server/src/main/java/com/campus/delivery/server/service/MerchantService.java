package com.campus.delivery.server.service;

import com.campus.delivery.common.dto.ShopUpdateRequest;
import com.campus.delivery.common.exception.BusinessException;
import com.campus.delivery.common.model.Merchant;
import com.campus.delivery.common.protocol.ErrorCode;
import com.campus.delivery.server.dao.MerchantDao;
import com.campus.delivery.server.dao.MerchantDaoJdbc;
import com.campus.delivery.server.db.Db;

/**
 * 商家店铺资料与营业状态管理（D01）。
 */
public class MerchantService {

    private final MerchantDao merchantDao = new MerchantDaoJdbc();

    public Merchant getShop(long merchantId) {
        return Db.read(connection -> merchantDao.findById(connection, merchantId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "商家不存在")));
    }

    public Merchant updateShop(long merchantId, ShopUpdateRequest request) {
        if (request == null) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST);
        }
        String shopName = request.shopName == null ? "" : request.shopName.trim();
        if (shopName.isEmpty() || shopName.length() > 100) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED, "店铺名称不能为空且不超过 100 字");
        }
        return Db.inTransaction(connection -> {
            int updated = merchantDao.updateShop(connection, merchantId, shopName, request.open);
            if (updated == 0) {
                throw new BusinessException(ErrorCode.NOT_FOUND, "商家不存在");
            }
            return merchantDao.findById(connection, merchantId)
                    .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "商家不存在"));
        });
    }
}
