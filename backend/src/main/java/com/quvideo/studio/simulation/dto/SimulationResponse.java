package com.quvideo.studio.simulation.dto;

import java.util.Map;

public class SimulationResponse {

    private final boolean enabled;
    private final Map<String, Long> delaysMs;
    private final String failStage;
    private final String failReason;

    public SimulationResponse(boolean enabled, Map<String, Long> delaysMs, String failStage, String failReason) {
        this.enabled = enabled;
        this.delaysMs = delaysMs;
        this.failStage = failStage;
        this.failReason = failReason;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public Map<String, Long> getDelaysMs() {
        return delaysMs;
    }

    public String getFailStage() {
        return failStage;
    }

    public String getFailReason() {
        return failReason;
    }
}
