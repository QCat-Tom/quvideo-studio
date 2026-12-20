package com.quvideo.studio.simulation.dto;

import java.util.Map;

/**
 * PUT 请求体：字段均可选，未传字段保持当前值；显式传 null 的 failStage 表示关闭失败模拟。
 * Jackson 对显式 null 同样调用 setter，因此用 xxxPresent 标记区分「未传」与「传 null」。
 */
public class SimulationUpdateRequest {

    private Map<String, Long> delaysMs;
    private String failStage;
    private String failReason;
    private boolean failStagePresent;
    private boolean failReasonPresent;

    public Map<String, Long> getDelaysMs() {
        return delaysMs;
    }

    public void setDelaysMs(Map<String, Long> delaysMs) {
        this.delaysMs = delaysMs;
    }

    public String getFailStage() {
        return failStage;
    }

    public void setFailStage(String failStage) {
        this.failStage = failStage;
        this.failStagePresent = true;
    }

    public String getFailReason() {
        return failReason;
    }

    public void setFailReason(String failReason) {
        this.failReason = failReason;
        this.failReasonPresent = true;
    }

    public boolean isFailStagePresent() {
        return failStagePresent;
    }

    public boolean isFailReasonPresent() {
        return failReasonPresent;
    }
}
