package com.lge.winx.biz.alarm.persistence.repository;

import com.lge.winx.biz.alarm.persistence.entity.Alarm;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface AlarmJpaRepository extends JpaRepository<Alarm, Long> {
}
