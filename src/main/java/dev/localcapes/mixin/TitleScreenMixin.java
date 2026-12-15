package dev.localcapes.mixin;

import dev.localcapes.ScapeScreen;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.SpriteIconButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Adds the SCape cape button right of the "Minecraft Realms" button. */
@Mixin(TitleScreen.class)
public abstract class TitleScreenMixin extends Screen {
    private static final Identifier ICON = Identifier.fromNamespaceAndPath("localcapes", "icon/scape");

    protected TitleScreenMixin(Component title) { super(title); }

    @Inject(method = "init", at = @At("TAIL"), require = 0)
    private void scape$addButton(CallbackInfo ci) {
        String realms = Component.translatable("menu.online").getString();
        int x = this.width / 2 + 104;
        int y = this.height / 4 + 48 + 48;                     // fallback: Realms row of the vanilla layout
        for (GuiEventListener child : this.children()) {
            if (child instanceof Button b && b.getMessage().getString().equals(realms)) {
                x = b.getX() + b.getWidth() + 4;
                y = b.getY();
                break;
            }
        }
        SpriteIconButton button = SpriteIconButton.builder(Component.literal("SCape"),
                        btn -> this.minecraft.setScreen(new ScapeScreen((Screen) (Object) this)), true)
                .width(20)
                .sprite(ICON, 15, 15)
                .build();
        button.setPosition(x, y);
        button.setTooltip(Tooltip.create(Component.literal("SCape - preview, add and remove capes")));
        this.addRenderableWidget(button);
    }
}
