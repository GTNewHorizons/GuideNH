package com.hfstudio.guidenh.client.capture.ui;

import java.awt.Desktop;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiScreen;

import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import com.hfstudio.guidenh.client.capture.CaptureCleanup;
import com.hfstudio.guidenh.client.capture.api.CaptureBackendControls;
import com.hfstudio.guidenh.client.capture.api.CaptureBatchController;
import com.hfstudio.guidenh.client.capture.api.CaptureExportRequest;
import com.hfstudio.guidenh.client.capture.api.CaptureGeometry;
import com.hfstudio.guidenh.client.capture.api.CaptureGeometryCatalog;
import com.hfstudio.guidenh.client.capture.api.CaptureInputOptions;
import com.hfstudio.guidenh.client.capture.api.CaptureOutputSize;
import com.hfstudio.guidenh.client.capture.api.CaptureRect;
import com.hfstudio.guidenh.client.capture.api.CaptureRegion;
import com.hfstudio.guidenh.client.capture.api.CaptureTarget;
import com.hfstudio.guidenh.client.capture.api.CaptureViewport;
import com.hfstudio.guidenh.client.capture.export.CaptureComposition;
import com.hfstudio.guidenh.client.capture.export.CaptureRowComposer;
import com.hfstudio.guidenh.client.capture.geometry.CaptureGeometryIndex;
import com.hfstudio.guidenh.client.capture.session.CaptureSession;
import com.hfstudio.guidenh.config.ModConfig;
import com.hfstudio.guidenh.guide.editor.SceneEditorIcon;
import com.hfstudio.guidenh.guide.internal.localization.GuideLanguage;

public class CaptureOverlay implements AutoCloseable {

    private final Minecraft minecraft;
    private final CaptureSession session;
    private final Runnable closeAction;
    private final Runnable saveAction;
    private final CaptureOverlayActions actions;
    private final CaptureBatchController batchController;
    private final CaptureBatchPanel batchPanel;
    private CaptureIconButton recordButton;
    private CaptureIconButton pauseButton;
    private CaptureIconButton stopButton;
    private CaptureIconButton scheduleButton;
    private CaptureIconButton followButton;
    private CaptureIconButton compositionButton;
    private CaptureIconButton eraseButton;
    private CaptureIconButton decorationsButton;
    private CaptureIconButton sourcePreviewButton;
    private final CapturePreviewRenderer preview;
    private final CaptureSelectionRenderer selections = new CaptureSelectionRenderer();
    private final CaptureSettingsPanel settings;
    private final List<CaptureIconButton> buttons = new ArrayList<>();
    private CaptureGeometryIndex geometry;
    private CaptureTarget hovered;
    private CaptureRect toolbar = new CaptureRect(0, 0, 0, 0);
    private int toolbarX = -1;
    private int toolbarY = -1;
    private int dragOffsetX;
    private int dragOffsetY;
    private boolean draggingToolbar;
    private boolean additive;
    private boolean nativeControl;
    private int candidateOffset;
    private final CaptureInputOptions input;
    private boolean activationHeld = true;
    private boolean showComposition = true;
    private boolean toolbarVisible = true;
    private final CaptureIconButton restoreToolbar;

    public CaptureOverlay(Minecraft minecraft, CaptureSession session, CaptureInputOptions input,
        CaptureOverlayActions actions, CaptureBatchController batchController, CaptureBackendControls backend) {
        this(minecraft, session, input, actions, batchController, backend, CaptureGeometryCatalog.EMPTY);
    }

