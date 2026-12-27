package com.avery.abatchcmd.ui;

import com.avery.abatchcmd.ABatchCmdClient;
import com.avery.abatchcmd.compat.ScreenCompat;
import com.avery.abatchcmd.core.BatchConfig;
import com.avery.abatchcmd.core.CommandPipeline;
import com.avery.abatchcmd.core.PipelineResult;
import com.avery.abatchcmd.core.PresetEntry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.List;

/**
 * 批次多行指令編輯、預覽、範本管理與執行畫面。
 */
public class BatchCommandScreen extends BatchCommandScreenBase {
    private static final int MARGIN = 12;
    private static final int GAP = 8;

    private final Screen parent;
    private String draftText;
    private int selectedPresetIndex = 0;
    private boolean infiniteLoop = false;
    private PipelineResult currentPreview = new PipelineResult(List.of(), 0, 0, 0);

    private MultiLineEditBox inputBox;
    private EditBox presetNameBox;
    private EditBox repeatCountBox;
    private Button splitToggleBtn;
    private Button filterToggleBtn;
    private Button pasteToggleBtn;
    private Button delayBtn;
    private Button limitBtn;
    private Button loadPresetBtn;
    private Button loopModeBtn;

    public BatchCommandScreen(Screen parent, String initialText) {
        super(Component.translatable("abatchcmd.screen.title"));
        this.parent = parent;
        this.draftText = initialText == null ? "" : initialText;
    }

