package com.innflow.service;

import com.innflow.entity.Guest;

/**
 * 公安旅业系统对接接口（预留）。
 * 生产环境实现该接口调用各地旅业治安管理平台；当前提供 Mock 实现用于联调。
 */
public interface PoliceSyncService {

    SyncResult sync(Guest guest);

    record SyncResult(boolean success, String reference, String message) {
        public static SyncResult ok(String ref) {
            return new SyncResult(true, ref, "已成功推送至旅业治安管理系统");
        }

        public static SyncResult fail(String message) {
            return new SyncResult(false, null, message);
        }
    }
}
