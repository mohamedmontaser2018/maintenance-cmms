package com.cmms.repository;

import com.cmms.entity.FailureEvent;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FailureEventRepository extends JpaRepository<FailureEvent, Long> {
}
