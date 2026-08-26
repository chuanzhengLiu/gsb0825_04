package com.innflow.repository;

import com.innflow.domain.Room;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface RoomRepository extends JpaRepository<Room, Long> {

    /**
     * 以悲观写锁（SELECT ... FOR UPDATE）加载房间行，用于串行化同一房间的订单写入。
     * 必须在事务内调用：锁在事务提交/回滚时才释放，从而保证「冲突检测 + 写入」相对同房间的
     * 其它写事务串行执行，闭环解决并发重复预订。
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM Room r WHERE r.id = :id")
    Optional<Room> findByIdForUpdate(@Param("id") Long id);
}