    public CaptureOverlay(Minecraft minecraft, CaptureSession session, CaptureInputOptions input,
        CaptureOverlayActions actions, CaptureBatchController batchController, CaptureBackendControls backend,
        CaptureGeometryCatalog geometryCatalog) {
        this.minecraft = minecraft;
        this.session = session;
        this.actions = actions;
        this.batchController = batchController;
        batchPanel = new CaptureBatchPanel(minecraft, batchController, this::showBatchSettings);
        this.closeAction = actions.close();
        this.saveAction = actions.save();
        this.input = input;
        nativeControl = GuiScreen.isCtrlKeyDown();
        preview = new CapturePreviewRenderer();
        settings = new CaptureSettingsPanel(minecraft, session, backend, geometryCatalog);
        add(CaptureIcons.SAVE, "save", this::save);
        add(CaptureIcons.CAPTURE_ALL, "all_visible", () -> {
            settings.close();
            batchPanel.toggle();
        });
        add(CaptureIcons.ADD, "add", () -> additive = !additive);
        add(
            CaptureIcons.SNAP,
            "snapping",
            () -> session.settings()
                .config().snapping = !session.settings()
                    .config().snapping);
        add(CaptureIcons.WORLD, "world", () -> {
            session.settings()
                .config().includeWorld = !session.settings()
                    .config().includeWorld;
            session.invalidatePreview();
        });
        add(CaptureIcons.REFRESH, "refresh", session::requestRefresh);
        add(
            CaptureIcons.UNDO,
            "undo",
            () -> session.selections()
                .undo());
        add(
            CaptureIcons.REDO,
            "redo",
            () -> session.selections()
                .redo());
        add(CaptureIcons.SETTINGS, "settings", settings::toggle);
        recordButton = add(CaptureIcons.RECORD, "record", actions.record());
        pauseButton = add(CaptureIcons.PAUSE, "pause", actions.pause());
        stopButton = add(CaptureIcons.STOP, "stop", actions.stop());
        scheduleButton = add(CaptureIcons.TIMER, "timer", actions.schedule());
        followButton = add(CaptureIcons.LINK, "follow", () -> {
            session.selections()
                .toggleFollow();
            session.requestRefresh();
        });
        compositionButton = add(CaptureIcons.COPY, "composition_preview", () -> showComposition = !showComposition);
        eraseButton = add(
            CaptureIcons.ERASE,
            "erase",
            () -> session.selections()
                .setErasing(
                    !session.selections()
                        .erasing()));
        add(CaptureIcons.VISIBILITY, "hide_toolbar", this::toggleInterface);
        decorationsButton = add(CaptureIcons.SELECTION_VISIBILITY, "toggle_selection_overlay", () -> {
            session.settings()
                .config().showSelectionDecorations = !decorationsVisible();
            ModConfig.save();
        });
        sourcePreviewButton = add(CaptureIcons.SOURCE_PREVIEW, "peek_source", () -> {
            session.settings()
                .config().showCaptureArea = !peekSource();
            ModConfig.save();
        });
        add(CaptureIcons.FOLDER, "folder", this::openOutputFolder);
        add(CaptureIcons.CLOSE, "close", closeAction);
        restoreToolbar = new CaptureIconButton(
            -1,
            CaptureIcons.VISIBILITY,
            "guidenh.capture.show_toolbar",
            () -> toolbarVisible = true);
    }

    private CaptureIconButton add(SceneEditorIcon icon, String tooltip, Runnable action) {
        CaptureIconButton button = new CaptureIconButton(buttons.size(), icon, "guidenh.capture." + tooltip, action);
        buttons.add(button);
        return button;
    }

    private void showBatchSettings() {
        if (batchController.busy()) return;
        batchPanel.close();
        settings.toggle();
    }

    private boolean decorationsVisible() {
        return session.settings()
            .config().showSelectionDecorations;
    }

    private boolean peekSource() {
        return session.settings()
            .config().showCaptureArea;
    }

    public void updateGeometry(CaptureGeometry current) {
        boolean includeSlotBorders = session.settings()
            .config().includeSlotBorders;
        if (geometry == null || !geometry.sourceGeometry()
            .equals(current) || geometry.includeSlotBorders() != includeSlotBorders) {
            geometry = new CaptureGeometryIndex(current, includeSlotBorders);
            candidateOffset = 0;
        }
        if (!batchController.busy()) session.follow(geometry::tracked);
    }

