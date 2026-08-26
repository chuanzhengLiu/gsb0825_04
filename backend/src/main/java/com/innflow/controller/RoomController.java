package com.innflow.controller;

import com.innflow.entity.Room;
import com.innflow.entity.RoomType;
import com.innflow.service.RoomService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class RoomController {

    private final RoomService roomService;

    public RoomController(RoomService roomService) {
        this.roomService = roomService;
    }

    // ---------------- 房型 ----------------

    @GetMapping("/room-types")
    public List<RoomType> roomTypes() {
        return roomService.listRoomTypes();
    }

    @PostMapping("/room-types")
    public RoomType createRoomType(@RequestBody RoomType type, HttpServletRequest request) {
        CurrentUserUtil.requireManager(request);
        type.setId(null);
        return roomService.saveRoomType(type);
    }

    @PutMapping("/room-types/{id}")
    public RoomType updateRoomType(@PathVariable Long id, @RequestBody RoomType type,
                                   HttpServletRequest request) {
        CurrentUserUtil.requireManager(request);
        type.setId(id);
        return roomService.saveRoomType(type);
    }

    // ---------------- 房间 ----------------

    @GetMapping("/rooms")
    public List<Room> rooms(@RequestParam(required = false, defaultValue = "false") boolean includeInactive) {
        return roomService.listRooms(includeInactive);
    }

    @PostMapping("/rooms")
    public Room createRoom(@RequestBody Room room, HttpServletRequest req) {
        CurrentUserUtil.requireManager(req);
        room.setId(null);
        return roomService.saveRoom(room);
    }

    @PutMapping("/rooms/{id}")
    public Room updateRoom(@PathVariable Long id, @RequestBody Room room, HttpServletRequest req) {
        CurrentUserUtil.requireManager(req);
        room.setId(id);
        return roomService.saveRoom(room);
    }

    // ---------------- 封房维护 ----------------

    @GetMapping("/maintenances")
    public List<Map<String, Object>> maintenances() {
        return roomService.listMaintenances().stream().map(m -> {
            Map<String, Object> map = new java.util.LinkedHashMap<>();
            map.put("id", m.getId());
            map.put("roomId", m.getRoomId());
            map.put("startDate", m.getStartDate());
            map.put("endDate", m.getEndDate());
            map.put("reason", m.getReason());
            map.put("active", m.getActive());
            map.put("createdAt", m.getCreatedAt());
            Room room = roomService.getRoom(m.getRoomId());
            map.put("roomNo", room.getRoomNo());
            return map;
        }).toList();
    }

    @PostMapping("/maintenances")
    public Object createMaintenance(@RequestBody MaintenanceBody body, HttpServletRequest req) {
        var manager = CurrentUserUtil.requireManager(req);
        com.innflow.entity.Maintenance m = new com.innflow.entity.Maintenance();
        m.setRoomId(body.roomId);
        m.setStartDate(body.startDate);
        m.setEndDate(body.endDate);
        m.setReason(body.reason);
        m.setCreatedBy(manager.id());
        return roomService.createMaintenance(m);
    }

    @PatchMapping("/maintenances/{id}/close")
    public Object closeMaintenance(@PathVariable Long id, HttpServletRequest req) {
        CurrentUserUtil.requireManager(req);
        return roomService.closeMaintenance(id);
    }

    public static class MaintenanceBody {
        public Long roomId;
        public java.time.LocalDate startDate;
        public java.time.LocalDate endDate;
        public String reason;
    }
}
