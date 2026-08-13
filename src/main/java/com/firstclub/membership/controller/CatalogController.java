package com.firstclub.membership.controller;

import com.firstclub.membership.dto.CatalogResponse;
import com.firstclub.membership.dto.PlanResponse;
import com.firstclub.membership.dto.TierResponse;
import com.firstclub.membership.service.CatalogService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/catalog")
public class CatalogController {

    private final CatalogService catalogService;

    public CatalogController(CatalogService catalogService) {
        this.catalogService = catalogService;
    }

    @GetMapping
    public CatalogResponse getCatalog() {
        return catalogService.getCatalog();
    }

    @GetMapping("/plans")
    public List<PlanResponse> getPlans() {
        return catalogService.getCatalog().plans();
    }

    @GetMapping("/tiers")
    public List<TierResponse> getTiers() {
        return catalogService.getCatalog().tiers();
    }
}
