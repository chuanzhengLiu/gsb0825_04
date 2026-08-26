package com.innflow.service;

import com.innflow.entity.BookingOrder;
import com.innflow.entity.Maintenance;
import com.innflow.entity.RoomNight;
import com.innflow.repository.BookingOrderRepository;
import com.innflow.repository.MaintenanceRepository;
import com.innflow.repository.RoomNightRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.*;

/**
 * 并发撞单后读取冲突明细。
 * 唯一键冲突发生时原 Hibernate Session 已被标记为不可用（不得再 flush/query），
 * 因此用 REQUIRES_NEW 在独立新事务/新连接中读取——此时获胜事务已经提交
 * （InnoDB 下只有对方提交后并发 INSERT 才会收到 duplicate-key 错误），数据可见。
 */
@Component
public class NightConflictReader {

    private final RoomNightRepository nightRepository;
    private final BookingOrderRepository orderRepository;
    private final MaintenanceRepository maintenanceRepository;

    public NightConflictReader(RoomNightRepository nightRepository,
                               BookingOrderRepository orderRepository,
                               MaintenanceRepository maintenanceRepository) {
        this.nightRepository = nightRepository;
        this.orderRepository = orderRepository;
        this.maintenanceRepository = maintenanceRepository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW, readOnly = true)
    public List<Map<String, Object>> readConflicts(Long roomId, LocalDate from, LocalDate to,
                                                   Long selfRefId, boolean maintenanceMode) {
        List<Map<String, Object>> result = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (LocalDate d = from; d.isBefore(to); d = d.plusDays(1)) {
            for (RoomNight n : nightRepository.findByRoomIdAndNightDate(roomId, d)) {
                if (Objects.equals(n.getRefId(), selfRefId)) {
                    continue;
                }
                String key = n.getSourceType() + ":" + n.getRefId();
                if (!seen.add(key)) {
                    continue;
                }
                Map<String, Object> c = new LinkedHashMap<>();
                if (RoomNightService.SOURCE_ORDER.equals(n.getSourceType())) {
                    BookingOrder o = orderRepository.findById(n.getRefId()).orElse(null);
                    c.put("type", "ORDER");
                    c.put("orderId", n.getRefId());
                    c.put("orderNo", o == null ? "" : o.getOrderNo());
                    c.put("channel", o == null ? "" : o.getChannel());
                    c.put("guestName", o == null ? "" : o.getGuestName());
                    c.put("checkInDate", o == null ? null : o.getCheckInDate());
                    c.put("checkOutDate", o == null ? null : o.getCheckOutDate());
                    c.put("message", "与订单 " + (o == null ? "#" + n.getRefId() : o.getOrderNo())
                            + "（" + (o == null ? "" : OrderService.channelName(o.getChannel())) + "）入住日期冲突");
                } else {
                    Maintenance mnt = maintenanceRepository.findById(n.getRefId()).orElse(null);
                    c.put("type", "MAINTENANCE");
                    c.put("maintenanceId", n.getRefId());
                    c.put("startDate", mnt == null ? null : mnt.getStartDate());
                    c.put("endDate", mnt == null ? null : mnt.getEndDate());
                    c.put("reason", mnt == null ? "" : mnt.getReason());
                    c.put("message", "房间处于封房维护期："
                            + (mnt == null ? "" : mnt.getStartDate() + " 至 " + mnt.getEndDate()
                            + (mnt.getReason() == null ? "" : "（" + mnt.getReason() + "）")));
                }
                result.add(c);
            }
        }
        return result;
    }
}
