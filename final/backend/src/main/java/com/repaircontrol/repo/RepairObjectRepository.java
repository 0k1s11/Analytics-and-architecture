package com.repaircontrol.repo;

import com.repaircontrol.domain.RepairObject;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RepairObjectRepository extends JpaRepository<RepairObject, Long> {
}
