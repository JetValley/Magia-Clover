package com.jetvalley.magiaclover.client;

import com.jetvalley.magiaclover.network.DialogueDonePacket;
import com.jetvalley.magiaclover.network.ModNetwork;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;

import java.util.List;

/** Diálogo largo de Ilhara: caja en la parte baja, texto que se escribe solo; clic / espacio / intro avanzan. */
public class DialogueScreen extends Screen {
    private final int topic;
    private final int lines;
    private int line;
    private float typed;
    private int age;

    public DialogueScreen(int topic, int lines) {
        super(Component.translatable("ilhara.name"));
        this.topic = topic;
        this.lines = lines;
    }

    private Component current() {
        return Component.translatable("ilhara." + topic + "." + line);
    }

    @Override
    public void tick() {
        age++;
        int total = current().getString().length();
        if (typed < total) {
            typed = Math.min(total, typed + 1.6f);
            if (age % 3 == 0) {
                this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.AMETHYST_BLOCK_CHIME, 1.6f + 0.2f * (float) Math.sin(age), 0.18f));
            }
        }
    }

    private void advance() {
        int total = current().getString().length();
        if (typed < total) {
            typed = total;
            return;
        }
        if (line + 1 >= lines) {
            ModNetwork.CHANNEL.sendToServer(new DialogueDonePacket(topic));
            onClose();
            return;
        }
        line++;
        typed = 0;
        this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BUBBLE_COLUMN_UPWARDS_AMBIENT, 1.3f, 0.5f));
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        advance();
        return true;
    }

    @Override
    public boolean keyPressed(int key, int sc, int mods) {
        if (key == 32 || key == 257 || key == 335) {
            advance();
            return true;
        }
        return super.keyPressed(key, sc, mods);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        // velo suave arriba y abajo
        g.fillGradient(0, this.height - 150, this.width, this.height, 0x00000018, 0xC0061A30);
        int bw = Math.min(this.width - 40, 520);
        int bx = (this.width - bw) / 2, by = this.height - 96, bh = 78;
        g.fill(bx - 2, by - 2, bx + bw + 2, by + bh + 2, 0xFF3FD8F0);
        g.fill(bx, by, bx + bw, by + bh, 0xEE071C30);
        g.fill(bx, by, bx + bw, by + 1, 0xFF9FF4FF);
        g.drawString(this.font, Component.translatable("ilhara.name").withStyle(ChatFormatting.BOLD), bx + 10, by - 14, 0xFF7FEFFF, true);
        String full = current().getString();
        String shown = full.substring(0, Math.min(full.length(), (int) typed));
        List<FormattedCharSequence> wrapped = this.font.split(FormattedText.of(shown), bw - 20);
        for (int i = 0; i < wrapped.size() && i < 6; i++) {
            g.drawString(this.font, wrapped.get(i), bx + 10, by + 8 + i * 11, 0xFFE8F8FF, false);
        }
        if (typed >= full.length() && (age / 10) % 2 == 0) {
            g.drawString(this.font, line + 1 >= lines ? "▣" : "▼", bx + bw - 16, by + bh - 14, 0xFF7FEFFF, false);
        }
        g.drawString(this.font, (line + 1) + "/" + lines, bx + bw - 34, by - 12, 0xFF5A9DB0, false);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void renderBackground(GuiGraphics g) {
    }
}
