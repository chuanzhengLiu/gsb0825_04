package com.innflow.repository;

import com.innflow.common.Enums;
import com.innflow.entity.RoomException;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface RoomExceptionRepository extends JpaRepository<RoomException, Long> {
    List<RoomException> findByStatusOrderByCreatedAtDesc(Enums.ExceptionStatus status);
    List<RoomException> findByRoomIdOrderByCreatedAtDesc(Long roomId);
    List<RoomException> findAllByOrderByCreatedAtDesc();
}
