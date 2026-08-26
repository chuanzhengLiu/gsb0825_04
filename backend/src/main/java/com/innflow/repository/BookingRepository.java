package com.innflow.repository;

import com.innflow.domain.Booking;
import com.innflow.domain.BookingStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    /**
     * 查询与给定日期区间 [checkIn, checkOut) 存在重叠的同房间订单（用于冲突检测）。
     * 区间重叠条件：existing.check_in < :checkOut AND existing.check_out > :checkIn
     * 已取消订单不参与冲突判断。excludeId 用于更新场景排除自身。
     */
    @Query("""
            SELECT b FROM Booking b
            WHERE b.roomId = :roomId
              AND b.status <> com.innflow.domain.BookingStatus.CANCELLED
              AND (:excludeId IS NULL OR b.id <> :excludeId)
              AND b.checkIn < :checkOut
              AND b.checkOut > :checkIn
            """)
    List<Booking> findConflicts(@Param("roomId") Long roomId,
                                @Param("checkIn") LocalDate checkIn,
                                @Param("checkOut") LocalDate checkOut,
                                @Param("excludeId") Long excludeId);

    /** 查询与日期窗口有交集的全部有效订单（用于日历渲染）。 */
    @Query("""
            SELECT b FROM Booking b
            WHERE b.status <> com.innflow.domain.BookingStatus.CANCELLED
              AND b.checkIn < :to
              AND b.checkOut > :from
            """)
    List<Booking> findActiveInRange(@Param("from") LocalDate from, @Param("to") LocalDate to);

    List<Booking> findByStatus(BookingStatus status);
}
