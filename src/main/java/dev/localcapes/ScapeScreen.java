
package dev.localcapes;

import com.mojang.blaze3d.Blaze3D;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ImageWidget;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

import java.nio.file.Path;
import java.util.List;

/**
 * SCape cape selection screen.
 *
 * Preview, add, remove and switch capes.
 */
public final class ScapeScreen extends Screen {

    private final Screen parent;

    private List<String> names = List.of();
    private int index = -1;
    private boolean confirmRemove;

    private StringWidget nameLabel;
    private StringWidget statusLabel;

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

        // Title
        this.addRenderableWidget(
            new StringWidget(
                cx - 100,
                12,
                200,
                12,
                this.title,
                this.font
            )
        );

        // Cape preview
        ImageWidget preview = ImageWidget.texture(
            CapeConverter.PREVIEW_W,
            CapeConverter.PREVIEW_H,
            CapeStore.PREVIEW_ID,
            CapeConverter.PREVIEW_W,
            CapeConverter.PREVIEW_H
        );

        preview.setPosition(
            cx - CapeConverter.PREVIEW_W / 2,
            28
        );

        this.addRenderableWidget(preview);

        int navY = 28 + CapeConverter.PREVIEW_H + 6;

        // Previous cape
        this.addRenderableWidget(
            Button.builder(
                Component.literal("<"),
                button -> step(-1)
            )
            .bounds(cx - 104, navY, 20, 20)
            .build()
        );

        // Next cape
        this.addRenderableWidget(
            Button.builder(
                Component.literal(">"),
                button -> step(1)
            )
            .bounds(cx + 84, navY, 20, 20)
            .build()
        );

        // Selected cape name
        nameLabel = this.addRenderableWidget(
            new StringWidget(
                cx - 80,
                navY + 6,
                160,
                12,
                Component.empty(),
                this.font
            )
        );

        int rowY = navY + 26;

        // Open cape folder
        this.addRenderableWidget(
            Button.builder(
                Component.literal("Open folder"),
                button -> Blaze3D.openPath(CapeStore.dir())
            )
            .bounds(cx - 103, rowY, 66, 20)
            .build()
        );

        // Remove cape
        removeButton = this.addRenderableWidget(
            Button.builder(
                Component.literal("Remove"),
                button -> onRemove()
            )
            .bounds(cx - 33, rowY, 66, 20)
            .build()
        );

        // Disable cape
        this.addRenderableWidget(
            Button.builder(
                Component.literal("No cape"),
                button -> {
                    status(CapeStore.off());
                    updateLabels();
                }
            )
            .bounds(cx + 37, rowY, 66, 20)
            .build()
        );

        // Status
        statusLabel = this.addRenderableWidget(
            new StringWidget(
                cx - 150,
                rowY + 26,
                300,
                12,
                Component.literal(
                    "Drag & drop a .png cape onto this window to add it"
                ),
                this.font
            )
        );

        // Done
        this.addRenderableWidget(
            Button.builder(
                CommonComponents.GUI_DONE,
                button -> onClose()
            )
            .bounds(cx - 100, this.height - 28, 200, 20)
            .build()
        );

        updateLabels();
    }

    // Drag and drop cape files
    @Override
    public void onFilesDrop(List<Path> paths) {

        String last = null;
        String message = "";

        for (Path path : paths) {

            String result = CapeStore.add(path);

            if (result.startsWith("ADDED:")) {

                String[] parts = result.split(":", 3);

                last = parts[1];

                message = "Added '" + parts[1] + "' (" + parts[2] + ")";

            } else {
                message = result;
            }
        }

        refreshNames();

        if (last != null) {
            message = CapeStore.use(last);
            refreshNames();
        }

        status(message);
        updateLabels();
    }

    // Navigate capes
    private void step(int direction) {

        if (names.isEmpty()) {
            status("No capes yet - drop a .png onto this window");
            return;
        }

        index = Math.floorMod(index + direction, names.size());

        status(CapeStore.use(names.get(index)));

        updateLabels();
    }

    // Remove cape with confirmation
    private void onRemove() {

        if (index < 0 || index >= names.size()) {
            return;
        }

        if (!confirmRemove) {

            confirmRemove = true;

            removeButton.setMessage(
                Component.literal("Sure?")
            );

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

        if (removeButton != null) {
            removeButton.setMessage(
                Component.literal("Remove")
            );
        }

        String current = CapeStore.current();

        if (nameLabel != null) {

            nameLabel.setMessage(
                Component.literal(
                    current.isEmpty()
                        ? "(no cape) - " + names.size() + " available"
                        : current + " (" + (index + 1) + "/" + names.size() + ")"
                )
            );
        }
    }

    private void status(String message) {

        if (statusLabel != null) {
            statusLabel.setMessage(
                Component.literal(message)
            );
        }
    }

    @Override
    public void onClose() {
        this.minecraft.gui.setScreen(parent);
    }
}
