package com.repaircontrol.service;

import com.repaircontrol.domain.ObjectMember;
import com.repaircontrol.domain.ObjectRole;
import com.repaircontrol.domain.RepairObject;
import com.repaircontrol.domain.WorkCard;
import com.repaircontrol.error.ApiException;
import com.repaircontrol.repo.ObjectMemberRepository;
import com.repaircontrol.repo.RepairObjectRepository;
import com.repaircontrol.repo.WorkCardRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
public class AccessService {
    private final RepairObjectRepository objects;
    private final ObjectMemberRepository members;
    private final WorkCardRepository workCards;

    public AccessService(
            RepairObjectRepository objects,
            ObjectMemberRepository members,
            WorkCardRepository workCards
    ) {
        this.objects = objects;
        this.members = members;
        this.workCards = workCards;
    }

    public ObjectMember requireMembership(Long objectId, Long userId) {
        requireObject(objectId);
        return members.findByObjectIdAndUserId(objectId, userId)
                .orElseThrow(() -> new ApiException("FORBIDDEN", "Нет доступа к объекту", HttpStatus.FORBIDDEN));
    }

    public ObjectMember requireRole(Long objectId, Long userId, ObjectRole role) {
        ObjectMember member = requireMembership(objectId, userId);
        if (member.getRole() != role) {
            throw new ApiException("FORBIDDEN", "Недостаточно прав", HttpStatus.FORBIDDEN);
        }
        return member;
    }

    public RepairObject requireObject(Long objectId) {
        return objects.findById(objectId)
                .orElseThrow(() -> new ApiException("NOT_FOUND", "Объект не найден", HttpStatus.NOT_FOUND));
    }

    public WorkCard requireWorkCard(Long workCardId) {
        return workCards.findById(workCardId)
                .orElseThrow(() -> new ApiException("NOT_FOUND", "Карточка работы не найдена", HttpStatus.NOT_FOUND));
    }

    public WorkCard requireWorkCardAccess(Long workCardId, Long userId) {
        WorkCard card = requireWorkCard(workCardId);
        requireMembership(card.getObject().getId(), userId);
        return card;
    }
}
