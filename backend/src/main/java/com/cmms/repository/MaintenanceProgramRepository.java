package com.cmms.repository;

import com.cmms.entity.MaintenanceProgram;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MaintenanceProgramRepository extends JpaRepository<MaintenanceProgram, Long> {
}
