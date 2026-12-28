package com.tickaccelerator.client;

import com.tickaccelerator.accel.DurationOption;
import com.tickaccelerator.accel.Multiplier;
import com.tickaccelerator.net.ModNetwork;
import com.tickaccelerator.net.SetGearPayload;
import com.tickaccelerator.net.UiState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Client-side control panel. It is a plain {@link Screen} (no container menu), so the server does not keep any
 * inventory-like state in sync; every button simply sends a small validated packet.
 */
public final class AccelerationScreen extends Screen {
    private static final int PANEL_WIDTH = 420;
    private static final int PANEL_HEIGHT = 240;

    private static final int COLOR_SECTION = 0xFF8FB8D8;
    private static final int COLOR_VALUE = 0xFFE8F3FF;
    private static final int COLOR_INACTIVE = 0xFF8798AA;
    private static final int COLOR_ACTIVE = 0xFF73EDB8;
    private static final int COLOR_HINT = 0xFF7C8FA4;
    private static final int COLOR_TITLE = 0xFFF3FAFF;

    private final List<GearButton> multiplierButtons = new ArrayList<>();
    private final List<GearButton> durationButtons = new ArrayList<>();

    private UiState state;
    private int left;
    private int top;
    private Button cancelButton;
    private Button applyButton;

    public AccelerationScreen(UiState state) {
        super(Component.translatable("screen.tickaccelerator.title"));
        this.state = state;
    }

    @Override
    protected void init() {
        super.init();
        this.left = (this.width - PANEL_WIDTH) / 2;
        this.top = Math.max(0, (this.height - PANEL_HEIGHT) / 2);
        this.multiplierButtons.clear();
        this.durationButtons.clear();

        for (int i = 0; i < Multiplier.VALUES.length; i++) {
            int index = i;
            GearButton button = new GearButton(
                    this.px(34 + i * 72), this.py(56), 64, 22,
                    Component.literal(Multiplier.VALUES[i].label()),
                    this.state.multiplierIndex() == i,
                    pressed -> this.onMultiplierSelected(index));
            button.setTooltip(Tooltip.create(Component.translatable("screen.tickaccelerator.tooltip.multiplier")));
            this.multiplierButtons.add(button);
            this.addRenderableWidget(button);
        }

        for (int i = 0; i < DurationOption.VALUES.length; i++) {
            int index = i;
            GearButton button = new GearButton(
                    this.px(44 + i * 116), this.py(104), 100, 22,
                    DurationOption.VALUES[i].label(),
                    this.state.durationIndex() == i,
                    pressed -> this.onDurationSelected(index));
            button.setTooltip(Tooltip.create(Component.translatable("screen.tickaccelerator.tooltip.duration")));
            this.durationButtons.add(button);
            this.addRenderableWidget(button);
        }

        this.cancelButton = Button.builder(
                        Component.translatable("screen.tickaccelerator.cancel"),
                        pressed -> this.toggleCancelMode())
                .bounds(this.px(30), this.py(198), 126, 22)
                .tooltip(Tooltip.create(Component.translatable("screen.tickaccelerator.tooltip.cancel")))
                .build();
        this.addRenderableWidget(this.cancelButton);

        this.applyButton = Button.builder(
                        Component.translatable("screen.tickaccelerator.apply"),
                        pressed -> ModNetwork.sendApplyCurrent())
                .bounds(this.px(164), this.py(198), 146, 22)
                .tooltip(Tooltip.create(Component.translatable("screen.tickaccelerator.tooltip.apply")))
                .build();
        this.addRenderableWidget(this.applyButton);

        Button doneButton = Button.builder(
                        Component.translatable("screen.tickaccelerator.done"),
                        pressed -> Minecraft.getInstance().setScreen(null))
                .bounds(this.px(318), this.py(198), 72, 22)
                .tooltip(Tooltip.create(Component.translatable("screen.tickaccelerator.tooltip.done")))
                .build();
        this.addRenderableWidget(doneButton);

        this.refreshWidgetStates();
    }

    private int px(int offset) {
        return this.left + offset;
    }

