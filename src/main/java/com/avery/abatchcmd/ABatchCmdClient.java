package com.avery.abatchcmd;

import com.avery.abatchcmd.compat.ScreenCompat;
import com.avery.abatchcmd.core.BatchConfig;
import com.avery.abatchcmd.core.BatchExecutionQueue;
import com.avery.abatchcmd.core.PresetStore;
import com.avery.abatchcmd.ui.BatchCommandScreen;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.List;

/**
 * aBatchCmd 客戶端進入點：註冊 /batch 指令、聊天框按鈕、多行貼上攔截與 tick 執行佇列。
 */
public class ABatchCmdClient implements ClientModInitializer {
    public static final String MOD_ID = "abatchcmd";

    private static PresetStore presetStore;
    private static BatchConfig config;
    private static final BatchExecutionQueue EXECUTION_QUEUE = new BatchExecutionQueue();

    @Override
    public void onInitializeClient() {
        presetStore = new PresetStore(FabricLoader.getInstance().getConfigDir());
        config = presetStore.load();

        registerClientCommand();
        registerTickHandler();
        registerChatScreenHooks();
    }

    public static BatchConfig getConfig() {
        return config;
    }

    public static void saveConfig() {
        if (presetStore != null && config != null) {
            presetStore.save(config);
        }
    }

    public static BatchExecutionQueue getExecutionQueue() {
        return EXECUTION_QUEUE;
    }

    /**
     * 啟動批次指令執行佇列（單次執行）。
     */
    public static void startBatch(List<String> commands) {
        startBatch(commands, 1, false);
    }

    /**
     * 啟動批次指令執行佇列，支援指定重複次數或無限迴圈模式。
     */
    public static void startBatch(List<String> commands, int repeatCount, boolean infinite) {
        Minecraft client = Minecraft.getInstance();
        if (commands == null || commands.isEmpty()) {
            showActionBar(client, Component.translatable("abatchcmd.status.empty"));
            return;
        }
        EXECUTION_QUEUE.enqueue(commands, config.getDelayTicks(), repeatCount, infinite);
        if (EXECUTION_QUEUE.isInfinite()) {
            showActionBar(
                client,
                Component.translatable("abatchcmd.status.running_infinite", 1, 0)
            );
        } else {
            showActionBar(
                client,
                Component.translatable("abatchcmd.status.running", 0, EXECUTION_QUEUE.getTotal())
            );
        }
    }

    /**
     * 取消目前執行中的佇列並提示進度。
     */
    public static void cancelBatch() {
        cancelBatch(false);
    }

    /**
     * 取消目前執行中的佇列；若由指令觸發且無任務執行時可提示使用者。
     */
    public static void cancelBatch(boolean notifyIfIdle) {
        Minecraft client = Minecraft.getInstance();
        if (!EXECUTION_QUEUE.isRunning()) {
            if (notifyIfIdle) {
                showActionBar(client, Component.translatable("abatchcmd.status.not_running"));
            }
            return;
        }
        int sent = EXECUTION_QUEUE.getSent();
        if (EXECUTION_QUEUE.isInfinite()) {
            int round = EXECUTION_QUEUE.getCurrentRound();
            EXECUTION_QUEUE.cancel();
            showActionBar(client, Component.translatable("abatchcmd.status.cancelled_infinite", round, sent));
        } else {
            int total = EXECUTION_QUEUE.getTotal();
            EXECUTION_QUEUE.cancel();
            showActionBar(client, Component.translatable("abatchcmd.status.cancelled", sent, total));
        }
    }

    private void registerClientCommand() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
            dispatcher.register(ClientCommands.literal("batch")
                .executes(ctx -> {
                    Minecraft client = Minecraft.getInstance();
                    client.execute(() -> ScreenCompat.setScreen(client, new BatchCommandScreen(null, "")));
                    return 1;
                })
                .then(ClientCommands.literal("stop").executes(ctx -> {
                    cancelBatch(true);
                    return 1;
                }))
                .then(ClientCommands.literal("cancel").executes(ctx -> {
                    cancelBatch(true);
                    return 1;
                }))
            )
        );
    }

    private void registerTickHandler() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null || client.getConnection() == null) {
                if (EXECUTION_QUEUE.isRunning()) {
                    EXECUTION_QUEUE.cancel();
                }
                return;
            }
            if (!EXECUTION_QUEUE.isRunning()) {
                return;
            }
            boolean dispatched = EXECUTION_QUEUE.tick(cmd -> client.getConnection().sendCommand(cmd));
            if (dispatched) {
                if (EXECUTION_QUEUE.isRunning()) {
                    if (EXECUTION_QUEUE.isInfinite()) {
                        showActionBar(
                            client,
                            Component.translatable(
                                "abatchcmd.status.running_infinite",
                                EXECUTION_QUEUE.getCurrentRound(),
                                EXECUTION_QUEUE.getSent()
                            )
                        );
                    } else {
                        showActionBar(
                            client,
                            Component.translatable(
                                "abatchcmd.status.running",
                                EXECUTION_QUEUE.getSent(),
                                EXECUTION_QUEUE.getTotal()
                            )
                        );
                    }
                } else {
                    showActionBar(
                        client,
                        Component.translatable("abatchcmd.status.done", EXECUTION_QUEUE.getTotal())
                    );
                }
            }
        });
    }

    private void registerChatScreenHooks() {
        ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
            if (!(screen instanceof ChatScreen)) {
                return;
            }
            // 在聊天輸入框上方右側加入精簡「批次」按鈕，不遮擋原版輸入列
            int btnWidth = 44;
            int btnHeight = 16;
            int btnX = scaledWidth - btnWidth - 4;
            int btnY = scaledHeight - 32;

            Button openButton = Button.builder(
                Component.translatable("abatchcmd.button.open"),
                button -> {
                    String initial = extractChatInput(screen);
                    ScreenCompat.setScreen(client, new BatchCommandScreen(null, initial));
                }
            ).bounds(btnX, btnY, btnWidth, btnHeight).build();

            Screens.getWidgets(screen).add(openButton);

            // 攔截聊天框貼上多行內容，自動開啟批次視窗
            ScreenKeyboardEvents.allowKeyPress(screen).register((s, keyEvent) -> {
                if (!config.isInterceptMultilinePaste()) {
                    return true;
                }
                if (keyEvent.key() == InputConstants.KEY_V && keyEvent.hasControlDown()) {
                    String clipboard = client.keyboardHandler.getClipboard();
                    if (clipboard != null && (clipboard.indexOf('\n') >= 0 || clipboard.indexOf('\r') >= 0)) {
                        ScreenCompat.setScreen(client, new BatchCommandScreen(null, clipboard));
                        return false;
                    }
                }
                return true;
            });
        });
    }

    private String extractChatInput(Screen screen) {
        if (screen.getFocused() instanceof EditBox editBox) {
            return editBox.getValue();
        }
        return "";
    }

    private static void showActionBar(Minecraft client, Component message) {
        if (client.player != null) {
            client.player.sendOverlayMessage(message);
        }
    }
}
