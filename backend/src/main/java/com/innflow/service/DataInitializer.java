package com.innflow.service;

import com.innflow.common.AuthUser;
import com.innflow.entity.*;
import com.innflow.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 首次启动时写入演示/基础数据（幂等）：
 * 店长与保洁员账号、房型房间、固定检查项模板、演示多渠道订单与封房记录。
 */
@Component
@Order(100)
public class DataInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final SysUserRepository userRepository;
    private final RoomTypeRepository roomTypeRepository;
    private final RoomRepository roomRepository;
    private final ChecklistTemplateRepository templateRepository;
    private final OrderService orderService;
    private final RoomService roomService;
    private final AuthService authService;
    private final GuestRepository guestRepository;

    public DataInitializer(SysUserRepository userRepository, RoomTypeRepository roomTypeRepository,
                           RoomRepository roomRepository, ChecklistTemplateRepository templateRepository,
                           OrderService orderService, RoomService roomService,
                           AuthService authService, GuestRepository guestRepository) {
        this.userRepository = userRepository;
        this.roomTypeRepository = roomTypeRepository;
        this.roomRepository = roomRepository;
        this.templateRepository = templateRepository;
        this.orderService = orderService;
        this.roomService = roomService;
        this.authService = authService;
        this.guestRepository = guestRepository;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (userRepository.count() > 0) {
            return;
        }
        log.info("[DataInitializer] 写入初始数据...");

        // ---- 账号 ----
        SysUser manager = createUser("manager", "manager123", "王店长", "MANAGER", "13800000001");
        createUser("cleaner1", "cleaner123", "李桂兰", "CLEANER", "13800000002");
        createUser("cleaner2", "cleaner123", "张秀琴", "CLEANER", "13800000003");
        AuthUser actor = new AuthUser(manager.getId(), manager.getUsername(), manager.getRealName(), manager.getRole());

        // ---- 房型 ----
        RoomType king = createRoomType("大床房", new BigDecimal("298"), "1.8米大床，可住2人");
        RoomType twin = createRoomType("双床房", new BigDecimal("328"), "两张1.2米单床，可住2人");
        RoomType suite = createRoomType("家庭套房", new BigDecimal("568"), "一室一厅，可住4人");

        // ---- 房间 ----
        createRoom("101", king.getId(), 1, 2, "阳光大床房");
        createRoom("102", king.getId(), 1, 2, "静谧大床房");
        createRoom("103", king.getId(), 1, 2, "庭院大床房");
        createRoom("201", twin.getId(), 2, 2, "商务双床房");
        createRoom("202", twin.getId(), 2, 2, "亲子双床房");
        createRoom("301", suite.getId(), 3, 4, "景观家庭套房");

        // ---- 固定清洁检查项（通用） ----
        String[] items = {
                "更换床单被套并整理床铺", "更换毛巾浴巾", "清理垃圾并更换垃圾袋",
                "卫生间清洁消毒", "地面清扫拖拭", "补充洗漱用品与饮用水",
                "门窗镜子擦拭除尘", "检查家电家具设施完好"
        };
        for (int i = 0; i < items.length; i++) {
            ChecklistTemplate t = new ChecklistTemplate();
            t.setName(items[i]);
            t.setSortOrder(i + 1);
            t.setRequired(true);
            t.setActive(true);
            templateRepository.save(t);
        }

        // ---- 演示订单（走 OrderService 以触发冲突检测与清洁任务自动生成） ----
        LocalDate today = LocalDate.now();
        BookingOrder o1 = createOrder("MEITUAN", "101", "陈先生", "13912340001", today.minusDays(2), today.plusDays(1), new BigDecimal("894"), "美团预订，需婴儿床", actor);
        orderService.checkIn(o1.getId());
        Guest g = new Guest();
        g.setOrderId(o1.getId());
        g.setName("陈建国");
        g.setPhone("13912340001");
        g.setIdCard("330106199001011234");
        g.setGender("M");
        g.setPrimary(true);
        guestRepository.save(g);

        BookingOrder o2 = createOrder("CTRIP", "201", "林女士", "13912340002", today, today.plusDays(2), new BigDecimal("656"), "携程闪住", actor);
        // 今日到店，保持 CONFIRMED

        createOrder("TUJIA", "102", "赵先生", "13912340003", today.plusDays(1), today.plusDays(3), new BigDecimal("596"), "途家连住2晚", actor);
        createOrder("MEITUAN", "202", "周女士", "13912340004", today.plusDays(3), today.plusDays(5), new BigDecimal("656"), null, actor);
        createOrder("OFFLINE", "103", "吴先生", "13912340005", today.plusDays(6), today.plusDays(7), new BigDecimal("298"), "电话预订", actor);

        BookingOrder o6 = createOrder("DIRECT", "301", "孙女士一家", "13912340006", today.minusDays(3), today, new BigDecimal("1704"), "直客家庭入住", actor);
        orderService.checkIn(o6.getId());
        orderService.checkOut(o6.getId()); // 今日退房 → 今日待清洁

        BookingOrder o7 = createOrder("CTRIP", "103", "郑先生", "13912340007", today.minusDays(5), today.minusDays(2), new BigDecimal("894"), "历史已离店", actor);
        orderService.checkIn(o7.getId());
        orderService.checkOut(o7.getId());

        // ---- 封房维护（未来，避开已有订单；走 RoomService 以原子写入房晚占用） ----
        Maintenance m = new Maintenance();
        m.setRoomId(roomRepository.findByRoomNo("301").orElseThrow().getId());
        m.setStartDate(today.plusDays(10));
        m.setEndDate(today.plusDays(12));
        m.setReason("卫生间防水维修");
        m.setCreatedBy(manager.getId());
        roomService.createMaintenance(m);

        log.info("[DataInitializer] 初始数据写入完成。登录账号：manager/manager123（店长）、cleaner1/cleaner123（保洁）");
    }

    private SysUser createUser(String username, String rawPassword, String realName, String role, String phone) {
        SysUser u = new SysUser();
        u.setUsername(username);
        u.setPassword(authService.encodePassword(rawPassword));
        u.setRealName(realName);
        u.setRole(role);
        u.setPhone(phone);
        u.setActive(true);
        return userRepository.save(u);
    }

    private RoomType createRoomType(String name, BigDecimal price, String desc) {
        RoomType t = new RoomType();
        t.setName(name);
        t.setBasePrice(price);
        t.setDescription(desc);
        return roomTypeRepository.save(t);
    }

    private void createRoom(String no, Long typeId, int floor, int capacity, String name) {
        Room r = new Room();
        r.setRoomNo(no);
        r.setName(name);
        r.setRoomTypeId(typeId);
        r.setFloor(floor);
        r.setCapacity(capacity);
        r.setActive(true);
        roomRepository.save(r);
    }

    private BookingOrder createOrder(String channel, String roomNo, String guestName, String phone,
                                     LocalDate in, LocalDate out, BigDecimal amount, String remark, AuthUser actor) {
        BookingOrder o = new BookingOrder();
        o.setChannel(channel);
        o.setRoomId(roomRepository.findByRoomNo(roomNo).orElseThrow().getId());
        o.setGuestName(guestName);
        o.setGuestPhone(phone);
        o.setCheckInDate(in);
        o.setCheckOutDate(out);
        o.setAmount(amount);
        o.setRemark(remark);
        o.setStatus("CONFIRMED");
        return orderService.create(o, actor);
    }
}
