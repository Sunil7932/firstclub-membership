package com.firstclub.membership;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.firstclub.membership.dto.ChangeTierRequest;
import com.firstclub.membership.dto.OrderMetricsRequest;
import com.firstclub.membership.dto.SubscribeRequest;
import com.firstclub.membership.entity.AppUser;
import com.firstclub.membership.repository.AppUserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class MembershipApplicationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private AppUserRepository userRepository;

    private Long aliceId;
    private Long bobId;
    private Long caraId;

    @BeforeEach
    void loadUsers() {
        aliceId = userRepository.findByEmail("alice@firstclub.test").map(AppUser::getId).orElseThrow();
        bobId = userRepository.findByEmail("bob@firstclub.test").map(AppUser::getId).orElseThrow();
        caraId = userRepository.findByEmail("cara@firstclub.test").map(AppUser::getId).orElseThrow();
    }

    @Test
    void catalogExposesMonthlyQuarterlyYearlyPlansWithPricing() throws Exception {
        mockMvc.perform(get("/api/v1/catalog/plans"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[*].code", hasItem("MONTHLY")))
                .andExpect(jsonPath("$[*].code", hasItem("QUARTERLY")))
                .andExpect(jsonPath("$[*].code", hasItem("YEARLY")))
                .andExpect(jsonPath("$[?(@.code=='MONTHLY')].price").value(hasItem(299.0)))
                .andExpect(jsonPath("$[?(@.code=='QUARTERLY')].price").value(hasItem(799.0)))
                .andExpect(jsonPath("$[?(@.code=='YEARLY')].price").value(hasItem(2499.0)))
                .andExpect(jsonPath("$[?(@.code=='MONTHLY')].durationMonths").value(hasItem(1)))
                .andExpect(jsonPath("$[?(@.code=='QUARTERLY')].durationMonths").value(hasItem(3)))
                .andExpect(jsonPath("$[?(@.code=='YEARLY')].durationMonths").value(hasItem(12)));
    }

    @Test
    void catalogExposesConfigurableTiersAndBenefits() throws Exception {
        mockMvc.perform(get("/api/v1/catalog"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tiers", hasSize(greaterThanOrEqualTo(3))))
                .andExpect(jsonPath("$.tiers[*].code", hasItem("SILVER")))
                .andExpect(jsonPath("$.tiers[*].code", hasItem("GOLD")))
                .andExpect(jsonPath("$.tiers[*].code", hasItem("PLATINUM")))
                .andExpect(jsonPath("$.tiers[?(@.code=='SILVER')].benefits[*].code").value(hasItem("DISCOUNT_5")))
                .andExpect(jsonPath("$.tiers[?(@.code=='GOLD')].benefits[*].code").value(hasItem("FREE_DELIVERY")))
                .andExpect(jsonPath("$.tiers[?(@.code=='PLATINUM')].benefits[*].discountPercent").value(hasItem(15.0)));
    }

    @Test
    void subscribeCreatesActiveMembershipWithExpiry() throws Exception {
        mockMvc.perform(post("/api/v1/users/{userId}/memberships/subscribe", aliceId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new SubscribeRequest("MONTHLY", "SILVER"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.planCode").value("MONTHLY"))
                .andExpect(jsonPath("$.tierCode").value("SILVER"))
                .andExpect(jsonPath("$.expiresAt").isNotEmpty())
                .andExpect(jsonPath("$.expired").value(false));

        mockMvc.perform(get("/api/v1/users/{userId}/memberships/current", aliceId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.planCode").value("MONTHLY"))
                .andExpect(jsonPath("$.benefits[*].code", hasItem("DISCOUNT_5")));
    }

    @Test
    void subscribeRejectsUnknownPlanAndDuplicateActiveMembership() throws Exception {
        mockMvc.perform(post("/api/v1/users/{userId}/memberships/subscribe", aliceId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new SubscribeRequest("WEEKLY", "SILVER"))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("PLAN_NOT_FOUND"));

        mockMvc.perform(post("/api/v1/users/{userId}/memberships/subscribe", aliceId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new SubscribeRequest("MONTHLY", "SILVER"))))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/users/{userId}/memberships/subscribe", aliceId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new SubscribeRequest("YEARLY", "GOLD"))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INVALID_SUBSCRIPTION"));
    }

    @Test
    void subscribeRejectsUnknownUserAndUnknownTier() throws Exception {
        mockMvc.perform(post("/api/v1/users/{userId}/memberships/subscribe", 99999)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new SubscribeRequest("MONTHLY", "SILVER"))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("USER_NOT_FOUND"));

        mockMvc.perform(post("/api/v1/users/{userId}/memberships/subscribe", aliceId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new SubscribeRequest("MONTHLY", "DIAMOND"))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("TIER_NOT_FOUND"));
    }

    @Test
    void upgradeAndDowngradeChangeTierAndRejectInvalidTransitions() throws Exception {
        mockMvc.perform(post("/api/v1/users/{userId}/memberships/subscribe", aliceId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new SubscribeRequest("QUARTERLY", "SILVER"))))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/users/{userId}/memberships/upgrade", aliceId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ChangeTierRequest("GOLD"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tierCode").value("GOLD"));

        mockMvc.perform(post("/api/v1/users/{userId}/memberships/upgrade", aliceId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ChangeTierRequest("SILVER"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_TIER_TRANSITION"));

        mockMvc.perform(post("/api/v1/users/{userId}/memberships/downgrade", aliceId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ChangeTierRequest("SILVER"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tierCode").value("SILVER"));

        mockMvc.perform(post("/api/v1/users/{userId}/memberships/downgrade", aliceId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ChangeTierRequest("PLATINUM"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_TIER_TRANSITION"));
    }

    @Test
    void cancelSucceedsThenRejectsSecondCancel() throws Exception {
        mockMvc.perform(post("/api/v1/users/{userId}/memberships/subscribe", aliceId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new SubscribeRequest("YEARLY", "GOLD"))))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/users/{userId}/memberships/cancel", aliceId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"))
                .andExpect(jsonPath("$.cancelledAt").isNotEmpty());

        mockMvc.perform(post("/api/v1/users/{userId}/memberships/cancel", aliceId))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INVALID_CANCELLATION"));

        mockMvc.perform(get("/api/v1/users/{userId}/memberships/current", aliceId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));

        mockMvc.perform(post("/api/v1/users/{userId}/memberships/subscribe", aliceId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new SubscribeRequest("MONTHLY", "SILVER"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.planCode").value("MONTHLY"));
    }

    @Test
    void orderCountRuleMovesMemberToGold() throws Exception {
        subscribeSilver(aliceId);

        mockMvc.perform(put("/api/v1/users/{userId}/order-metrics", aliceId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new OrderMetricsRequest(10, BigDecimal.ZERO, null))))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/users/{userId}/memberships/evaluate-tier", aliceId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tierCode").value("GOLD"));
    }

    @Test
    void monthlyOrderValueRuleMovesMemberToGold() throws Exception {
        subscribeSilver(caraId);

        mockMvc.perform(put("/api/v1/users/{userId}/order-metrics", caraId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new OrderMetricsRequest(0, new BigDecimal("5000.00"), null))))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/users/{userId}/memberships/evaluate-tier", caraId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tierCode").value("GOLD"));
    }

    @Test
    void cohortRuleMovesPremiumUserToPlatinum() throws Exception {
        mockMvc.perform(post("/api/v1/users/{userId}/memberships/subscribe", bobId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new SubscribeRequest("MONTHLY", "SILVER"))))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/users/{userId}/memberships/evaluate-tier", bobId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tierCode").value("PLATINUM"))
                .andExpect(jsonPath("$.benefits[*].code", hasItem("PRIORITY_SUPPORT")));
    }

    @Test
    void evaluateLeavesTierUnchangedWhenNoRuleMatches() throws Exception {
        subscribeSilver(aliceId);

        mockMvc.perform(post("/api/v1/users/{userId}/memberships/evaluate-tier", aliceId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tierCode").value("SILVER"));
    }

    private void subscribeSilver(Long userId) throws Exception {
        mockMvc.perform(post("/api/v1/users/{userId}/memberships/subscribe", userId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new SubscribeRequest("MONTHLY", "SILVER"))))
                .andExpect(status().isCreated());
    }
}