    @Override
    protected void init() {
        BatchConfig cfg = ABatchCmdClient.getConfig();

        int usableWidth = this.width - MARGIN * 2;
        int leftWidth = Math.max(160, (usableWidth - GAP) / 2);
        int topY = 44;
        int bottomReserve = 78;
        int boxHeight = Math.max(80, this.height - topY - bottomReserve);

        // 左側：多行指令輸入框
        this.inputBox = MultiLineEditBox.builder()
            .setX(MARGIN)
            .setY(topY)
            .build(this.font, leftWidth, boxHeight, Component.translatable("abatchcmd.label.input"));
        this.inputBox.setCharacterLimit(32767);
        this.inputBox.setValue(this.draftText);
        this.inputBox.setValueListener(text -> {
            this.draftText = text;
            refreshPreview();
        });
        this.addRenderableWidget(this.inputBox);
        this.setInitialFocus(this.inputBox);

        // 上方快捷操作與範本列
        int toolbarY = 20;
        this.addRenderableWidget(Button.builder(
            Component.translatable("abatchcmd.button.paste"),
            btn -> pasteFromClipboard()
        ).bounds(MARGIN, toolbarY, 72, 20).build());

        this.addRenderableWidget(Button.builder(
            Component.translatable("abatchcmd.button.clear"),
            btn -> {
                this.draftText = "";
                this.inputBox.setValue("");
                refreshPreview();
            }
        ).bounds(MARGIN + 76, toolbarY, 44, 20).build());

        this.addRenderableWidget(Button.builder(
            Component.translatable("abatchcmd.button.preview"),
            btn -> refreshPreview()
        ).bounds(MARGIN + 124, toolbarY, 64, 20).build());

        int presetX = MARGIN + leftWidth + GAP;
        int nameW = Math.max(70, leftWidth - 156);
        this.presetNameBox = new EditBox(
            this.font,
            presetX,
            toolbarY,
            nameW,
            20,
            Component.translatable("abatchcmd.label.preset_name")
        );
        this.presetNameBox.setHint(Component.translatable("abatchcmd.label.preset_name"));
        this.addRenderableWidget(this.presetNameBox);

        this.addRenderableWidget(Button.builder(
            Component.translatable("abatchcmd.button.save_preset"),
            btn -> savePreset()
        ).bounds(presetX + nameW + 4, toolbarY, 54, 20).build());

        this.loadPresetBtn = this.addRenderableWidget(Button.builder(
            presetButtonLabel(),
            btn -> cycleAndLoadPreset()
        ).bounds(presetX + nameW + 62, toolbarY, 58, 20).build());

        this.addRenderableWidget(Button.builder(
            Component.literal("✕"),
            btn -> deleteCurrentPreset()
        ).bounds(presetX + nameW + 124, toolbarY, 24, 20).build());

        // 底部設定切換列
        int settingsY = this.height - 56;
        this.splitToggleBtn = this.addRenderableWidget(Button.builder(
            toggleLabel("abatchcmd.toggle.split_give", cfg.isSplitGive()),
            btn -> {
                cfg.setSplitGive(!cfg.isSplitGive());
                btn.setMessage(toggleLabel("abatchcmd.toggle.split_give", cfg.isSplitGive()));
                ABatchCmdClient.saveConfig();
                refreshPreview();
            }
        ).bounds(MARGIN, settingsY, 84, 20).build());

        this.filterToggleBtn = this.addRenderableWidget(Button.builder(
            toggleLabel("abatchcmd.toggle.filter_md", cfg.isFilterMarkdown()),
            btn -> {
                cfg.setFilterMarkdown(!cfg.isFilterMarkdown());
                btn.setMessage(toggleLabel("abatchcmd.toggle.filter_md", cfg.isFilterMarkdown()));
                ABatchCmdClient.saveConfig();
                refreshPreview();
            }
        ).bounds(MARGIN + 88, settingsY, 78, 20).build());

        this.pasteToggleBtn = this.addRenderableWidget(Button.builder(
            toggleLabel("abatchcmd.toggle.intercept_paste", cfg.isInterceptMultilinePaste()),
            btn -> {
                cfg.setInterceptMultilinePaste(!cfg.isInterceptMultilinePaste());
                btn.setMessage(toggleLabel("abatchcmd.toggle.intercept_paste", cfg.isInterceptMultilinePaste()));
                ABatchCmdClient.saveConfig();
            }
        ).bounds(MARGIN + 170, settingsY, 84, 20).build());

        this.delayBtn = this.addRenderableWidget(Button.builder(
            Component.translatable("abatchcmd.label.delay", cfg.getDelayTicks()),
            btn -> {
                int next = switch (cfg.getDelayTicks()) {
                    case 0 -> 2;
                    case 2 -> 4;
                    case 4 -> 8;
                    case 8 -> 12;
                    case 12 -> 20;
                    default -> 0;
                };
                cfg.setDelayTicks(next);
                btn.setMessage(Component.translatable("abatchcmd.label.delay", next));
                ABatchCmdClient.saveConfig();
            }
        ).bounds(MARGIN + 258, settingsY, 82, 20).build());

        this.limitBtn = this.addRenderableWidget(Button.builder(
            Component.translatable("abatchcmd.label.stack_limit", cfg.getGiveStackLimit()),
            btn -> {
                int next = switch (cfg.getGiveStackLimit()) {
                    case 16 -> 32;
                    case 32 -> 64;
                    case 64 -> 128;
                    default -> 16;
                };
                cfg.setGiveStackLimit(next);
                btn.setMessage(Component.translatable("abatchcmd.label.stack_limit", next));
                ABatchCmdClient.saveConfig();
                refreshPreview();
            }
        ).bounds(MARGIN + 344, settingsY, 68, 20).build());

        // 最底列：執行 / 循環模式 / 次數 / 取消 / 關閉
        int actionY = this.height - 30;
        this.addRenderableWidget(Button.builder(
            Component.translatable("abatchcmd.button.execute"),
            btn -> {
                refreshPreview();
                int repeatCount = parseRepeatCount();
                cfg.setRepeatCount(repeatCount);
                ABatchCmdClient.saveConfig();
                ABatchCmdClient.startBatch(this.currentPreview.commands(), repeatCount, this.infiniteLoop);
                onClose();
            }
        ).bounds(MARGIN, actionY, 68, 20).build());

        this.loopModeBtn = this.addRenderableWidget(Button.builder(
            loopModeLabel(),
            btn -> {
                this.infiniteLoop = !this.infiniteLoop;
                btn.setMessage(loopModeLabel());
                this.repeatCountBox.setEditable(!this.infiniteLoop);
                this.repeatCountBox.active = !this.infiniteLoop;
            }
        ).bounds(MARGIN + 72, actionY, 58, 20).build());

        this.repeatCountBox = new EditBox(
            this.font,
            MARGIN + 134,
            actionY,
            46,
            20,
            Component.translatable("abatchcmd.label.repeat_count")
        );
        this.repeatCountBox.setMaxLength(5);
        this.repeatCountBox.setFilter(text -> text.isEmpty() || text.chars().allMatch(Character::isDigit));
        this.repeatCountBox.setValue(String.valueOf(cfg.getRepeatCount()));
        this.repeatCountBox.setHint(Component.translatable("abatchcmd.label.repeat_count"));
        this.repeatCountBox.setEditable(!this.infiniteLoop);
        this.repeatCountBox.active = !this.infiniteLoop;
        this.addRenderableWidget(this.repeatCountBox);

        this.addRenderableWidget(Button.builder(
            Component.translatable("abatchcmd.button.cancel"),
            btn -> ABatchCmdClient.cancelBatch()
        ).bounds(MARGIN + 186, actionY, 64, 20).build());

        this.addRenderableWidget(Button.builder(
            Component.translatable("abatchcmd.button.close"),
            btn -> onClose()
        ).bounds(this.width - MARGIN - 56, actionY, 56, 20).build());

        refreshPreview();
    }

