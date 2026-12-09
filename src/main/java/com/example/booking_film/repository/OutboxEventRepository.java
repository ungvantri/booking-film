package com.example.booking_film.repository;

import com.example.booking_film.entity.OutboxEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

public interface OutboxEventRepository extends JpaRepository<OutboxEvent, String> {

    @Modifying
    @Transactional
    @Query("DELETE FROM OutboxEvent o WHERE o.createdAt < :cutoff")
    int deleteByCreatedAtBefore(@Param("cutoff") LocalDateTime cutoff);
}