    public void draw() {
        if (geometry != null && geometry.includeSlotBorders() != session.settings()
            .config().includeSlotBorders) updateGeometry(geometry.sourceGeometry());
        CaptureViewport viewport = session.viewport();
        int mouseX = Mouse.getX() * viewport.logicalWidth() / viewport.pixelWidth();
        int mouseY = viewport.logicalHeight() - Mouse.getY() * viewport.logicalHeight() / viewport.pixelHeight() - 1;
        updateLayout(viewport);
        hovered = null;
        if (!batchPanel.isOpen() && (!toolbarVisible || !toolbar.contains(mouseX, mouseY))
            && !settings.contains(mouseX, mouseY)
            && (toolbarVisible || !restoreToolbar.mousePressed(minecraft, mouseX, mouseY)))
            hovered = targetAt(mouseX, mouseY);
        List<CaptureRegion> regions = session.selections()
            .regions();
        CaptureTarget previewTarget = !session.selections()
            .dragging() && (regions.isEmpty() || additive || controlDown()) ? hovered : null;
        if (session.preview() != null) preview.draw(
            session.preview(),
            session.previewVersion(),
            viewport,
            session.settings()
                .config().backgroundArgb,
            regions,
            !peekSource() && !(session.recording() != null && session.recording()
                .sampling() || batchController.recordingActive() && !batchController.recordingPaused()),
            session.settings()
                .config().invertTransparencyGrid,
            previewTarget == null ? null : previewTarget.visibleBounds());
        if (viewport.logicalWidth() < 96 || viewport.logicalHeight() < 96) return;
        if (decorationsVisible()) selections.draw(
            regions,
            session.selections()
                .active(),
            previewTarget,
            viewport,
            session.settings()
                .config().maskOpacity,
            minecraft.fontRenderer,
            session.settings()
                .config().handleSize);
        if (batchPanel.isOpen()) {
            batchPanel.draw(viewport, mouseX, mouseY);
            return;
        }
        if (decorationsVisible()) drawComposition(viewport, mouseX, mouseY);
        if (!toolbarVisible) {
            restoreToolbar.drawButton(minecraft, mouseX, mouseY);
            if (restoreToolbar.hovered()) tooltip(restoreToolbar.tooltip(), mouseX, mouseY, viewport);
            return;
        }
        Gui.drawRect(
            (int) toolbar.x(),
            (int) toolbar.y(),
            (int) toolbar.right(),
            (int) toolbar.bottom(),
            CaptureUiColors.SURFACE);
        Gui.drawRect(
            (int) toolbar.x() + 6,
            (int) toolbar.y() + 4,
            (int) toolbar.right() - 6,
            (int) toolbar.y() + 6,
            CaptureUiColors.BORDER);
        buttons.get(0).enabled = session.canSave() && !batchController.busy();
        buttons.get(2)
            .setActive(additive);
        buttons.get(3)
            .setActive(
                session.settings()
                    .config().snapping);
        buttons.get(4)
            .setActive(
                session.settings()
                    .config().includeWorld);
        buttons.get(6).enabled = session.selections()
            .history()
            .canUndo();
        buttons.get(7).enabled = session.selections()
            .history()
            .canRedo();
        buttons.get(8)
            .setActive(settings.isOpen());
        if ((session.busy() || batchController.busy())) {
            for (int index = 1; index < 8; index++) buttons.get(index).enabled = false;
        } else {
            for (int index = 1; index < 6; index++) buttons.get(index).enabled = true;
        }
        recordButton.enabled = session.canSave() && !batchController.busy();
        recordButton.setActive(session.recording() != null);
        pauseButton.enabled = session.recording() != null && !session.recording()
            .finished();
        pauseButton.setIcon(
            session.recording() != null && session.recording()
                .paused() ? CaptureIcons.PLAY : CaptureIcons.PAUSE);
        stopButton.enabled = pauseButton.enabled;
        scheduleButton.setActive(
            actions.scheduled()
                .getAsBoolean());
        followButton.enabled = !session.busy() && !batchController.busy()
            && session.selections()
                .active() != null
            && !session.selections()
                .active()
                .targetId()
                .isEmpty();
        followButton.setActive(
            session.selections()
                .active() != null && session.selections()
                    .active()
                    .followTarget());
        compositionButton.setActive(showComposition);
        decorationsButton.setActive(decorationsVisible());
        sourcePreviewButton.setActive(peekSource());
        eraseButton.enabled = !session.busy() && !batchController.busy();
        eraseButton.setActive(
            session.selections()
                .erasing());
        for (CaptureIconButton button : buttons) button.drawButton(minecraft, mouseX, mouseY);
        int panelWidth = Math.min(280, viewport.logicalWidth() - 12);
        int above = (int) toolbar.y() - 12;
        int below = viewport.logicalHeight() - (int) toolbar.bottom() - 24;
        boolean aboveToolbar = above >= below;
        int panelHeight = Math.min(320, Math.max(48, aboveToolbar ? above : below));
        int panelX = Math.clamp((int) toolbar.right() - panelWidth, 6, viewport.logicalWidth() - panelWidth - 6);
        int panelY = aboveToolbar ? (int) toolbar.y() - panelHeight - 4 : (int) toolbar.bottom() + 4;
        settings.draw(panelX, panelY, panelWidth, panelHeight, mouseX, mouseY);
        for (CaptureIconButton button : buttons) {
            if (button.hovered() && !settings.contains(mouseX, mouseY))
                tooltip(button.tooltip(), mouseX, mouseY, viewport);
        }
        if (decorationsVisible() && hovered != null
            && session.settings()
                .config().showClassName) {
            String name = hovered.className();
            if (!session.settings()
                .config().fullClassName) name = name.substring(name.lastIndexOf('.') + 1);
            tooltip(
                name + "  "
                    + (int) hovered.visibleBounds()
                        .width()
                    + " × "
                    + (int) hovered.visibleBounds()
                        .height(),
                mouseX,
                mouseY,
                viewport);
        }
        String status = session.message()
            .isEmpty() ? GuideLanguage.formatClient("guidenh.capture.hint") : session.message();
        if (session.recording() != null && !session.recording()
            .finished()) {
            status = GuideLanguage.formatClient(
                session.recording()
                    .paused() ? "guidenh.capture.recording_paused" : "guidenh.capture.recording_status",
                session.recording()
                    .frameCount(),
                session.recording()
                    .elapsed(System.nanoTime()) / 1_000_000_000d,
                session.recording()
                    .skippedFrames());
        }
        Gui.drawRect(
            0,
            viewport.logicalHeight() - 12,
            viewport.logicalWidth(),
            viewport.logicalHeight(),
            CaptureUiColors.SURFACE);
        minecraft.fontRenderer.drawStringWithShadow(
            minecraft.fontRenderer.trimStringToWidth(status, viewport.logicalWidth() - 16),
            8,
            viewport.logicalHeight() - 10,
            0xE0E7EE);
        batchPanel.draw(viewport, mouseX, mouseY);
    }

