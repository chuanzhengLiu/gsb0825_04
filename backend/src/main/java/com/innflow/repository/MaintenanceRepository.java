package com.innflow.repository;

import com.innflow.entity.Maintenance;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface MaintenanceRepository extends JpaRepository<Maintenance, Long> {

    List<Maintenance> findByActiveTrueOrderByStartDateDesc();

    /**
     * 查询某房间在 [rangeStart, rangeEnd] 区间内生效的封房记录（维护期为闭区间）。
     */
    @Query("select m from Maintenance m where m.active = true and m.roomId = :roomId " +
            "and m.startDate <= :rangeEnd and m.endDate >= :rangeStart order by m.startDate asc")
    List<Maintenance> findActiveInRange(@Param("roomId") Long roomId,
                                        @Param("rangeStart") LocalDate rangeStart,
                                        @Param("rangeEnd") LocalDate rangeEnd);

    @Query("select m from Maintenance m where m.active = true " +
            "and m.startDate <= :rangeEnd and m.endDate >= :rangeStart order by m.startDate asc")
    List<Maintenance> findAllActiveInRange(@Param("rangeStart") LocalDate rangeStart,
                                           @Param("rangeEnd") LocalDate rangeEnd);
}
