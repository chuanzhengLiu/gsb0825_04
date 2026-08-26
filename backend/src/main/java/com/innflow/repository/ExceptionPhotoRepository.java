package com.innflow.repository;

import com.innflow.entity.ExceptionPhoto;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ExceptionPhotoRepository extends JpaRepository<ExceptionPhoto, Long> {

    List<ExceptionPhoto> findByExceptionIdOrderByIdAsc(Long exceptionId);
}