    private void drawComposition(CaptureViewport viewport, int mouseX, int mouseY) {
        if (session.preview() == null || session.selections()
            .dragging()
            || !showComposition
            || settings.isOpen()
            || session.selections()
                .regions()
                .size() < 2)
            return;
        int width = Math.min(166, viewport.logicalWidth() - 16);
        int height = Math.min(124, viewport.logicalHeight() / 3);
        CaptureRect compositionBounds = new CaptureRect(viewport.logicalWidth() - width - 8, 8, width, height);
        if (compositionBounds.contains(mouseX, mouseY)) return;
        Gui.drawRect(
            (int) compositionBounds.x(),
            (int) compositionBounds.y(),
            (int) compositionBounds.right(),
            (int) compositionBounds.bottom(),
            CaptureUiColors.SURFACE);
        try {
            CaptureExportRequest request = session.request(minecraft.mcDataDir.toPath());
            CaptureComposition composition = CaptureRowComposer.compose(request);
            CaptureOutputSize output = request.options()
                .resolution()
                .resolve(
                    composition.size()
                        .width(),
                    composition.size()
                        .height());
            String label = output.width() + " × " + output.height();
            if (request.options()
                .layout()
                .separateRegions())
                label += " · " + composition.regions()
                    .size() + " PNG";
            minecraft.fontRenderer.drawStringWithShadow(label, (int) compositionBounds.x() + 6, 13, 0xFFFFFF);
            preview.drawComposition(
                composition,
                new CaptureRect(compositionBounds.x() + 6, 27, width - 12, height - 25),
                request);
        } catch (IllegalArgumentException error) {
            minecraft.fontRenderer.drawSplitString(
                GuideLanguage.formatClient("guidenh.capture.invalid_composition"),
                (int) compositionBounds.x() + 6,
                27,
                width - 12,
                0xFFFFFF);
        }
    }

