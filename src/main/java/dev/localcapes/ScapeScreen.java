package dev.localcapes;

import net.minecraft.Util;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ImageWidget;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

import java.nio.file.Path;
import java.util.List;

/** Preview + add / remove / switch capes. Opened by the cape button on the title screen. */
public final class ScapeScreen extends Screen {
    private final Screen parent;
    private List<String> names = List.of();
    private int index = -1;
    private boolean confirmRemove;

    private StringWidget nameLabel, statusLabel;
    private Button removeButton;

    public ScapeScreen(Screen parent) {
        super(Component.literal("SCape - Capes"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        CapeStore.ensurePreview();
        refreshNames();
        int cx = this.width / 2;

        this.addRenderableWidget(new StringWidget(cx - 100, 12, 200, 12, this.title, this.font).alignCenter());
        this.addRenderableWidget(ImageWidget.texture(CapeConverter.PREVIEW_W, CapeConverter.PREVIEW_H,
                CapeStore.PREVIEW_ID, CapeConverter.PREVIEW_W, CapeConverter.PREVIEW_H)
                .setPosition(cx - CapeConverter.PREVIEW_W / 2, 28));

        int navY = 28 + CapeConverter.PREVIEW_H + 6;
        this.addRenderableWidget(Button.builder(Component.literal("<"), b -> step(-1)).bounds(cx - 104, navY, 20, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal(">"), b -> step(1)).bounds(cx + 84, navY, 20, 20).build());
        nameLabel = this.addRenderableWidget(new StringWidget(cx - 80, navY + 6, 160, 12, Component.empty(), this.font).alignCenter());

        int rowY = navY + 26;
        this.addRenderableWidget(Button.builder(Component.literal("Open folder"),
                b -> Util.getPlatform().openPath(CapeStore.dir())).bounds(cx - 103, rowY, 66, 20).build());
        removeButton = this.addRenderableWidget(Button.builder(Component.literal("Remove"), b -> onRemove())
                .bounds(cx - 33, rowY, 66, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal("No cape"), b -> {
            status(CapeStore.off());
            updateLabels();
        }).bounds(cx + 37, rowY, 66, 20).build());

        statusLabel = this.addRenderableWidget(new StringWidget(cx - 150, rowY + 26, 300, 12,
                Component.literal("Drag & drop a .png cape onto this window to add it"), this.font).alignCenter());

        this.addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> onClose())
                .bounds(cx - 100, this.height - 28, 200, 20).build());
        updateLabels();
    }

    // ---- drag & drop = "add cape" ----
    @Override
    public void onFilesDrop(List<Path> paths) {
        String last = null;
        String msg = "";
        for (Path p : paths) {
            String r = CapeStore.add(p);
            if (r.startsWith("ADDED:")) {
                String[] parts = r.split(":", 3);
                last = parts[1];
                msg = "Added '" + parts[1] + "' (" + parts[2] + ")";
            } else {
                msg = r;
            }
        }
        refreshNames();
        if (last != null) {
            msg = CapeStore.use(last);
            refreshNames();
        }
        status(msg);
        updateLabels();
    }

    // ---- actions ----
    private void step(int d) {
        if (names.isEmpty()) { status("No capes yet - drop a .png onto this window"); return; }
        index = Math.floorMod(index + d, names.size());
        status(CapeStore.use(names.get(index)));
        updateLabels();
    }

    private void onRemove() {
        if (index < 0 || index >= names.size()) return;
        if (!confirmRemove) {
            confirmRemove = true;
            removeButton.setMessage(Component.literal("Sure?"));
            return;
        }
        status(CapeStore.remove(names.get(index)));
        refreshNames();
        updateLabels();
    }

    private void refreshNames() {
        names = CapeStore.list();
        index = names.indexOf(CapeStore.current());
    }

    private void updateLabels() {
        confirmRemove = false;
        if (removeButton != null) removeButton.setMessage(Component.literal("Remove"));
        String cur = CapeStore.current();
        nameLabel.setMessage(Component.literal(cur.isEmpty()
                ? "(no cape)  -  " + names.size() + " available"
                : cur + "  (" + (index + 1) + "/" + names.size() + ")"));
    }

    private void status(String s) {
        if (statusLabel != null) statusLabel.setMessage(Component.literal(s));
    }

    @Override
    public void onClose() {
        this.minecraft.setScreen(parent);
    }
}
