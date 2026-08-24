package com.repaircontrol.service;

import com.repaircontrol.api.dto.PagedResponse;
import com.repaircontrol.api.dto.UserResponse;
import com.repaircontrol.domain.UserAccount;
import com.repaircontrol.error.ApiException;
import com.repaircontrol.repo.UserAccountRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {
    private final UserAccountRepository users;

    public UserService(UserAccountRepository users) {
        this.users = users;
    }

    @Transactional(readOnly = true)
    public UserResponse getById(Long id) {
        UserAccount user = users.findById(id)
                .orElseThrow(() -> new ApiException("NOT_FOUND", "Пользователь не найден", HttpStatus.NOT_FOUND));
        return Mappers.toUser(user);
    }

    @Transactional(readOnly = true)
    public PagedResponse<UserResponse> list(int page, int size) {
        Page<UserAccount> result = users.findAll(PageRequest.of(page, size));
        return new PagedResponse<>(
                result.map(Mappers::toUser).getContent(),
                result.getNumber(),
                result.getSize(),
                result.getTotalElements(),
                result.getTotalPages()
        );
    }
}