    private void updateLayout(CaptureViewport viewport) {
        restoreToolbar.xPosition = Math.max(0, viewport.logicalWidth() - 30);
        restoreToolbar.yPosition = Math.max(0, viewport.logicalHeight() - 30);
        int columns = Math.max(1, Math.min(buttons.size(), (viewport.logicalWidth() - 16) / 24));
        int rows = (buttons.size() + columns - 1) / columns;
        int width = columns * 24 + 8;
        int height = rows * 24 + 12;
        if (toolbar.isEmpty()) {
            toolbarX = (viewport.logicalWidth() - width) / 2;
            toolbarY = viewport.logicalHeight() - height - 14;
        }
        toolbarX = Math.clamp(toolbarX, 4, Math.max(4, viewport.logicalWidth() - width - 4));
        toolbarY = Math.clamp(toolbarY, 4, Math.max(4, viewport.logicalHeight() - height - 14));
        toolbar = new CaptureRect(toolbarX, toolbarY, width, height);
        for (int index = 0; index < buttons.size(); index++) {
            CaptureIconButton button = buttons.get(index);
            button.xPosition = toolbarX + 4 + index % columns * 24;
            button.yPosition = toolbarY + 9 + index / columns * 24;
        }
    }

    private void tooltip(String text, int mouseX, int mouseY, CaptureViewport viewport) {
        List<String> lines = minecraft.fontRenderer
            .listFormattedStringToWidth(text, Math.max(1, viewport.logicalWidth() - 16));
        int width = lines.stream()
            .mapToInt(minecraft.fontRenderer::getStringWidth)
            .max()
            .orElse(0);
        int height = lines.size() * minecraft.fontRenderer.FONT_HEIGHT;
        int x = Math.clamp(mouseX + 12, 4, viewport.logicalWidth() - width - 8);
        int y = Math.clamp(mouseY - height - 10, 4, Math.max(4, viewport.logicalHeight() - height - 8));
        Gui.drawRect(x - 4, y - 3, x + width + 4, y + height + 3, CaptureUiColors.TOOLTIP);
        for (int index = 0; index < lines.size(); index++) minecraft.fontRenderer
            .drawStringWithShadow(lines.get(index), x, y + index * minecraft.fontRenderer.FONT_HEIGHT, 0xFFFFFF);
    }

    public void handleInput() {
        if (Mouse.isCreated()) while (Mouse.next()) mouse();
        if (Keyboard.isCreated()) while (Keyboard.next()) {
            int code = Keyboard.getEventKey();
            if (code == input.activationKey()) {
                if (!Keyboard.getEventKeyState()) activationHeld = false;
                continue;
            }
            if (!input.nativeKeyboard() && Keyboard.getEventKeyState()) key(Keyboard.getEventCharacter(), code);
        }
    }

