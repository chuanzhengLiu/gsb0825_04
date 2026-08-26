package com.innflow.config;

import com.innflow.model.Booking;
import com.innflow.model.BookingChannel;
import com.innflow.model.BookingNight;
import com.innflow.model.BookingStatus;
import com.innflow.model.ChecklistItem;
import com.innflow.model.ChecklistRecord;
import com.innflow.model.Cleaner;
import com.innflow.model.CleaningTask;
import com.innflow.model.Guest;
import com.innflow.model.MaintenanceReport;
import com.innflow.model.Room;
import com.innflow.model.TaskStatus;
import com.innflow.repository.BookingNightRepository;
import com.innflow.repository.BookingRepository;
import com.innflow.repository.ChecklistItemRepository;
import com.innflow.repository.ChecklistRecordRepository;
import com.innflow.repository.CleanerRepository;
import com.innflow.repository.CleaningTaskRepository;
import com.innflow.repository.GuestRepository;
import com.innflow.repository.MaintenanceReportRepository;
import com.innflow.repository.RoomRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Component
public class DataSeeder implements CommandLineRunner {

    private static final String[] CHECKLIST = {
            "更换床单被套", "清洁卫生间", "补充洗漱用品", "清扫地面并拖地", "检查空调电视设备", "清理垃圾并更换垃圾袋"
    };

    private final RoomRepository roomRepository;
    private final BookingRepository bookingRepository;
    private final CleanerRepository cleanerRepository;
    private final CleaningTaskRepository taskRepository;
    private final ChecklistItemRepository checklistItemRepository;
    private final ChecklistRecordRepository checklistRecordRepository;
    private final MaintenanceReportRepository reportRepository;
    private final GuestRepository guestRepository;
    private final BookingNightRepository bookingNightRepository;

    public DataSeeder(RoomRepository roomRepository, BookingRepository bookingRepository,
                      CleanerRepository cleanerRepository, CleaningTaskRepository taskRepository,
                      ChecklistItemRepository checklistItemRepository,
                      ChecklistRecordRepository checklistRecordRepository,
                      MaintenanceReportRepository reportRepository,
                      GuestRepository guestRepository,
                      BookingNightRepository bookingNightRepository) {
        this.roomRepository = roomRepository;
        this.bookingRepository = bookingRepository;
        this.cleanerRepository = cleanerRepository;
        this.taskRepository = taskRepository;
        this.checklistItemRepository = checklistItemRepository;
        this.checklistRecordRepository = checklistRecordRepository;
        this.reportRepository = reportRepository;
        this.guestRepository = guestRepository;
        this.bookingNightRepository = bookingNightRepository;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (roomRepository.count() > 0) {
            return;
        }
        LocalDate today = LocalDate.now();

        // 8 间房：大床房 / 双床房 / 家庭套房
        Room r101 = roomRepository.save(new Room("101", "大床房", 1, new BigDecimal("288"), 2, false));
        Room r102 = roomRepository.save(new Room("102", "大床房", 1, new BigDecimal("288"), 2, false));
        Room r201 = roomRepository.save(new Room("201", "大床房", 2, new BigDecimal("328"), 2, false));
        Room r202 = roomRepository.save(new Room("202", "双床房", 2, new BigDecimal("268"), 2, false));
        Room r301 = roomRepository.save(new Room("301", "双床房", 3, new BigDecimal("268"), 2, false));
        Room r302 = roomRepository.save(new Room("302", "双床房", 3, new BigDecimal("298"), 3, true));
        Room r401 = roomRepository.save(new Room("401", "家庭套房", 4, new BigDecimal("588"), 4, false));
        Room r402 = roomRepository.save(new Room("402", "家庭套房", 4, new BigDecimal("628"), 5, false));
        List<Room> rooms = List.of(r101, r102, r201, r202, r301, r302, r401, r402);

        // 3 名保洁员
        Cleaner c1 = cleanerRepository.save(new Cleaner("王芳", "13800000001", true));
        Cleaner c2 = cleanerRepository.save(new Cleaner("李梅", "13800000002", true));
        cleanerRepository.save(new Cleaner("张秀兰", "13800000003", true));

        // 每间房固定 6 项检查清单
        for (Room room : rooms) {
            for (int i = 0; i < CHECKLIST.length; i++) {
                checklistItemRepository.save(new ChecklistItem(room, CHECKLIST[i], i + 1));
            }
        }

        // 近 30 天订单：覆盖三个渠道 + 手动，含入住中/已退房/已确认/已取消
        Booking b1 = booking(today, r101, BookingChannel.MEITUAN, "MT20260801001", "陈晓", -25, -23, BookingStatus.CHECKED_OUT, "576");
        Booking b2 = booking(today, r101, BookingChannel.CTRIP, "CT20260810002", "刘洋", -10, -8, BookingStatus.CHECKED_OUT, "656");
        Booking b3 = booking(today, r102, BookingChannel.TUJIA, "TJ20260818003", "赵敏", -5, -3, BookingStatus.CHECKED_OUT, "576");
        Booking b4 = booking(today, r201, BookingChannel.MEITUAN, "MT20260823004", "孙磊", -2, 1, BookingStatus.CHECKED_IN, "984");
        Booking b5 = booking(today, r202, BookingChannel.CTRIP, "CT20260824005", "周婷", -1, 2, BookingStatus.CHECKED_IN, "804");
        booking(today, r301, BookingChannel.TUJIA, "TJ20260826006", "吴强", 1, 3, BookingStatus.CONFIRMED, "536");
        Booking b7 = booking(today, r401, BookingChannel.MEITUAN, "MT20260825007", "郑爽", 0, 2, BookingStatus.CONFIRMED, "1176");
        booking(today, r102, BookingChannel.MANUAL, null, "老客户王伯", 3, 5, BookingStatus.CONFIRMED, "576");
        booking(today, r202, BookingChannel.CTRIP, "CT20260805008", "冯远", -15, -12, BookingStatus.CANCELLED, "804");
        booking(today, r402, BookingChannel.TUJIA, "TJ20260812009", "何丽", -8, -5, BookingStatus.CHECKED_OUT, "1884");

        // 清洁任务：已完成 / 清洁中 / 已分配（均生成清单记录）
        CleaningTask doneTask = task(r102, b3, today.minusDays(3), TaskStatus.DONE, c1, "退房清洁");
        markAllChecked(doneTask);
        CleaningTask doneTask2 = task(r101, b2, today.minusDays(8), TaskStatus.DONE, c2, "退房清洁");
        markAllChecked(doneTask2);
        CleaningTask inProgress = task(r201, b4, today, TaskStatus.IN_PROGRESS, c1, "续住打扫");
        generateRecords(inProgress);
        CleaningTask assigned = task(r202, b5, today.plusDays(2), TaskStatus.ASSIGNED, c2, "退房清洁");
        generateRecords(assigned);

        // 入住人登记（对接公安旅业系统接口预留）
        guest(b4, "孙磊", "110101199203154321", "13811112222");
        guest(b4, "刘倩", "110101199505204322", "13833334444");
        guest(b5, "周婷", "320102199108176543", "13855556666");
        guest(b7, "郑爽", "440305199812097654", "13877778888");

        // 1 条房务异常上报
        MaintenanceReport report = new MaintenanceReport();
        report.setRoom(r302);
        report.setReporterName("王芳");
        report.setDescription("302 房间空调不制冷，需要维修");
        report.setCreatedAt(LocalDateTime.now().minusDays(1));
        reportRepository.save(report);
    }

