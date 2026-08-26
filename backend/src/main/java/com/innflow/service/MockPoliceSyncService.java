package com.innflow.service;

import com.innflow.entity.Guest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.UUID;

/**
 * 公安旅业系统 Mock 实现：模拟网络推送并返回受理编号。
 * 正式上线时替换为真实 HTTP 客户端实现即可（接口已预留）。
 */
@Service
public class MockPoliceSyncService implements PoliceSyncService {

    private static final Logger log = LoggerFactory.getLogger(MockPoliceSyncService.class);

    @Override
    public SyncResult sync(Guest guest) {
        log.info("[MockPoliceSync] 推送入住人信息: name={}, idCard={}, orderId={}",
                guest.getName(), maskIdCard(guest.getIdCard()), guest.getOrderId());
        String ref = "LY" + System.currentTimeMillis() + "-" + UUID.randomUUID().toString().substring(0, 6);
        return SyncResult.ok(ref);
    }

    private String maskIdCard(String idCard) {
        if (idCard == null || idCard.length() < 8) {
            return "***";
        }
        return idCard.substring(0, 4) + "**********" + idCard.substring(idCard.length() - 4);
    }
}
