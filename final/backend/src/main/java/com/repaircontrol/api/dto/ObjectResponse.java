package com.repaircontrol.api.dto;

import com.repaircontrol.domain.ObjectRole;

public record ObjectResponse(Long id, String name, String address, ObjectRole role) {
}
