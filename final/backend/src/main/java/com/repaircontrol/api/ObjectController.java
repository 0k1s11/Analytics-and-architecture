package com.repaircontrol.api;

import com.repaircontrol.api.dto.AddMemberRequest;
import com.repaircontrol.api.dto.CreateObjectRequest;
import com.repaircontrol.api.dto.CreateWorkCardRequest;
import com.repaircontrol.api.dto.MemberResponse;
import com.repaircontrol.api.dto.ObjectDetailsResponse;
import com.repaircontrol.api.dto.ObjectResponse;
import com.repaircontrol.api.dto.PagedResponse;
import com.repaircontrol.api.dto.WorkCardResponse;
import com.repaircontrol.domain.ObjectRole;
import com.repaircontrol.security.CurrentUser;
import com.repaircontrol.service.ObjectService;
import com.repaircontrol.service.WorkCardService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/objects")
public class ObjectController {
    private final ObjectService objectService;
    private final WorkCardService workCardService;

    public ObjectController(ObjectService objectService, WorkCardService workCardService) {
        this.objectService = objectService;
        this.workCardService = workCardService;
    }

    @GetMapping
    public PagedResponse<ObjectResponse> list(
            @RequestParam(required = false) ObjectRole role,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return objectService.list(CurrentUser.require().getId(), role, page, size);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ObjectResponse create(@Valid @RequestBody CreateObjectRequest request) {
        return objectService.create(CurrentUser.require().getId(), request);
    }

    @GetMapping("/{objectId}")
    public ObjectDetailsResponse get(@PathVariable Long objectId) {
        return objectService.get(CurrentUser.require().getId(), objectId);
    }

    @GetMapping("/{objectId}/members")
    public List<MemberResponse> members(@PathVariable Long objectId) {
        return objectService.listMembers(CurrentUser.require().getId(), objectId);
    }

    @PostMapping("/{objectId}/members")
    @ResponseStatus(HttpStatus.CREATED)
    public MemberResponse addMember(@PathVariable Long objectId, @Valid @RequestBody AddMemberRequest request) {
        return objectService.addExecutor(CurrentUser.require().getId(), objectId, request);
    }

    @GetMapping("/{objectId}/work-cards")
    public List<WorkCardResponse> workCards(@PathVariable Long objectId) {
        return workCardService.listByObject(CurrentUser.require().getId(), objectId);
    }

    @PostMapping("/{objectId}/work-cards")
    @ResponseStatus(HttpStatus.CREATED)
    public WorkCardResponse createWorkCard(
            @PathVariable Long objectId,
            @Valid @RequestBody CreateWorkCardRequest request
    ) {
        return workCardService.create(CurrentUser.require().getId(), objectId, request);
    }
}
