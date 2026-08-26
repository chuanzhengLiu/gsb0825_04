package com.innflow.controller;

import com.innflow.common.Result;
import com.innflow.entity.Room;
import com.innflow.entity.RoomType;
import com.innflow.repository.RoomTypeRepository;
import com.innflow.service.RoomService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/rooms")
@RequiredArgsConstructor
public class RoomController {

    private final RoomService roomService;
    private final RoomTypeRepository roomTypeRepository;

    @GetMapping
    public Result<List<Room>> list() {
        return Result.success(roomService.findAll());
    }

    @GetMapping("/{id}")
    public Result<Room> get(@PathVariable Long id) {
        return Result.success(roomService.findById(id));
    }

    @PostMapping
    public Result<Room> create(@RequestBody Room room) {
        room.setId(null);
        return Result.success(roomService.save(room));
    }

    @PutMapping("/{id}")
    public Result<Room> update(@PathVariable Long id, @RequestBody Room room) {
        room.setId(id);
        return Result.success(roomService.save(room));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        roomService.delete(id);
        return Result.success();
    }

    @GetMapping("/types")
    public Result<List<RoomType>> listTypes() {
        return Result.success(roomTypeRepository.findAll());
    }

    @PostMapping("/types")
    public Result<RoomType> createType(@RequestBody RoomType type) {
        type.setId(null);
        return Result.success(roomTypeRepository.save(type));
    }
}
