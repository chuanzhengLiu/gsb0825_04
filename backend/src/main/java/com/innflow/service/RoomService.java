package com.innflow.service;

import com.innflow.common.ApiException;
import com.innflow.common.ConflictException;
import com.innflow.entity.BookingOrder;
import com.innflow.entity.Maintenance;
import com.innflow.entity.Room;
import com.innflow.entity.RoomType;
import com.innflow.repository.BookingOrderRepository;
import com.innflow.repository.MaintenanceRepository;
import com.innflow.repository.RoomRepository;
import com.innflow.repository.RoomTypeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class RoomService {

    private final RoomRepository roomRepository;
    private final RoomTypeRepository roomTypeRepository;
    private final MaintenanceRepository maintenanceRepository;
    private final BookingOrderRepository orderRepository;
    private final RoomNightService roomNightService;

    public RoomService(RoomRepository roomRepository, RoomTypeRepository roomTypeRepository,
                       MaintenanceRepository maintenanceRepository, BookingOrderRepository orderRepository,
                       RoomNightService roomNightService) {
        this.roomRepository = roomRepository;
        this.roomTypeRepository = roomTypeRepository;
        this.maintenanceRepository = maintenanceRepository;
        this.orderRepository = orderRepository;
        this.roomNightService = roomNightService;
    }

    // ---------------- 房型 ----------------

    public List<RoomType> listRoomTypes() {
        return roomTypeRepository.findAllByOrderByIdAsc();
    }

    @Transactional
    public RoomType saveRoomType(RoomType type) {
        if (type.getName() == null || type.getName().isBlank()) {
            throw ApiException.badRequest("房型名称不能为空");
        }
        if (type.getBasePrice() == null) {
            throw ApiException.badRequest("基准房价不能为空");
        }
        return roomTypeRepository.save(type);
    }

    // ---------------- 房间 ----------------

    public List<Room> listRooms(boolean includeInactive) {
        return includeInactive ? roomRepository.findAllByOrderByRoomNoAsc()
                : roomRepository.findByActiveTrueOrderByRoomNoAsc();
    }

    public Room getRoom(Long id) {
        return roomRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("房间不存在: " + id));
    }

    public RoomType getRoomType(Long id) {
        return roomTypeRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("房型不存在: " + id));
    }

    @Transactional
    public Room saveRoom(Room room) {
        if (room.getRoomNo() == null || room.getRoomNo().isBlank()) {
            throw ApiException.badRequest("房号不能为空");
        }
        if (room.getRoomTypeId() == null) {
            throw ApiException.badRequest("请选择房型");
        }
        getRoomType(room.getRoomTypeId());
        roomRepository.findByRoomNo(room.getRoomNo()).ifPresent(existing -> {
            if (room.getId() == null || !existing.getId().equals(room.getId())) {
                throw ApiException.conflict("房号已存在: " + room.getRoomNo());
            }
        });
        if (room.getActive() == null) {
            room.setActive(true);
        }
        return roomRepository.save(room);
    }

    // ---------------- 封房维护 ----------------

    public List<Maintenance> listMaintenances() {
        return maintenanceRepository.findByActiveTrueOrderByStartDateDesc();
    }

    /**
     * 创建封房维护记录。若维护期与已确认/在住订单冲突则拒绝（409）。
     */
    @Transactional
    public Maintenance createMaintenance(Maintenance maintenance) {
        Room room = getRoom(maintenance.getRoomId());
        if (maintenance.getStartDate() == null || maintenance.getEndDate() == null) {
            throw ApiException.badRequest("请选择维护起止日期");
        }
        if (maintenance.getEndDate().isBefore(maintenance.getStartDate())) {
            throw ApiException.badRequest("维护结束日期不能早于开始日期");
        }
        List<BookingOrder> conflicts = orderRepository.findConflicts(
                room.getId(), maintenance.getStartDate(), maintenance.getEndDate().plusDays(1), null);
        if (!conflicts.isEmpty()) {
            List<Map<String, Object>> details = new ArrayList<>();
            for (BookingOrder o : conflicts) {
                details.add(Map.of(
                        "type", "ORDER",
                        "orderId", o.getId(),
                        "orderNo", o.getOrderNo(),
                        "channel", o.getChannel(),
                        "guestName", o.getGuestName() == null ? "" : o.getGuestName(),
                        "checkInDate", o.getCheckInDate(),
                        "checkOutDate", o.getCheckOutDate(),
                        "message", "该房在维护期内已有订单 " + o.getOrderNo()));
            }
            throw new ConflictException("封房失败：维护期与 " + conflicts.size() + " 个已确认订单冲突", details);
        }
        maintenance.setActive(true);
        Maintenance saved = maintenanceRepository.save(maintenance);
        // 数据库层硬保证：维护期每一夜原子占用，与订单并发抢占时唯一键冲突 -> 409
        roomNightService.holdMaintenanceNights(saved);
        return saved;
    }

    @Transactional
    public Maintenance closeMaintenance(Long id) {
        Maintenance m = maintenanceRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("维护记录不存在"));
        m.setActive(false);
        Maintenance saved = maintenanceRepository.save(m);
        // 结束封房后释放房晚占用，房间立即可订
        roomNightService.releaseMaintenanceNights(saved.getId());
        return saved;
    }

    // ---------------- 组装辅助 ----------------

    public Map<Long, Room> roomMap() {
        Map<Long, Room> map = new HashMap<>();
        roomRepository.findAll().forEach(r -> map.put(r.getId(), r));
        return map;
    }

    public Map<Long, RoomType> roomTypeMap() {
        Map<Long, RoomType> map = new HashMap<>();
        roomTypeRepository.findAll().forEach(t -> map.put(t.getId(), t));
        return map;
    }
}
