package com.innflow.repository;

import com.innflow.entity.RoomNight;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface RoomNightRepository extends JpaRepository<RoomNight, Long> {

    List<RoomNight> findByRoomIdAndNightDate(Long roomId, LocalDate nightDate);

    void deleteBySourceTypeAndRefId(String sourceType, Long refId);
}
