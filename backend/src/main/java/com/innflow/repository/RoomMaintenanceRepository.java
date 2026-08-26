package com.innflow.repository;

import com.innflow.entity.RoomMaintenance;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.time.LocalDate;
import java.util.List;

@Repository
public interface RoomMaintenanceRepository extends JpaRepository<RoomMaintenance, Long> {

    @Query("SELECT m FROM RoomMaintenance m WHERE m.roomId = :roomId AND m.startDate <= :end AND m.endDate >= :start")
    List<RoomMaintenance> findOverlapping(@Param("roomId") Long roomId,
                                          @Param("start") LocalDate start,
                                          @Param("end") LocalDate end);

    List<RoomMaintenance> findByRoomId(Long roomId);
}
