package com.innflow.service;

import com.innflow.domain.Room;
import com.innflow.repository.RoomRepository;
import com.innflow.web.NotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class RoomService {

    private final RoomRepository roomRepository;

    public RoomService(RoomRepository roomRepository) {
        this.roomRepository = roomRepository;
    }

    @Transactional(readOnly = true)
    public List<Room> findAll() {
        return roomRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Room get(Long id) {
        return roomRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("房间不存在: id=" + id));
    }

    @Transactional
    public Room create(Room room) {
        room.setId(null);
        return roomRepository.save(room);
    }

    @Transactional
    public Room update(Long id, Room patch) {
        Room room = get(id);
        room.setName(patch.getName());
        room.setRoomType(patch.getRoomType());
        room.setPricePerNight(patch.getPricePerNight());
        room.setMaintenance(patch.isMaintenance());
        return roomRepository.save(room);
    }

    @Transactional
    public Room setMaintenance(Long id, boolean maintenance) {
        Room room = get(id);
        room.setMaintenance(maintenance);
        return roomRepository.save(room);
    }

    @Transactional
    public void delete(Long id) {
        if (!roomRepository.existsById(id)) {
            throw new NotFoundException("房间不存在: id=" + id);
        }
        roomRepository.deleteById(id);
    }
}
