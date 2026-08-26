package com.repaircontrol.service;

import com.repaircontrol.api.dto.UserResponse;
import com.repaircontrol.domain.UserAccount;

public final class Mappers {
    private Mappers() {
    }

    public static UserResponse toUser(UserAccount user) {
        return new UserResponse(user.getId(), user.getName(), user.getEmail());
    }
}
