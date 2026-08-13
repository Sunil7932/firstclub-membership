package com.firstclub.membership.service;

import com.firstclub.membership.dto.OrderMetricsRequest;
import com.firstclub.membership.dto.OrderMetricsResponse;
import com.firstclub.membership.entity.AppUser;
import com.firstclub.membership.entity.UserOrderMetrics;
import com.firstclub.membership.exception.BusinessException;
import com.firstclub.membership.exception.ErrorCode;
import com.firstclub.membership.repository.AppUserRepository;
import com.firstclub.membership.repository.UserOrderMetricsRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneOffset;

@Service
public class OrderMetricsService {

    private final AppUserRepository userRepository;
    private final UserOrderMetricsRepository metricsRepository;
    private final Clock clock;

    public OrderMetricsService(AppUserRepository userRepository,
                               UserOrderMetricsRepository metricsRepository,
                               Clock clock) {
        this.userRepository = userRepository;
        this.metricsRepository = metricsRepository;
        this.clock = clock;
    }

    /**
     * Minimal write path for order-count / monthly-value criteria.
     * This is not an order-management system.
     */
    @Transactional
    public OrderMetricsResponse upsert(Long userId, OrderMetricsRequest request) {
        AppUser user = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(
                        ErrorCode.USER_NOT_FOUND,
                        HttpStatus.NOT_FOUND,
                        "Unknown user: " + userId
                ));

        LocalDate month = request.metricsMonth() != null
                ? request.metricsMonth().withDayOfMonth(1)
                : YearMonth.from(clock.instant().atZone(ZoneOffset.UTC)).atDay(1);

        UserOrderMetrics metrics = metricsRepository.findById(userId).orElseGet(UserOrderMetrics::new);
        metrics.setUserId(userId);
        metrics.setLifetimeOrderCount(request.lifetimeOrderCount());
        metrics.setMonthlyOrderValue(request.monthlyOrderValue());
        metrics.setMetricsMonth(month);
        metrics.setUpdatedAt(clock.instant());
        metricsRepository.save(metrics);
        return new OrderMetricsResponse(userId, metrics.getLifetimeOrderCount(), metrics.getMonthlyOrderValue(),
                metrics.getMetricsMonth());
    }
}