    private Booking booking(LocalDate today, Room room, BookingChannel channel, String channelOrderNo,
                            String guestName, int checkInOffset, int checkOutOffset,
                            BookingStatus status, String totalAmount) {
        Booking b = new Booking();
        b.setRoom(room);
        b.setChannel(channel);
        b.setChannelOrderNo(channelOrderNo);
        b.setGuestName(guestName);
        b.setGuestPhone("13900001111");
        b.setGuestCount(2);
        b.setCheckInDate(today.plusDays(checkInOffset));
        b.setCheckOutDate(today.plusDays(checkOutOffset));
        b.setStatus(status);
        b.setTotalAmount(new BigDecimal(totalAmount));
        b.setCreatedAt(LocalDateTime.now().minusDays(3));
        Booking saved = bookingRepository.save(b);
        // 非取消订单同步占用间夜，与服务层保持一致（数据库层唯一约束兜底）
        if (status != BookingStatus.CANCELLED) {
            for (LocalDate night = saved.getCheckInDate(); night.isBefore(saved.getCheckOutDate()); night = night.plusDays(1)) {
                bookingNightRepository.save(new BookingNight(saved, room, night));
            }
        }
        return saved;
    }

    private CleaningTask task(Room room, Booking booking, LocalDate date, TaskStatus status,
                              Cleaner cleaner, String note) {
        CleaningTask task = new CleaningTask();
        task.setRoom(room);
        task.setBooking(booking);
        task.setTaskDate(date);
        task.setStatus(status);
        task.setCleaner(cleaner);
        task.setNote(note);
        return taskRepository.save(task);
    }

    private void markAllChecked(CleaningTask task) {
        List<ChecklistItem> items = checklistItemRepository.findByRoomIdOrderBySortOrderAscIdAsc(task.getRoom().getId());
        for (ChecklistItem item : items) {
            ChecklistRecord record = new ChecklistRecord(task, item);
            record.setChecked(true);
            record.setCheckedAt(LocalDateTime.now().minusHours(2));
            checklistRecordRepository.save(record);
        }
    }

    private void generateRecords(CleaningTask task) {
        List<ChecklistItem> items = checklistItemRepository.findByRoomIdOrderBySortOrderAscIdAsc(task.getRoom().getId());
        for (ChecklistItem item : items) {
            checklistRecordRepository.save(new ChecklistRecord(task, item));
        }
    }

    private void guest(Booking booking, String name, String idCard, String phone) {
        Guest g = new Guest();
        g.setBooking(booking);
        g.setName(name);
        g.setIdCard(idCard);
        g.setPhone(phone);
        guestRepository.save(g);
    }
}