    @Override
    protected void renderBatchOverlay(GuiGraphicsExtractor graphics) {
        graphics.centeredText(this.font, this.title, this.width / 2, 6, 0xFFFFFFFF);

        int usableWidth = this.width - MARGIN * 2;
        int leftWidth = Math.max(160, (usableWidth - GAP) / 2);
        int previewX = MARGIN + leftWidth + GAP;
        int previewY = 44;
        int previewW = usableWidth - leftWidth - GAP;
        int previewH = Math.max(80, this.height - previewY - 78);

        // 右側預覽面板底框
        graphics.fill(previewX, previewY, previewX + previewW, previewY + previewH, 0x90000000);
        graphics.outline(previewX, previewY, previewW, previewH, 0xFF666666);

        int cmdCount = this.currentPreview.commands().size();
        int repeatCount = parseRepeatCount();
        Component header;
        if (this.infiniteLoop) {
            header = Component.translatable(
                "abatchcmd.label.preview_infinite",
                cmdCount,
                this.currentPreview.skippedLines(),
                this.currentPreview.splitAdded()
            );
        } else if (repeatCount > 1) {
            header = Component.translatable(
                "abatchcmd.label.preview_repeat",
                cmdCount,
                repeatCount,
                cmdCount * (long) repeatCount,
                this.currentPreview.skippedLines(),
                this.currentPreview.splitAdded()
            );
        } else {
            header = Component.translatable(
                "abatchcmd.label.preview",
                cmdCount,
                this.currentPreview.skippedLines(),
                this.currentPreview.splitAdded()
            );
        }
        graphics.text(this.font, header, previewX + 6, previewY + 6, 0xFFFFFFAA, false);

        List<String> cmds = this.currentPreview.commands();
        int lineY = previewY + 20;
        int maxLines = Math.max(1, (previewH - 24) / 11);
        for (int i = 0; i < Math.min(cmds.size(), maxLines); i++) {
            String display = this.font.plainSubstrByWidth((i + 1) + ". /" + cmds.get(i), previewW - 12);
            graphics.text(this.font, display, previewX + 6, lineY, 0xFFE0E0E0, false);
            lineY += 11;
        }
        if (cmds.size() > maxLines) {
            graphics.text(
                this.font,
                "... +" + (cmds.size() - maxLines) + " more",
                previewX + 6,
                lineY,
                0xFFAAAAAA,
                false
            );
        }
    }

