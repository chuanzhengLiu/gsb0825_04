package com.innflow.service;

import com.innflow.common.Enums;
import com.innflow.dto.DashboardStats;
import com.innflow.entity.Booking;
import com.innflow.entity.CleaningTask;
import com.innflow.entity.Room;
import com.innflow.entity.RoomException;
import com.innflow.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class DashboardService {

    private final RoomRepository roomRepository;
    private final BookingRepository bookingRepository;
    private final CleaningTaskRepository cleaningTaskRepository;
    private final RoomExceptionRepository exceptionRepository;
    private final RoomMaintenanceRepository maintenanceRepository;
    private final WorkOrderRepository workOrderRepository;

    @Transactional(readOnly = true)
    public DashboardStats getStats() {
        LocalDate today = LocalDate.now();
        DashboardStats stats = new DashboardStats();

        List<Room> rooms = roomRepository.findByActiveTrue();
        stats.setTotalRooms(rooms.size());

        List<Booking> activeBookings = bookingRepository.findByStatus(Enums.BookingStatus.CHECKED_IN);
        long occupied = activeBookings.stream()
                .filter(b -> !today.isBefore(b.getCheckInDate()) && today.isBefore(b.getCheckOutDate()))
                .count();
        stats.setOccupiedRooms((int) occupied);

        long maintenance = maintenanceRepository.findAll().stream()
                .filter(m -> !today.isBefore(m.getStartDate()) && !today.isAfter(m.getEndDate()))
                .count();
        stats.setMaintenanceRooms((int) maintenance);

        List<CleaningTask> todayTasks = cleaningTaskRepository.findByScheduledDateBetween(today, today);
        long pendingCleaning = todayTasks.stream()
                .filter(t -> t.getStatus() != Enums.CleaningTaskStatus.COMPLETED)
                .count();
        stats.setPendingCleaningRooms((int) pendingCleaning);

        stats.setAvailableRooms(stats.getTotalRooms() - stats.getOccupiedRooms()
                - stats.getMaintenanceRooms() - stats.getPendingCleaningRooms());

        List<Booking> todayRange = bookingRepository.findInDateRange(today, today);
        stats.setTodayBookings(todayRange.size());

        long checkIns = bookingRepository.findInDateRange(today, today).stream()
                .filter(b -> today.equals(b.getCheckInDate()))
                .count();
        stats.setTodayCheckIns((int) checkIns);

        long checkOuts = bookingRepository.findInDateRange(today, today).stream()
                .filter(b -> today.equals(b.getCheckOutDate()))
                .count();
        stats.setTodayCheckOuts((int) checkOuts);

        List<CleaningTask> pendingTasks = cleaningTaskRepository.findByStatusIn(
                List.of(Enums.CleaningTaskStatus.PENDING, Enums.CleaningTaskStatus.ASSIGNED,
                        Enums.CleaningTaskStatus.IN_PROGRESS));
        stats.setPendingCleaningTasks(pendingTasks.size());
        stats.setUnassignedCleaningTasks((int) pendingTasks.stream()
                .filter(t -> t.getCleanerId() == null).count());

        long openExceptions = exceptionRepository.findAll().stream()
                .filter(e -> e.getStatus() != Enums.ExceptionStatus.RESOLVED)
                .count();
        stats.setOpenExceptions((int) openExceptions);

        long pendingWorkOrders = workOrderRepository.countByStatusIn(
                List.of(Enums.WorkOrderStatus.PENDING, Enums.WorkOrderStatus.ASSIGNED,
                        Enums.WorkOrderStatus.IN_PROGRESS));
        stats.setPendingWorkOrders((int) pendingWorkOrders);

        return stats;
    }
}
