package com.firstclub.membership.controller;

import com.firstclub.membership.dto.ChangeTierRequest;
import com.firstclub.membership.dto.MembershipResponse;
import com.firstclub.membership.dto.SubscribeRequest;
import com.firstclub.membership.service.MembershipService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/v1/users/{userId}/memberships")
public class MembershipController {

    private final MembershipService membershipService;

    public MembershipController(MembershipService membershipService) {
        this.membershipService = membershipService;
    }

    @PostMapping("/subscribe")
    @ResponseStatus(HttpStatus.CREATED)
    public MembershipResponse subscribe(@PathVariable @Positive Long userId,
                                        @Valid @RequestBody SubscribeRequest request) {
        return membershipService.subscribe(userId, request);
    }

    @PostMapping("/upgrade")
    public MembershipResponse upgrade(@PathVariable @Positive Long userId,
                                      @Valid @RequestBody ChangeTierRequest request) {
        return membershipService.upgrade(userId, request);
    }

    @PostMapping("/downgrade")
    public MembershipResponse downgrade(@PathVariable @Positive Long userId,
                                        @Valid @RequestBody ChangeTierRequest request) {
        return membershipService.downgrade(userId, request);
    }

    @PostMapping("/cancel")
    public MembershipResponse cancel(@PathVariable @Positive Long userId) {
        return membershipService.cancel(userId);
    }

    @GetMapping("/current")
    public MembershipResponse current(@PathVariable @Positive Long userId) {
        return membershipService.getCurrent(userId);
    }

    @PostMapping("/evaluate-tier")
    public MembershipResponse evaluateTier(@PathVariable @Positive Long userId) {
        return membershipService.evaluateTier(userId);
    }
}
