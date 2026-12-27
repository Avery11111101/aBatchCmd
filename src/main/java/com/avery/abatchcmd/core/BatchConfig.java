package com.avery.abatchcmd.core;

import java.util.ArrayList;
import java.util.List;

/**
 * 模組設定資料結構，供 JSON 序列化與 UI 綁定使用。
 */
public class BatchConfig {
    private int delayTicks = 4;
    private boolean splitGive = true;
    private int giveStackLimit = 64;
    private boolean filterMarkdown = true;
    private boolean interceptMultilinePaste = true;
    private int repeatCount = 1;
    private List<PresetEntry> presets = new ArrayList<>();

    public int getDelayTicks() {
        return delayTicks;
    }

    public void setDelayTicks(int delayTicks) {
        this.delayTicks = Math.max(0, Math.min(40, delayTicks));
    }

    public boolean isSplitGive() {
        return splitGive;
    }

    public void setSplitGive(boolean splitGive) {
        this.splitGive = splitGive;
    }

    public int getGiveStackLimit() {
        return giveStackLimit;
    }

    public void setGiveStackLimit(int giveStackLimit) {
        this.giveStackLimit = Math.max(1, Math.min(6400, giveStackLimit));
    }

    public boolean isFilterMarkdown() {
        return filterMarkdown;
    }

    public void setFilterMarkdown(boolean filterMarkdown) {
        this.filterMarkdown = filterMarkdown;
    }

    public boolean isInterceptMultilinePaste() {
        return interceptMultilinePaste;
    }

    public void setInterceptMultilinePaste(boolean interceptMultilinePaste) {
        this.interceptMultilinePaste = interceptMultilinePaste;
    }

    public int getRepeatCount() {
        return repeatCount;
    }

    public void setRepeatCount(int repeatCount) {
        this.repeatCount = Math.max(1, Math.min(99999, repeatCount));
    }

    public List<PresetEntry> getPresets() {
        if (presets == null) {
            presets = new ArrayList<>();
        }
        return presets;
    }

    public void setPresets(List<PresetEntry> presets) {
        this.presets = presets == null ? new ArrayList<>() : presets;
    }

    /**
     * 確保設定值在合法範圍內。
     */
    public void sanitize() {
        setDelayTicks(delayTicks);
        setGiveStackLimit(giveStackLimit);
        setRepeatCount(repeatCount);
        if (presets == null) {
            presets = new ArrayList<>();
        }
    }
}
