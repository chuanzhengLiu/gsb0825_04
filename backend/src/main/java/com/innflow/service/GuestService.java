package com.innflow.service;

import com.innflow.common.ApiException;
import com.innflow.entity.BookingOrder;
import com.innflow.entity.Guest;
import com.innflow.entity.Room;
import com.innflow.repository.GuestRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

@Service
public class GuestService {

    private final GuestRepository guestRepository;
    private final OrderService orderService;
    private final RoomService roomService;
    private final PoliceSyncService policeSyncService;

    public GuestService(GuestRepository guestRepository,
                        OrderService orderService,
                        RoomService roomService,
                        PoliceSyncService policeSyncService) {
        this.guestRepository = guestRepository;
        this.orderService = orderService;
        this.roomService = roomService;
        this.policeSyncService = policeSyncService;
    }

    /** 入住人登记 */
    @Transactional
    public Guest register(Guest guest) {
        if (guest.getOrderId() == null) {
            throw ApiException.badRequest("请选择关联订单");
        }
        BookingOrder order = orderService.getOrder(guest.getOrderId());
        if (guest.getName() == null || guest.getName().isBlank()) {
            throw ApiException.badRequest("请填写入住人姓名");
        }
        if (guest.getPrimary() == null) {
            guest.setPrimary(true);
        }
        guest.setPoliceSynced(false);
        guest.setCreatedAt(LocalDateTime.now());
        if ("CHECKED_IN".equals(order.getStatus()) && guest.getCheckInTime() == null) {
            guest.setCheckInTime(LocalDateTime.now());
        }
        return guestRepository.save(guest);
    }

    /** 推送公安旅业系统（接口预留，当前为 Mock） */
    @Transactional
    public Guest syncPolice(Long guestId) {
        Guest guest = guestRepository.findById(guestId)
                .orElseThrow(() -> ApiException.notFound("入住人登记不存在"));
        PoliceSyncService.SyncResult result = policeSyncService.sync(guest);
        guest.setPoliceSynced(result.success());
        guest.setPoliceSyncMsg(result.message() + (result.reference() == null ? "" : "（受理编号：" + result.reference() + "）"));
        return guestRepository.save(guest);
    }

    /** 列表（含订单/房间信息） */
    public List<Map<String, Object>> list() {
        List<Guest> guests = guestRepository.findAllByOrderByCreatedAtDesc();
        Map<Long, Room> rooms = roomService.roomMap();
        List<Map<String, Object>> result = new ArrayList<>();
        for (Guest g : guests) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", g.getId());
            m.put("orderId", g.getOrderId());
            m.put("name", g.getName());
            m.put("phone", g.getPhone());
            m.put("idCard", maskIdCard(g.getIdCard()));
            m.put("gender", g.getGender());
            m.put("primary", g.getPrimary());
            m.put("checkInTime", g.getCheckInTime());
            m.put("checkOutTime", g.getCheckOutTime());
            m.put("policeSynced", g.getPoliceSynced());
            m.put("policeSyncMsg", g.getPoliceSyncMsg());
            m.put("createdAt", g.getCreatedAt());
            try {
                BookingOrder order = orderService.getOrder(g.getOrderId());
                m.put("orderNo", order.getOrderNo());
                m.put("checkInDate", order.getCheckInDate());
                m.put("checkOutDate", order.getCheckOutDate());
                Room room = rooms.get(order.getRoomId());
                m.put("roomNo", room == null ? "" : room.getRoomNo());
            } catch (ApiException ignored) {
                m.put("orderNo", "订单已删除");
            }
            result.add(m);
        }
        return result;
    }

    public List<Guest> listByOrder(Long orderId) {
        return guestRepository.findByOrderIdOrderByIdAsc(orderId);
    }

    private String maskIdCard(String idCard) {
        if (idCard == null || idCard.isBlank()) {
            return "";
        }
        if (idCard.length() < 8) {
            return idCard;
        }
        return idCard.substring(0, 4) + "**********" + idCard.substring(idCard.length() - 4);
    }
}
