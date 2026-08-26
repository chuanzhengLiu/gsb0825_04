package com.innflow.controller;

import com.innflow.exception.BusinessException;
import com.innflow.exception.NotFoundException;
import com.innflow.model.BookingStatus;
import com.innflow.model.Room;
import com.innflow.repository.BookingRepository;
import com.innflow.repository.RoomRepository;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/rooms")
public class RoomController {

    private final RoomRepository roomRepository;
    private final BookingRepository bookingRepository;

    public RoomController(RoomRepository roomRepository, BookingRepository bookingRepository) {
        this.roomRepository = roomRepository;
        this.bookingRepository = bookingRepository;
    }

    @GetMapping
    public List<Room> list() {
        return roomRepository.findAllByOrderByNameAsc();
    }

    @PostMapping
    public Room create(@Valid @RequestBody Room room) {
        room.setId(null);
        return roomRepository.save(room);
    }

    @PutMapping("/{id}")
    public Room update(@PathVariable Long id, @Valid @RequestBody Room req) {
        Room room = roomRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("房间不存在"));
        room.setName(req.getName());
        room.setType(req.getType());
        room.setFloor(req.getFloor());
        room.setPricePerNight(req.getPricePerNight());
        room.setCapacity(req.getCapacity());
        room.setMaintenance(req.isMaintenance());
        return roomRepository.save(room);
    }

    @DeleteMapping("/{id}")
    public void delete(@PathVariable Long id) {
        if (!roomRepository.existsById(id)) {
            throw new NotFoundException("房间不存在");
        }
        boolean hasUnfinished = bookingRepository.existsByRoomIdAndStatusIn(
                id, List.of(BookingStatus.CONFIRMED, BookingStatus.CHECKED_IN));
        if (hasUnfinished) {
            throw new BusinessException("该房间存在未结束订单，禁止删除");
        }
        roomRepository.deleteById(id);
    }
}
