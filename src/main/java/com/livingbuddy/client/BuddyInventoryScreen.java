package com.livingbuddy.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

public final class BuddyInventoryScreen extends Screen {
    private final Screen parent;

    public BuddyInventoryScreen(Screen parent) {
        super(Text.literal("Инвентарь друга"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        addDrawableChild(ButtonWidget.builder(Text.literal("Назад"), b -> {
            if (client != null) client.setScreen(parent);
        }).dimensions(this.width / 2 - 50, this.height / 2 + 55, 100, 20).build());
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        renderBackground(context, mouseX, mouseY, delta);
        int cx = this.width / 2;
        context.drawCenteredTextWithShadow(textRenderer, "ИНВЕНТАРЬ LIVING BUDDY", cx, this.height / 2 - 65, 0xFFFFB52E);
        context.drawCenteredTextWithShadow(textRenderer, "Пока пусто — отдельный инвентарь сущности ещё не подключён.", cx, this.height / 2 - 25, 0xFFFFFFFF);
        context.drawCenteredTextWithShadow(textRenderer, "Предметы игрока не копируются в инвентарь друга.", cx, this.height / 2 - 10, 0xFFB9D7E8);
        context.drawCenteredTextWithShadow(textRenderer, "Состояние: " + LivingBuddyClient.getTaskLabel(), cx, this.height / 2 + 20, 0xFFB9D7E8);
        super.render(context, mouseX, mouseY, delta);
    }

    @Override
    public boolean shouldPause() { return false; }
}