    private void mouse() {
        CaptureViewport viewport = session.viewport();
        int x = Mouse.getEventX() * viewport.logicalWidth() / viewport.pixelWidth();
        int y = viewport.logicalHeight() - Mouse.getEventY() * viewport.logicalHeight() / viewport.pixelHeight() - 1;
        int wheel = Mouse.getEventDWheel();
        int eventButton = Mouse.getEventButton();
        if (eventButton >= 0 && eventButton - 100 == input.activationKey()) {
            activationHeld = Mouse.getEventButtonState();
            return;
        }
        if (eventButton == 0 && !Mouse.getEventButtonState()) settings.release(x, y);
        if (settings.dragging() && eventButton == -1) {
            settings.move(x, y);
            return;
        }
        if (!toolbarVisible && eventButton == 0
            && Mouse.getEventButtonState()
            && restoreToolbar.mousePressed(minecraft, x, y)) {
            restoreToolbar.activate();
            return;
        }
        if (batchPanel.isOpen()) {
            if (wheel != 0) batchPanel.scroll(wheel);
            if (Mouse.getEventButton() >= 0 && Mouse.getEventButtonState())
                batchPanel.click(x, y, Mouse.getEventButton());
            return;
        }
        if (wheel != 0) {
            if (settings.contains(x, y)) settings.scroll(wheel);
            else candidateOffset += Integer.signum(wheel);
        }
        int button = Mouse.getEventButton();
        if (button >= 0 && Mouse.getEventButtonState()) {
            if (settings.contains(x, y)) {
                settings.click(x, y, button);
                return;
            }
            if (toolbarVisible && toolbar.contains(x, y)) {
                if (button == 0 && y < toolbar.y() + 9) {
                    draggingToolbar = true;
                    dragOffsetX = x - toolbarX;
                    dragOffsetY = y - toolbarY;
                } else if (button == 0) {
                    for (CaptureIconButton control : buttons) {
                        if (control.mousePressed(minecraft, x, y)) {
                            try {
                                control.activate();
                            } catch (IllegalArgumentException error) {
                                session
                                    .notify(GuideLanguage.formatClient("guidenh.capture.failed", error.getMessage()));
                            }
                            break;
                        }
                    }
                }
                return;
            }
            if ((session.busy() || batchController.busy())) return;
            if (button == 1) {
                session.selections()
                    .redraw(
                        session.settings()
                            .config().redrawAllSelections);
                additive = !session.selections()
                    .regions()
                    .isEmpty();
            } else if (button == 0) {
                double radius = session.settings()
                    .config().handleSize / 2d + 1;
                session.selections()
                    .begin(
                        x,
                        y,
                        additive || controlDown(),
                        targetAt(x, y),
                        radius / session.viewport()
                            .scaleX(),
                        radius / session.viewport()
                            .scaleY());
            }
        } else if (button == 0) {
            draggingToolbar = false;
            if ((session.busy() || batchController.busy())) return;
            boolean wasDragging = session.selections()
                .dragging();
            session.selections()
                .finish(x, y);
            if (wasDragging) additive = false;
        } else if (button == -1) {
            if ((session.busy() || batchController.busy())) return;
            if (draggingToolbar) {
                toolbarX = x - dragOffsetX;
                toolbarY = y - dragOffsetY;
            } else {
                List<CaptureTarget> targets = geometry == null ? List.of()
                    : geometry.geometry()
                        .targets();
                session.selections()
                    .move(
                        x,
                        y,
                        GuiScreen.isShiftKeyDown(),
                        targets,
                        session.settings()
                            .snapping(alt()));
            }
        }
    }

    public void key(char character, int key) {
        key(character, key, GuiScreen.isCtrlKeyDown(), GuiScreen.isShiftKeyDown());
    }

