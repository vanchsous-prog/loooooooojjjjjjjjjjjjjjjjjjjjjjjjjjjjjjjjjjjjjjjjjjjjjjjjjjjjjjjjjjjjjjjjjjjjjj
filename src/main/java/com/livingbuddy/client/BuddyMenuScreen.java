package com.livingbuddy.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

public final class BuddyMenuScreen extends Screen {
    public BuddyMenuScreen() {
        super(Text.literal("Living Buddy"));
    }

    @Override
    protected void init() {
        int cx = this.width / 2;
        int top = this.height / 2 - 86;
        int bw = 190;
        addDrawableChild(ButtonWidget.builder(Text.literal("⛏ Искать руду"), b -> {
            LivingBuddyClient.setTask(LivingBuddyClient.BuddyTask.MINE);
            close();
        }).dimensions(cx - bw / 2, top, bw, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("🌳 Искать дерево"), b -> {
            LivingBuddyClient.setTask(LivingBuddyClient.BuddyTask.WOOD);
            close();
        }).dimensions(cx - bw / 2, top + 25, bw, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("🎒 Инвентарь друга"), b -> {
            if (client != null) client.setScreen(new BuddyInventoryScreen(this));
        }).dimensions(cx - bw / 2, top + 50, bw, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("🏠 Идти домой"), b -> {
            LivingBuddyClient.setTask(LivingBuddyClient.BuddyTask.FOLLOW);
            close();
        }).dimensions(cx - bw / 2, top + 75, bw, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Следовать за мной"), b -> {
            LivingBuddyClient.setTask(LivingBuddyClient.BuddyTask.FOLLOW);
            close();
        }).dimensions(cx - bw / 2, top + 100, bw, 20).build());
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        renderBackground(context, mouseX, mouseY, delta);
        int cx = this.width / 2;
        context.drawCenteredTextWithShadow(textRenderer, "LIVING BUDDY", cx, this.height / 2 - 112, 0xFFFFB52E);
        context.drawCenteredTextWithShadow(textRenderer, "Что будем делать?", cx, this.height / 2 - 99, 0xFFFFFFFF);
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(textRenderer, "Энергия: " + LivingBuddyClient.getBuddyEnergy() + "%", cx, this.height / 2 + 72, 0xFFB9D7E8);
        context.drawCenteredTextWithShadow(textRenderer, LivingBuddyClient.getTaskLabel(), cx, this.height / 2 + 84, 0xFFB9D7E8);
    }

    @Override
    public boolean shouldPause() { return false; }
}
