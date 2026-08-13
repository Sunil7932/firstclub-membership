package com.firstclub.membership;

import com.firstclub.membership.dto.ChangeTierRequest;
import com.firstclub.membership.dto.SubscribeRequest;
import com.firstclub.membership.entity.AppUser;
import com.firstclub.membership.entity.MembershipSubscription;
import com.firstclub.membership.entity.SubscriptionStatus;
import com.firstclub.membership.exception.BusinessException;
import com.firstclub.membership.repository.AppUserRepository;
import com.firstclub.membership.repository.MembershipSubscriptionRepository;
import com.firstclub.membership.service.MembershipService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.test.context.ActiveProfiles;

import java.time.Instant;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("test")
class MembershipConcurrencyAndExpiryTest {

    @Autowired
    private MembershipService membershipService;

    @Autowired
    private AppUserRepository userRepository;

    @Autowired
    private MembershipSubscriptionRepository subscriptionRepository;

    private Long aliceId;

    @BeforeEach
    void resetAlice() {
        aliceId = userRepository.findByEmail("alice@firstclub.test").map(AppUser::getId).orElseThrow();
        subscriptionRepository.findByUserIdAndStatus(aliceId, SubscriptionStatus.ACTIVE)
                .ifPresent(sub -> {
                    sub.setStatus(SubscriptionStatus.CANCELLED);
                    sub.setCancelledAt(Instant.now());
                    subscriptionRepository.saveAndFlush(sub);
                });
    }

    @Test
    void currentMembershipMarksExpiredWhenPastExpiry() {
        membershipService.subscribe(aliceId, new SubscribeRequest("MONTHLY", "SILVER"));
        MembershipSubscription subscription = subscriptionRepository
                .findByUserIdAndStatus(aliceId, SubscriptionStatus.ACTIVE)
                .orElseThrow();
        subscription.setExpiresAt(Instant.now().minusSeconds(60));
        subscriptionRepository.saveAndFlush(subscription);

        var current = membershipService.getCurrent(aliceId);
        assertEquals(SubscriptionStatus.EXPIRED, current.status());
        assertTrue(current.expired());
    }

    @Test
    void concurrentUpgradeAndDowngradeLeaveConsistentState() throws Exception {
        membershipService.subscribe(aliceId, new SubscribeRequest("MONTHLY", "GOLD"));

        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger successes = new AtomicInteger();
        AtomicInteger conflicts = new AtomicInteger();

        Runnable upgrade = () -> {
            ready.countDown();
            await(start);
            try {
                membershipService.upgrade(aliceId, new ChangeTierRequest("PLATINUM"));
                successes.incrementAndGet();
            } catch (ObjectOptimisticLockingFailureException | BusinessException | org.springframework.dao.DataIntegrityViolationException ex) {
                conflicts.incrementAndGet();
            }
        };
        Runnable downgrade = () -> {
            ready.countDown();
            await(start);
            try {
                membershipService.downgrade(aliceId, new ChangeTierRequest("SILVER"));
                successes.incrementAndGet();
            } catch (ObjectOptimisticLockingFailureException | BusinessException | org.springframework.dao.DataIntegrityViolationException ex) {
                conflicts.incrementAndGet();
            }
        };

        Future<?> f1 = pool.submit(upgrade);
        Future<?> f2 = pool.submit(downgrade);
        assertTrue(ready.await(5, TimeUnit.SECONDS));
        start.countDown();
        f1.get(10, TimeUnit.SECONDS);
        f2.get(10, TimeUnit.SECONDS);
        pool.shutdownNow();

        MembershipSubscription remaining = subscriptionRepository
                .findByUserIdAndStatus(aliceId, SubscriptionStatus.ACTIVE)
                .orElseThrow();
        String tier = remaining.getTier().getCode();
        assertTrue(tier.equals("PLATINUM") || tier.equals("SILVER") || tier.equals("GOLD"));
        assertEquals(aliceId, remaining.getUser().getId());
        assertTrue(successes.get() + conflicts.get() >= 1);
        assertEquals(1, subscriptionRepository.findByUserIdAndStatus(aliceId, SubscriptionStatus.ACTIVE).stream().count());
    }

    @Test
    void concurrentSubscribeAllowsOnlyOneActiveMembership() throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger successes = new AtomicInteger();
        AtomicInteger conflicts = new AtomicInteger();

        Runnable subscribe = () -> {
            ready.countDown();
            await(start);
            try {
                membershipService.subscribe(aliceId, new SubscribeRequest("MONTHLY", "SILVER"));
                successes.incrementAndGet();
            } catch (ObjectOptimisticLockingFailureException | BusinessException
                     | org.springframework.dao.DataIntegrityViolationException ex) {
                conflicts.incrementAndGet();
            }
        };

        Future<?> f1 = pool.submit(subscribe);
        Future<?> f2 = pool.submit(subscribe);
        assertTrue(ready.await(5, TimeUnit.SECONDS));
        start.countDown();
        f1.get(10, TimeUnit.SECONDS);
        f2.get(10, TimeUnit.SECONDS);
        pool.shutdownNow();

        assertEquals(1, successes.get());
        assertEquals(1, conflicts.get());
        assertEquals(1, subscriptionRepository.findByUserIdAndStatus(aliceId, SubscriptionStatus.ACTIVE).stream().count());
    }

    private void await(CountDownLatch latch) {
        try {
            latch.await(5, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }
}
