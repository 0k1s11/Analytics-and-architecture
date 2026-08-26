package com.repaircontrol.service;

import com.repaircontrol.api.dto.AddMemberRequest;
import com.repaircontrol.api.dto.CreateObjectRequest;
import com.repaircontrol.api.dto.MemberResponse;
import com.repaircontrol.api.dto.ObjectDetailsResponse;
import com.repaircontrol.api.dto.ObjectResponse;
import com.repaircontrol.api.dto.PagedResponse;
import com.repaircontrol.domain.ObjectMember;
import com.repaircontrol.domain.ObjectRole;
import com.repaircontrol.domain.RepairObject;
import com.repaircontrol.domain.UserAccount;
import com.repaircontrol.domain.WorkCardStatus;
import com.repaircontrol.error.ApiException;
import com.repaircontrol.repo.ObjectMemberRepository;
import com.repaircontrol.repo.RepairObjectRepository;
import com.repaircontrol.repo.UserAccountRepository;
import com.repaircontrol.repo.WorkCardRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class ObjectService {
    private final RepairObjectRepository objects;
    private final ObjectMemberRepository members;
    private final UserAccountRepository users;
    private final WorkCardRepository workCards;
    private final AccessService accessService;

    public ObjectService(
            RepairObjectRepository objects,
            ObjectMemberRepository members,
            UserAccountRepository users,
            WorkCardRepository workCards,
            AccessService accessService
    ) {
        this.objects = objects;
        this.members = members;
        this.users = users;
        this.workCards = workCards;
        this.accessService = accessService;
    }

    @Transactional
    public ObjectResponse create(Long userId, CreateObjectRequest request) {
        if (request.plannedEndDate().isBefore(request.plannedStartDate())) {
            throw new ApiException("VALIDATION_ERROR", "Дата окончания не может быть раньше даты начала", HttpStatus.BAD_REQUEST);
        }
        UserAccount creator = users.findById(userId).orElseThrow();
        RepairObject object = new RepairObject();
        object.setName(request.name());
        object.setAddress(request.address());
        object.setDescription(request.description());
        object.setPlannedStartDate(request.plannedStartDate());
        object.setPlannedEndDate(request.plannedEndDate());
        object.setCreatedBy(creator);
        objects.save(object);

        ObjectMember membership = new ObjectMember();
        membership.setObject(object);
        membership.setUser(creator);
        membership.setRole(ObjectRole.CUSTOMER);
        members.save(membership);
        return toObjectResponse(object, ObjectRole.CUSTOMER);
    }

    @Transactional(readOnly = true)
    public PagedResponse<ObjectResponse> list(Long userId, ObjectRole role, int page, int size) {
        Page<ObjectMember> result = role == null
                ? members.findByUserId(userId, PageRequest.of(page, size))
                : members.findByUserIdAndRole(userId, role, PageRequest.of(page, size));
        return new PagedResponse<>(
                result.map(m -> toObjectResponse(m.getObject(), m.getRole())).getContent(),
                result.getNumber(),
                result.getSize(),
                result.getTotalElements(),
                result.getTotalPages()
        );
    }

    @Transactional(readOnly = true)
    public ObjectDetailsResponse get(Long userId, Long objectId) {
        ObjectMember membership = accessService.requireMembership(objectId, userId);
        RepairObject object = membership.getObject();
        BigDecimal total = workCards.sumPriceByObjectId(objectId);
        BigDecimal awaiting = workCards.sumPriceByObjectIdAndStatus(objectId, WorkCardStatus.AWAITING_PAYMENT);
        BigDecimal paid = workCards.sumPriceByObjectIdAndStatus(objectId, WorkCardStatus.PAID);
        return new ObjectDetailsResponse(
                object.getId(),
                object.getName(),
                object.getAddress(),
                membership.getRole(),
                object.getDescription(),
                object.getPlannedStartDate(),
                object.getPlannedEndDate(),
                total,
                awaiting,
                paid,
                object.getCreatedAt()
        );
    }

    @Transactional(readOnly = true)
    public List<MemberResponse> listMembers(Long userId, Long objectId) {
        accessService.requireMembership(objectId, userId);
        return members.findByObjectIdOrderByCreatedAtAsc(objectId).stream()
                .map(this::toMemberResponse)
                .toList();
    }

    @Transactional
    public MemberResponse addExecutor(Long userId, Long objectId, AddMemberRequest request) {
        accessService.requireRole(objectId, userId, ObjectRole.CUSTOMER);
        if (members.existsByObjectIdAndUserId(objectId, request.userId())) {
            throw new ApiException("CONFLICT", "Пользователь уже добавлен в объект", HttpStatus.CONFLICT);
        }
        UserAccount executor = users.findById(request.userId())
                .orElseThrow(() -> new ApiException("NOT_FOUND", "Пользователь не найден", HttpStatus.NOT_FOUND));
        ObjectMember membership = new ObjectMember();
        membership.setObject(accessService.requireObject(objectId));
        membership.setUser(executor);
        membership.setRole(ObjectRole.EXECUTOR);
        members.save(membership);
        return toMemberResponse(membership);
    }

    private ObjectResponse toObjectResponse(RepairObject object, ObjectRole role) {
        return new ObjectResponse(object.getId(), object.getName(), object.getAddress(), role);
    }

    private MemberResponse toMemberResponse(ObjectMember member) {
        return new MemberResponse(
                member.getId(),
                member.getObject().getId(),
                member.getUser().getId(),
                member.getUser().getName(),
                member.getUser().getEmail(),
                member.getRole(),
                member.getCreatedAt()
        );
    }
}
