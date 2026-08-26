package com.innflow.repository;

import com.innflow.model.Booking;
import com.innflow.model.BookingStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface BookingRepository extends JpaRepository<Booking, Long>, JpaSpecificationExecutor<Booking> {

    @Query("select b from Booking b where b.room.id = :roomId and b.status <> com.innflow.model.BookingStatus.CANCELLED " +
            "and b.checkInDate < :checkOut and b.checkOutDate > :checkIn")
    List<Booking> findOverlapping(@Param("roomId") Long roomId,
                                  @Param("checkIn") LocalDate checkIn,
                                  @Param("checkOut") LocalDate checkOut);

    @Query("select b from Booking b where b.room.id = :roomId and b.status in :statuses " +
            "and b.checkInDate < :end and b.checkOutDate > :start")
    List<Booking> findCovering(@Param("roomId") Long roomId,
                               @Param("statuses") List<BookingStatus> statuses,
                               @Param("start") LocalDate start,
                               @Param("end") LocalDate end);

    @Query("select b from Booking b where b.status <> com.innflow.model.BookingStatus.CANCELLED " +
            "and b.checkInDate < :end and b.checkOutDate > :start")
    List<Booking> findActiveInRange(@Param("start") LocalDate start, @Param("end") LocalDate end);

    boolean existsByRoomIdAndStatusIn(Long roomId, List<BookingStatus> statuses);
}
