package com.innflow.repository;

import com.innflow.common.Enums;
import com.innflow.entity.Booking;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface BookingRepository extends JpaRepository<Booking, Long> {

    Optional<Booking> findByOrderNo(String orderNo);

    @Query("SELECT b FROM Booking b WHERE b.roomId = :roomId AND b.status IN :statuses " +
           "AND b.checkInDate < :checkOut AND b.checkOutDate > :checkIn " +
           "AND (:excludeId IS NULL OR b.id <> :excludeId)")
    List<Booking> findConflicts(@Param("roomId") Long roomId,
                                @Param("checkIn") LocalDate checkIn,
                                @Param("checkOut") LocalDate checkOut,
                                @Param("statuses") List<Enums.BookingStatus> statuses,
                                @Param("excludeId") Long excludeId);

    @Query("SELECT b FROM Booking b WHERE b.roomId IN :roomIds AND b.checkInDate <= :end " +
           "AND b.checkOutDate >= :start ORDER BY b.checkInDate ASC")
    List<Booking> findByRoomIdsAndDateRange(@Param("roomIds") List<Long> roomIds,
                                            @Param("start") LocalDate start,
                                            @Param("end") LocalDate end);

    List<Booking> findByStatus(Enums.BookingStatus status);

    @Query("SELECT b FROM Booking b WHERE b.checkInDate BETWEEN :start AND :end OR b.checkOutDate BETWEEN :start AND :end")
    List<Booking> findInDateRange(@Param("start") LocalDate start, @Param("end") LocalDate end);

    @Query("SELECT b FROM Booking b WHERE b.channel = :channel AND b.checkInDate BETWEEN :start AND :end")
    List<Booking> findByChannelAndDateRange(@Param("channel") Enums.Channel channel,
                                            @Param("start") LocalDate start,
                                            @Param("end") LocalDate end);

    boolean existsByRoomIdAndStatusInAndCheckInDateBeforeAndCheckOutDateAfter(
            Long roomId, List<Enums.BookingStatus> statuses, LocalDate checkOut, LocalDate checkIn);
}
