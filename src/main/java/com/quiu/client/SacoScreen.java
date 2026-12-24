package com.quiu.client;

import com.quiu.SacoScreenHandler;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.screen.slot.Slot;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/** Pantalla del saco: 3 filas x 6 columnas. El fondo reutiliza la textura de cofre y repinta la zona de slots. */
public class SacoScreen extends HandledScreen<SacoScreenHandler> {
    private static final Identifier TEXTURE = Identifier.ofVanilla("textures/gui/container/generic_54.png");

    public SacoScreen(SacoScreenHandler handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title);
        this.backgroundHeight = 114 + SacoScreenHandler.ROWS * 18;
        this.playerInventoryTitleY = this.backgroundHeight - 94;
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        this.drawMouseoverTooltip(context, mouseX, mouseY);
    }

    @Override
    protected void drawBackground(DrawContext context, float delta, int mouseX, int mouseY) {
        int x = (this.width - this.backgroundWidth) / 2;
        int y = (this.height - this.backgroundHeight) / 2;
        int topH = SacoScreenHandler.ROWS * 18 + 17;
        // Panel de cofre de 3 filas + inventario del jugador (vanilla)
        context.drawTexture(TEXTURE, x, y, 0, 0, this.backgroundWidth, topH);
        context.drawTexture(TEXTURE, x, y + topH, 0, 126, this.backgroundWidth, 96);
        // Borra los 9 slots vanilla de la zona del saco y dibuja solo los 18 del saco
        context.fill(x + 7, y + 17, x + 169, y + topH, 0xFFC6C6C6);
        for (int i = 0; i < SacoScreenHandler.SIZE; i++) {
            Slot s = this.handler.slots.get(i);
            int sx = x + s.x - 1;
            int sy = y + s.y - 1;
            context.fill(sx, sy, sx + 18, sy + 18, 0xFFFFFFFF);
            context.fill(sx, sy, sx + 17, sy + 17, 0xFF373737);
            context.fill(sx + 1, sy + 1, sx + 17, sy + 17, 0xFF8B8B8B);
        }
    }
}
