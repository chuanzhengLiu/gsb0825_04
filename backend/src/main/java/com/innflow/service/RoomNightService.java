package com.innflow.service;

import com.innflow.common.ConflictException;
import com.innflow.entity.BookingOrder;
import com.innflow.entity.Maintenance;
import com.innflow.entity.RoomNight;
import com.innflow.repository.RoomNightRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 房晚占用服务：以 (room_id, night_date) 数据库唯一约束作为防超卖的最终硬保证。
 * 调用方在同一数据库事务内先做预检再调用本服务；即使预检在并发下漏判，
 * 唯一键也会让重复占用的事务插入失败，由这里转成 409 冲突异常并整体回滚。
 */
@Service
public class RoomNightService {

    public static final String SOURCE_ORDER = "ORDER";
    public static final String SOURCE_MAINTENANCE = "MAINTENANCE";

    private final RoomNightRepository nightRepository;
    private final NightConflictReader conflictReader;

    public RoomNightService(RoomNightRepository nightRepository, NightConflictReader conflictReader) {
        this.nightRepository = nightRepository;
        this.conflictReader = conflictReader;
    }

    /**
     * 原子占用订单夜区间 [checkInDate, checkOutDate)。并发撞单时唯一键冲突 -> 409。
     */
    @Transactional
    public void holdOrderNights(BookingOrder order) {
        List<RoomNight> nights = new ArrayList<>();
        for (LocalDate d = order.getCheckInDate(); d.isBefore(order.getCheckOutDate()); d = d.plusDays(1)) {
            RoomNight n = new RoomNight();
            n.setRoomId(order.getRoomId());
            n.setNightDate(d);
            n.setSourceType(SOURCE_ORDER);
            n.setRefId(order.getId());
            nights.add(n);
        }
        try {
            nightRepository.saveAll(nights);
            // 立即 flush，确保唯一键冲突在当前事务内触发，而非拖到提交时
            nightRepository.flush();
        } catch (DataIntegrityViolationException e) {
            if (isUniqueViolation(e)) {
                // 唯一键冲突后当前 Session 不可再用，冲突明细在独立新事务中读取
                List<Map<String, Object>> conflicts = conflictReader.readConflicts(
                        order.getRoomId(), order.getCheckInDate(), order.getCheckOutDate(),
                        order.getId(), false);
                throw new ConflictException(
                        "下单失败：该房在所选日期内已被其他渠道/订单占用（并发冲突，已被数据库拦截）",
                        conflicts);
            }
            throw e;
        }
    }

    /**
     * 原子占用封房维护夜区间（闭区间，维护当天整天不可订）。并发重复封房/与订单抢占 -> 409。
     */
    @Transactional
    public void holdMaintenanceNights(Maintenance m) {
        List<RoomNight> nights = new ArrayList<>();
        for (LocalDate d = m.getStartDate(); !d.isAfter(m.getEndDate()); d = d.plusDays(1)) {
            RoomNight n = new RoomNight();
            n.setRoomId(m.getRoomId());
            n.setNightDate(d);
            n.setSourceType(SOURCE_MAINTENANCE);
            n.setRefId(m.getId());
            nights.add(n);
        }
        try {
            nightRepository.saveAll(nights);
            nightRepository.flush();
        } catch (DataIntegrityViolationException e) {
            if (isUniqueViolation(e)) {
                List<Map<String, Object>> conflicts = conflictReader.readConflicts(
                        m.getRoomId(), m.getStartDate(), m.getEndDate().plusDays(1),
                        m.getId(), true);
                throw new ConflictException(
                        "封房失败：维护期内房间已被订单占用或已存在封房记录（并发冲突，已被数据库拦截）",
                        conflicts);
            }
            throw e;
        }
    }

    @Transactional
    public void releaseOrderNights(Long orderId) {
        nightRepository.deleteBySourceTypeAndRefId(SOURCE_ORDER, orderId);
        nightRepository.flush();
    }

    @Transactional
    public void releaseMaintenanceNights(Long maintenanceId) {
        nightRepository.deleteBySourceTypeAndRefId(SOURCE_MAINTENANCE, maintenanceId);
        nightRepository.flush();
    }

    private boolean isUniqueViolation(Throwable e) {
        while (e != null) {
            String msg = e.getMessage();
            if (msg != null && (msg.contains("Duplicate entry")
                    || msg.contains("UNIQUE") || msg.contains("unique")
                    || msg.contains("uk_room_night") || msg.contains("UK_ROOM_NIGHT")
                    || msg.contains("Unique index") || msg.contains("Duplicate key"))) {
                return true;
            }
            e = e.getCause();
        }
        return false;
    }
}