    private int py(int offset) {
        return this.top + offset;
    }

    /**
     * Called by the client packet handler when the server sends a fresh state for an open panel.
     */
    public void updateState(UiState newState) {
        if (newState == null) {
            return;
        }
        this.state = newState;
        this.refreshWidgetStates();
    }

    private void onMultiplierSelected(int index) {
        if (index < 0 || index >= Multiplier.VALUES.length) {
            return;
        }
        // Optimistic highlight; the server echoes the authoritative state right after validating the index.
        this.state = this.state.withMultiplierIndex(index);
        this.refreshWidgetStates();
        ModNetwork.sendSetGear(SetGearPayload.KIND_MULTIPLIER, index);
    }

    private void onDurationSelected(int index) {
        if (index < 0 || index >= DurationOption.VALUES.length) {
            return;
        }
        this.state = this.state.withDurationIndex(index);
        this.refreshWidgetStates();
        ModNetwork.sendSetGear(SetGearPayload.KIND_DURATION, index);
    }

    private void refreshWidgetStates() {
        for (int i = 0; i < this.multiplierButtons.size(); i++) {
            this.multiplierButtons.get(i).setSelected(i == this.state.multiplierIndex());
        }
        for (int i = 0; i < this.durationButtons.size(); i++) {
            this.durationButtons.get(i).setSelected(i == this.state.durationIndex());
        }
        if (this.cancelButton != null) {
            this.cancelButton.setMessage(Component.translatable(this.state.cancelMode()
                    ? "screen.tickaccelerator.cancel.exit"
                    : "screen.tickaccelerator.cancel"));
        }
        if (this.applyButton != null) {
            this.applyButton.active = this.state.hasTarget() && !this.state.cancelMode();
        }
    }

    private void toggleCancelMode() {
        boolean active = !this.state.cancelMode();
        // Set the local prediction flag immediately, then let the server confirm the authoritative mode.
        ClientCancelMode.set(active);
        ModNetwork.sendSetCancelMode(active);
        Minecraft.getInstance().setScreen(null);
    }

    private long currentGameTime() {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft.level == null ? 0L : minecraft.level.getGameTime();
    }

    private boolean isTargetActive() {
        if (!this.state.hasTarget() || !this.state.targetActive() || this.state.activeMultiplier() <= 0) {
            return false;
        }
        return this.state.targetEndGameTime() < 0L || this.currentGameTime() < this.state.targetEndGameTime();
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        this.refreshWidgetStates();
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        this.renderTexts(guiGraphics);
    }

    @Override
    public boolean isPauseScreen() {
        // The panel is a live control panel: keep the world (and the remaining-time display) running while it is open.
        return false;
    }