    private void key(char character, int key, boolean control, boolean shift) {
        if (batchPanel.key(character, key)) return;
        if (settings.key(character, key, control)) return;
        if (key == Keyboard.KEY_ESCAPE && settings.isOpen()) {
            settings.close();
            return;
        }
        if ((session.busy() || batchController.busy())) {
            if (key == Keyboard.KEY_ESCAPE) closeAction.run();
            else if (key == Keyboard.KEY_SPACE) actions.pause()
                .run();
            else if (key == Keyboard.KEY_RETURN || key == Keyboard.KEY_NUMPADENTER) actions.stop()
                .run();
            return;
        }
        if (key == Keyboard.KEY_ESCAPE) {
            if (settings.isOpen()) settings.close();
            else if (session.selections()
                .dragging())
                session.selections()
                    .cancelDrag();
            else closeAction.run();
        } else if (key == Keyboard.KEY_RETURN || key == Keyboard.KEY_NUMPADENTER) save();
        else if (key == Keyboard.KEY_DELETE) session.selections()
            .deleteActive();
        else if (control && key == Keyboard.KEY_Z) session.selections()
            .undo();
        else if (control && key == Keyboard.KEY_Y) session.selections()
            .redo();
        else if (control && key == Keyboard.KEY_A) session.selections()
            .select(
                session.viewport()
                    .bounds(),
                false);
        else if (control && key == Keyboard.KEY_D) session.selections()
            .duplicateActive();
        else {
            int step = shift ? 10 : 1;
            int dx = key == Keyboard.KEY_LEFT ? -step : key == Keyboard.KEY_RIGHT ? step : 0;
            int dy = key == Keyboard.KEY_UP ? -step : key == Keyboard.KEY_DOWN ? step : 0;
            if (dx != 0 || dy != 0) session.selections()
                .nudge(
                    dx / session.viewport()
                        .scaleX(),
                    dy / session.viewport()
                        .scaleY(),
                    control);
        }
    }

    public void nativeKey(int code, boolean pressed, boolean control, boolean shift) {
        nativeControl = control;
        if (code == input.activationKey()) {
            if (!pressed) activationHeld = false;
            else if (!activationHeld) {
                activationHeld = true;
                if (!textInputFocused()) toggleInterface();
            }
            return;
        }
        if (!pressed) return;
        char character = (char) (control ? switch (code) {
            case Keyboard.KEY_A -> 1;
            case Keyboard.KEY_C -> 3;
            case Keyboard.KEY_V -> 22;
            case Keyboard.KEY_X -> 24;
            default -> 0;
        } : 0);
        key(character, code, control, shift);
    }

    public void text(String text) {
        if (batchPanel.isOpen()) batchPanel.text(text);
        else settings.text(text);
    }

    public void toggleInterface() {
        toolbarVisible = !toolbarVisible;
        if (!toolbarVisible) {
            settings.close();
            batchPanel.close();
            draggingToolbar = false;
            if (session.selections()
                .dragging())
                session.selections()
                    .cancelDrag();
        }
    }

    public boolean textInputFocused() {
        return settings.textInputFocused() || batchPanel.isOpen();
    }

    private void save() {
        try {
            saveAction.run();
        } catch (IllegalArgumentException error) {
            session.notify(GuideLanguage.formatClient("guidenh.capture.failed", error.getMessage()));
        }
    }

    public void openOutputFolder() {
        Path directory = session.settings()
            .snapshot(minecraft.mcDataDir.toPath())
            .outputDirectory();
        try {
            Files.createDirectories(directory);
            Desktop.getDesktop()
                .open(directory.toFile());
        } catch (IOException error) {
            session.notify(GuideLanguage.formatClient("guidenh.capture.failed", error.getMessage()));
        }
    }

    private static boolean alt() {
        return Keyboard.isKeyDown(Keyboard.KEY_LMENU) || Keyboard.isKeyDown(Keyboard.KEY_RMENU);
    }

    private boolean controlDown() {
        return input.nativeKeyboard() ? nativeControl : GuiScreen.isCtrlKeyDown();
    }

    private CaptureTarget targetAt(int x, int y) {
        if (geometry == null) return null;
        List<CaptureTarget> candidates = geometry.candidates(
            x,
            y,
            session.settings()
                .snapping(alt()));
        return candidates.isEmpty() ? null : candidates.get(Math.floorMod(candidateOffset, candidates.size()));
    }

    @Override
    public void close() {
        CaptureCleanup cleanup = new CaptureCleanup();
        cleanup.run(settings::close);
        cleanup.close(preview);
        cleanup.run(ModConfig::save);
        cleanup.rethrow();
    }
}
