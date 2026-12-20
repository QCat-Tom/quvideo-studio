package com.quvideo.studio.simulation.controller;

import com.quvideo.studio.simulation.dto.SimulationResponse;
import com.quvideo.studio.simulation.dto.SimulationUpdateRequest;
import com.quvideo.studio.simulation.service.SimulationService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * studio.simulation.enabled=false 时该控制器不注册，/api/dev/** 自然返回 404。
 */
@RestController
@RequestMapping("/api/dev/simulation")
@ConditionalOnProperty(prefix = "studio.simulation", name = "enabled", havingValue = "true", matchIfMissing = true)
public class SimulationController {

    private final SimulationService simulationService;

    public SimulationController(SimulationService simulationService) {
        this.simulationService = simulationService;
    }

    @GetMapping
    public SimulationResponse getSettings() {
        return simulationService.getSettings();
    }

    @PutMapping
    public SimulationResponse updateSettings(@RequestBody SimulationUpdateRequest request) {
        return simulationService.update(request);
    }
}
