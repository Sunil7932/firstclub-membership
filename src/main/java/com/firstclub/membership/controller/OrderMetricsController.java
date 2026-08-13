package com.firstclub.membership.controller;

import com.firstclub.membership.dto.OrderMetricsRequest;
import com.firstclub.membership.dto.OrderMetricsResponse;
import com.firstclub.membership.service.OrderMetricsService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/v1/users/{userId}/order-metrics")
public class OrderMetricsController {

    private final OrderMetricsService orderMetricsService;

    public OrderMetricsController(OrderMetricsService orderMetricsService) {
        this.orderMetricsService = orderMetricsService;
    }

    @PutMapping
    public OrderMetricsResponse upsert(@PathVariable @Positive Long userId,
                                       @Valid @RequestBody OrderMetricsRequest request) {
        return orderMetricsService.upsert(userId, request);
    }
}
