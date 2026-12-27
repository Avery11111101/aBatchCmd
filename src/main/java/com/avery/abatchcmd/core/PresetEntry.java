package com.avery.abatchcmd.core;

/**
 * 常用指令範本項目。
 */
public class PresetEntry {
    private String name;
    private String content;

    public PresetEntry() {
        this("", "");
    }

    public PresetEntry(String name, String content) {
        this.name = name == null ? "" : name;
        this.content = content == null ? "" : content;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name == null ? "" : name;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content == null ? "" : content;
    }
}