    @Override
    public void onClose() {
        ScreenCompat.setScreen(Minecraft.getInstance(), this.parent);
    }

    private void pasteFromClipboard() {
        String clipboard = Minecraft.getInstance().keyboardHandler.getClipboard();
        if (clipboard != null && !clipboard.isEmpty()) {
            this.draftText = clipboard;
            this.inputBox.setValue(clipboard);
            refreshPreview();
        }
    }

    private void refreshPreview() {
        this.currentPreview = CommandPipeline.process(this.draftText, ABatchCmdClient.getConfig());
    }

    private void savePreset() {
        String name = this.presetNameBox.getValue().trim();
        if (name.isEmpty()) {
            name = "範本 " + (ABatchCmdClient.getConfig().getPresets().size() + 1);
        }
        List<PresetEntry> presets = ABatchCmdClient.getConfig().getPresets();
        boolean updated = false;
        for (PresetEntry entry : presets) {
            if (entry.getName().equalsIgnoreCase(name)) {
                entry.setContent(this.draftText);
                updated = true;
                break;
            }
        }
        if (!updated) {
            presets.add(new PresetEntry(name, this.draftText));
            this.selectedPresetIndex = presets.size() - 1;
        }
        ABatchCmdClient.saveConfig();
        this.loadPresetBtn.setMessage(presetButtonLabel());
    }

    private void cycleAndLoadPreset() {
        List<PresetEntry> presets = ABatchCmdClient.getConfig().getPresets();
        if (presets.isEmpty()) {
            return;
        }
        if (this.selectedPresetIndex >= presets.size()) {
            this.selectedPresetIndex = 0;
        }
        PresetEntry entry = presets.get(this.selectedPresetIndex);
        this.draftText = entry.getContent();
        this.inputBox.setValue(this.draftText);
        this.presetNameBox.setValue(entry.getName());
        this.selectedPresetIndex = (this.selectedPresetIndex + 1) % presets.size();
        this.loadPresetBtn.setMessage(presetButtonLabel());
        refreshPreview();
    }

    private void deleteCurrentPreset() {
        List<PresetEntry> presets = ABatchCmdClient.getConfig().getPresets();
        if (presets.isEmpty()) {
            return;
        }
        String name = this.presetNameBox.getValue().trim();
        if (!name.isEmpty()) {
            presets.removeIf(p -> p.getName().equalsIgnoreCase(name));
        } else {
            int idx = Math.min(this.selectedPresetIndex, presets.size() - 1);
            presets.remove(idx);
        }
        this.selectedPresetIndex = 0;
        ABatchCmdClient.saveConfig();
        this.loadPresetBtn.setMessage(presetButtonLabel());
    }

    private Component presetButtonLabel() {
        int count = ABatchCmdClient.getConfig().getPresets().size();
        return Component.translatable("abatchcmd.button.load_preset").append(" (" + count + ")");
    }

    private Component toggleLabel(String key, boolean enabled) {
        return Component.translatable(key).append(enabled ? ": ✓" : ": ✕");
    }

    private Component loopModeLabel() {
        return Component.translatable(this.infiniteLoop ? "abatchcmd.button.loop_infinite" : "abatchcmd.button.loop_count");
    }

    private int parseRepeatCount() {
        if (this.repeatCountBox == null) {
            return ABatchCmdClient.getConfig().getRepeatCount();
        }
        String raw = this.repeatCountBox.getValue().trim();
        if (raw.isEmpty()) {
            return 1;
        }
        try {
            return Math.max(1, Math.min(99999, Integer.parseInt(raw)));
        } catch (NumberFormatException ignored) {
            return 1;
        }
    }
}
