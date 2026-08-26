package com.innflow.repository;

import com.innflow.entity.BookingOrder;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface BookingOrderRepository extends JpaRepository<BookingOrder, Long> {

    Optional<BookingOrder> findByOrderNo(String orderNo);

    List<BookingOrder> findAllByOrderByCreatedAtDesc();

    /**
     * 房态冲突检测核心查询：同一房间、状态为已确认/入住中的订单，
   * 夜区间 [checkInDate, checkOutDate) 与新区间 [in, out) 存在重叠。
     * 重叠条件（半开区间）：已存在.checkIn < 新.out 且 已存在.checkOut > 新.in
     */
    @Query("select o from BookingOrder o where o.roomId = :roomId " +
            "and o.status in ('CONFIRMED','CHECKED_IN') " +
            "and o.checkInDate < :checkOut and o.checkOutDate > :checkIn " +
            "and (:excludeId is null or o.id <> :excludeId) " +
            "order by o.checkInDate asc")
    List<BookingOrder> findConflicts(@Param("roomId") Long roomId,
                                     @Param("checkIn") LocalDate checkIn,
                                     @Param("checkOut") LocalDate checkOut,
                                     @Param("excludeId") Long excludeId);

    /**
     * 日历查询：日期区间内占用房间的订单（夜区间与查询区间相交）。
     */
    @Query("select o from BookingOrder o where o.status in ('CONFIRMED','CHECKED_IN') " +
            "and o.checkInDate < :rangeEnd and o.checkOutDate > :rangeStart " +
            "order by o.checkInDate asc")
    List<BookingOrder> findOccupyingInRange(@Param("rangeStart") LocalDate rangeStart,
                                            @Param("rangeEnd") LocalDate rangeEnd);

    List<BookingOrder> findByRoomIdAndStatusInOrderByCheckInDateAsc(Long roomId, List<String> statuses);

    @Query("select o from BookingOrder o where o.status <> 'CANCELLED' " +
            "and o.checkInDate >= :from and o.checkInDate < :to order by o.checkInDate asc")
    List<BookingOrder> findForStats(@Param("from") LocalDate from, @Param("to") LocalDate to);

    /** 收入统计：区间内有入住夜的所有未取消订单（含已退房） */
    @Query("select o from BookingOrder o where o.status <> 'CANCELLED' " +
            "and o.checkInDate < :rangeEnd and o.checkOutDate > :rangeStart order by o.checkInDate asc")
    List<BookingOrder> findRevenueInRange(@Param("rangeStart") LocalDate rangeStart,
                                          @Param("rangeEnd") LocalDate rangeEnd);

    List<BookingOrder> findByStatusOrderByCheckInDateAsc(String status);

    List<BookingOrder> findByRoomIdAndStatusNotOrderByCheckOutDateDesc(Long roomId, String status);
}