    private void renderTexts(GuiGraphics guiGraphics) {
        int x = this.left;
        int y = this.top;
        long gameTime = this.currentGameTime();

        this.drawFittedCentered(guiGraphics, this.title.getString(), x + PANEL_WIDTH / 2, y + 12, COLOR_TITLE,
                PANEL_WIDTH - 40);
        guiGraphics.drawString(this.font, Component.translatable("screen.tickaccelerator.multiplier"),
                x + 28, y + 42, COLOR_SECTION, false);
        guiGraphics.drawString(this.font, Component.translatable("screen.tickaccelerator.duration"),
                x + 28, y + 90, COLOR_SECTION, false);

        String machineText;
        int machineColor;
        if (this.state.hasTarget()) {
            String blockName = this.state.targetBlockKey().isEmpty()
                    ? Component.translatable("screen.tickaccelerator.unknown_machine").getString()
                    : Component.translatable(this.state.targetBlockKey()).getString();
            String coords = this.state.targetPos().getX() + ", "
                    + this.state.targetPos().getY() + ", "
                    + this.state.targetPos().getZ();
            machineText = Component.translatable("screen.tickaccelerator.machine_line", blockName, coords).getString();
            machineColor = COLOR_VALUE;
        } else {
            machineText = Component.translatable("screen.tickaccelerator.no_machine").getString();
            machineColor = COLOR_INACTIVE;
        }
        this.drawFitted(guiGraphics, machineText, x + 28, y + 143, machineColor, PANEL_WIDTH - 56);

        String effectText;
        int effectColor;
        if (this.isTargetActive()) {
            String multiplierText = this.state.activeMultiplier() + "x";
            String timeText;
            if (this.state.targetEndGameTime() < 0L) {
                timeText = Component.translatable("duration.tickaccelerator.permanent").getString();
            } else {
                long remaining = Math.max(0L, this.state.targetEndGameTime() - gameTime);
                long seconds = (remaining + 19L) / 20L;
                timeText = Component.translatable("screen.tickaccelerator.remaining_seconds", seconds).getString();
            }
            effectText = Component.translatable("screen.tickaccelerator.effect_line", multiplierText, timeText)
                    .getString();
            effectColor = COLOR_ACTIVE;
        } else {
            effectText = Component.translatable("screen.tickaccelerator.no_effect").getString();
            effectColor = COLOR_INACTIVE;
        }
        this.drawFitted(guiGraphics, effectText, x + 28, y + 157, effectColor, PANEL_WIDTH - 56);
        String hintKey = this.state.cancelMode()
                ? "screen.tickaccelerator.hint.cancel_mode"
                : "screen.tickaccelerator.hint";
        this.drawFitted(guiGraphics, Component.translatable(hintKey).getString(),
                x + 28, y + 173, COLOR_HINT, PANEL_WIDTH - 56);
    }

    private void drawFitted(GuiGraphics guiGraphics, String text, int x, int y, int color, int maxWidth) {
        guiGraphics.drawString(this.font, this.fit(text, maxWidth), x, y, color, false);
    }

    private void drawFittedCentered(GuiGraphics guiGraphics, String text, int centerX, int y, int color, int maxWidth) {
        guiGraphics.drawCenteredString(this.font, this.fit(text, maxWidth), centerX, y, color);
    }

    private String fit(String text, int maxWidth) {
        if (this.font.width(text) <= maxWidth) {
            return text;
        }
        String ellipsis = "...";
        return this.font.plainSubstrByWidth(text, Math.max(0, maxWidth - this.font.width(ellipsis))) + ellipsis;
    }

    @Override
    public void renderBackground(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(guiGraphics, mouseX, mouseY, partialTick);

        int x = this.left;
        int y = this.top;
        int right = x + PANEL_WIDTH;
        int bottom = y + PANEL_HEIGHT;

        // Soft drop shadow, outer frame, and the dark blue panel body.
        guiGraphics.fill(x + 6, y + 8, right + 6, bottom + 8, 0x66000000);
        guiGraphics.fill(x - 2, y - 2, right + 2, bottom + 2, 0xFF2F536F);
        guiGraphics.fill(x - 1, y - 1, right + 1, bottom + 1, 0xFF0B1219);
        guiGraphics.fillGradient(x, y, right, bottom, 0xFA1A2B3A, 0xFA0D161F);

        // Header band and accent line.
        guiGraphics.fillGradient(x + 2, y + 2, right - 2, y + 34, 0xFF274861, 0xFF172A3A);
        guiGraphics.fillGradient(x + 2, y + 34, right - 2, y + 36, 0xFF43B7E6, 0xFF266D96);

        // Three subtle cards: multiplier, duration, current machine status.
        guiGraphics.fill(x + 18, y + 37, right - 18, y + 84, 0x4D0A121A);
        guiGraphics.fill(x + 18, y + 85, right - 18, y + 132, 0x4D0A121A);
        guiGraphics.fill(x + 18, y + 136, right - 18, y + 191, 0x4D0A121A);
        guiGraphics.renderOutline(x + 18, y + 37, PANEL_WIDTH - 36, 47, 0x334E6F8B);
        guiGraphics.renderOutline(x + 18, y + 85, PANEL_WIDTH - 36, 47, 0x334E6F8B);
        guiGraphics.renderOutline(x + 18, y + 136, PANEL_WIDTH - 36, 55, 0x334E6F8B);
    }
}
