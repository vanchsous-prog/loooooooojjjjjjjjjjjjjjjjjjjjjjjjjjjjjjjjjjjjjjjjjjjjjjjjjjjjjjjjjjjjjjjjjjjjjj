package com.livingbuddy.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import com.livingbuddy.client.render.LivingBuddyModel;
import com.livingbuddy.LivingBuddyMod;
import com.livingbuddy.client.render.LivingBuddyRenderer;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.mob.CreeperEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.text.Text;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;

import java.util.List;
import java.util.Random;

public final class LivingBuddyClient implements ClientModInitializer {
    private static final Random RANDOM = new Random();
    private static String message = "Привет! Давай исследовать мир вместе.";
    private static long messageUntil = 0;
    private static long nextBlink = 0;
    private static long blinkUntil = 0;
    private static long nextAmbientThought = 0;
    private static long lastHungerNotice = 0;
    private static long lastThreatNotice = 0;
    private static long lastLookNotice = 0;
    private static long lastItemNotice = 0;
    private static Emotion emotion = Emotion.HAPPY;
    private static String lastLookedAt = "";
    private static int idleTicks = 0;
    private static int lastFood = 20;
    private static KeyBinding buddyMenuKey;
    private static BuddyTask currentTask = BuddyTask.FOLLOW;
    private static String lastScanSummary = "Пока ничего необычного не заметил.";
    private static long nextScan = 0;
    private static String knownHome = "Дом ещё не найден";
    private static int buddyEnergy = 100;
    private static int buddyMood = 70;

    private enum Emotion { HAPPY, CURIOUS, SCARED, TIRED, SURPRISED, NEUTRAL }

    @Override
    public void onInitializeClient() {
        long now = System.currentTimeMillis();
        nextBlink = now + 2500;
        nextAmbientThought = now + 9000;
        buddyMenuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.living_buddy_ai.menu", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_R,
                KeyBinding.Category.MISC));
        ClientTickEvents.END_CLIENT_TICK.register(LivingBuddyClient::tick);
        ClientSendMessageEvents.CHAT.register(LivingBuddyClient::onChatMessage);
        HudRenderCallback.EVENT.register(LivingBuddyClient::renderHud);
        EntityModelLayerRegistry.registerModelLayer(LivingBuddyRenderer.MODEL_LAYER, LivingBuddyModel::getTexturedModelData);
        EntityRendererRegistry.register(LivingBuddyMod.LIVING_BUDDY, LivingBuddyRenderer::new);
    }

    private static void tick(MinecraftClient client) {
        if (client.player == null || client.world == null) return;
        while (buddyMenuKey.wasPressed()) {
            client.setScreen(new BuddyMenuScreen());
        }
        long now = System.currentTimeMillis();
        if (now >= nextScan) {
            scanNearbyWorld(client);
            nextScan = now + 3500;
        }
        if (now >= nextBlink) {
            blinkUntil = now + 145;
            nextBlink = now + 2200 + RANDOM.nextInt(3600);
        }

        int food = client.player.getHungerManager().getFoodLevel();
        if (food <= 7 && now - lastHungerNotice > 18000) {
            say("Я проголодался... Не против немного перекусить?", Emotion.TIRED, 5500);
            lastHungerNotice = now;
        } else if (food > lastFood && lastFood <= 7) {
            say("О, спасибо! Теперь мне гораздо лучше.", Emotion.HAPPY, 4200);
        }
        lastFood = food;

        List<Entity> nearby = client.world.getOtherEntities(client.player,
                new Box(client.player.getBlockPos()).expand(8), e -> e.isAlive());
        Entity threat = nearby.stream().filter(e -> e instanceof HostileEntity).findFirst().orElse(null);
        if (threat != null && now - lastThreatNotice > 9000) {
            if (threat instanceof CreeperEntity) say("КРИПЕР! Мне совсем не нравится его вид!", Emotion.SCARED, 5000);
            else say("Ой, рядом враждебный моб. Будь осторожен!", Emotion.SCARED, 4800);
            lastThreatNotice = now;
        }

        Entity item = nearby.stream().filter(e -> e instanceof ItemEntity).findFirst().orElse(null);
        if (item != null && now - lastItemNotice > 14000) {
            say("О, смотри! На земле что-то лежит.", Emotion.CURIOUS, 4200);
            lastItemNotice = now;
        }

        HitResult hit = client.crosshairTarget;
        if (hit instanceof BlockHitResult blockHit && hit.getType() == HitResult.Type.BLOCK) {
            String blockName = client.world.getBlockState(blockHit.getBlockPos()).getBlock().getName().getString();
            if (!blockName.equals(lastLookedAt) && now - lastLookNotice > 10000) {
                lastLookedAt = blockName;
                say("Интересно... Это " + blockName + ".", Emotion.CURIOUS, 3800);
                lastLookNotice = now;
            }
        }

        if (client.player.getVelocity().getX() * client.player.getVelocity().getX() + client.player.getVelocity().getZ() * client.player.getVelocity().getZ() < 0.002) idleTicks++;
        else idleTicks = 0;
        if (idleTicks > 20 * 90 && now - nextAmbientThought > 15000) {
            say("Мы так долго стоим. Может, немного отдохнём?", Emotion.TIRED, 4500);
            idleTicks = 0;
            nextAmbientThought = now + 15000;
        }

        if (currentTask == BuddyTask.FOLLOW && client.player.age % 1200 == 0) {
            buddyEnergy = Math.max(0, buddyEnergy - 1);
            if (buddyEnergy < 20 && now - lastLookNotice > 30000) {
                say("Я уже устал... Давай немного передохнём?", Emotion.TIRED, 5000);
                lastLookNotice = now;
            }
        }
        if (now > messageUntil && now > nextAmbientThought) {
            String[] thoughts = {
                    "Как думаешь, что находится за тем холмом?",
                    "Мне нравится рассматривать этот мир.",
                    "Слышал? Кажется, где-то рядом кто-то ходит.",
                    "Интересно, сколько ещё неизведанных мест впереди?",
                    "Я здесь, если захочешь что-нибудь исследовать."
            };
            say(thoughts[RANDOM.nextInt(thoughts.length)], Emotion.NEUTRAL, 4200);
            nextAmbientThought = now + 22000 + RANDOM.nextInt(18000);
        }
    }


    private static void onChatMessage(String raw) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || raw == null) return;
        String text = raw.toLowerCase(java.util.Locale.ROOT).replace('ё', 'е').trim();
        if (text.startsWith("/") || text.startsWith("!")) return;
        if (!(text.contains("друг") || text.contains("бадди") || text.contains("buddy")
                || text.contains("ты ") || text.startsWith("у тебя") || text.startsWith("иди ")
                || text.startsWith("пойдем") || text.startsWith("пойдём"))) return;

        if (text.contains("есть кирка") || text.contains("у тебя кирка")) {
            int pickaxes = countPlayerPickaxes(client);
            say(pickaxes > 0 ? "Да, вижу у тебя кирку. У меня пока нет отдельного инвентаря."
                    : "Нет, кирки рядом со мной не вижу. Можем поискать.", Emotion.NEUTRAL, 6000);
        } else if (text.contains("иди домой") || text.contains("пойдем домой") || text.contains("пойдём домой")) {
            if (!knownHome.equals("Дом ещё не найден")) {
                say("Я запомнил место, похожее на наш дом: " + knownHome + ". Но пока не умею сам туда идти.", Emotion.HAPPY, 6500);
            } else {
                say("Я пока не нашёл наш дом. Покажи мне базу, когда будем рядом.", Emotion.CURIOUS, 6000);
            }
        } else if (text.contains("в воду") || text.contains("прыгни в воду") || text.contains("плыви")) {
            say("Ну ла-а-адно... Вода мне совсем не нравится. Я бы предпочёл обойти её.", Emotion.SCARED, 6000);
        } else if (text.contains("пчел")) {
            say("Только не пчёлы! Давай держаться от них подальше.", Emotion.SCARED, 5200);
        } else if (text.contains("копай") || text.contains("добывай руду") || text.contains("найди руду")) {
            currentTask = BuddyTask.MINE;
            say("Понял! Я отмечу ближайшие руды. Настоящую добычу пока нужно выполнять игроку.", Emotion.CURIOUS, 6500);
        } else if (text.contains("руб") && (text.contains("дерев") || text.contains("дров"))) {
            currentTask = BuddyTask.WOOD;
            say("Деревья вижу. Отмечу ближайшие брёвна, но сам пока не могу ломать блоки.", Emotion.HAPPY, 6500);
        } else if (text.contains("следуй") || text.contains("за мной") || text.contains("иди сюда")) {
            currentTask = BuddyTask.FOLLOW;
            say("Иду за тобой! Постараюсь не отставать.", Emotion.HAPPY, 4500);
        } else if (text.contains("отдых") || text.contains("посиди")) {
            currentTask = BuddyTask.REST;
            buddyEnergy = Math.min(100, buddyEnergy + 15);
            say("О, спасибо. Немного передышки мне не помешает.", Emotion.TIRED, 5000);
        } else if (text.contains("что видишь") || text.contains("что рядом") || text.contains("что нашел") || text.contains("что нашёл")) {
            say(lastScanSummary, Emotion.CURIOUS, 6500);
        } else if (text.contains("как дела") || text.contains("ты как")) {
            say(buddyEnergy < 30 ? "Немного устал, но с тобой всё равно интересно!" :
                    "Всё хорошо! Мне нравится исследовать этот мир вместе с тобой.", Emotion.HAPPY, 5500);
        } else if (text.contains("дом") && client.world != null) {
            say("Я ищу признаки дома: дверь, стены и крышу. " + knownHome, Emotion.CURIOUS, 6000);
        } else {
            say("Я услышал тебя! Пока я понимаю команды про следование, отдых, дом, руды и деревья.", Emotion.NEUTRAL, 6000);
        }
    }

    private static int countPlayerPickaxes(MinecraftClient client) {
        int count = 0;
        for (int i = 0; i < client.player.getInventory().size(); i++) {
            if (client.player.getInventory().getStack(i).isIn(net.minecraft.registry.tag.ItemTags.PICKAXES)) count++;

        }
        return count;
    }

    private static void scanNearbyWorld(MinecraftClient client) {
        if (client.world == null || client.player == null) return;
        net.minecraft.util.math.BlockPos origin = client.player.getBlockPos();
        int ores = 0, logs = 0;
        String firstOre = "";
        for (int x = -8; x <= 8; x++) {
            for (int y = -5; y <= 5; y++) {
                for (int z = -8; z <= 8; z++) {
                    net.minecraft.block.Block block = client.world.getBlockState(origin.add(x, y, z)).getBlock();
                    String id = net.minecraft.registry.Registries.BLOCK.getId(block).getPath();
                    if (id.endsWith("_ore") || id.equals("ancient_debris")) {
                        ores++;
                        if (firstOre.isEmpty()) firstOre = client.world.getBlockState(origin.add(x, y, z)).getBlock().getName().getString();
                    }
                    if (id.endsWith("_log") || id.endsWith("_wood") || id.equals("bamboo_block")) logs++;
                }
            }
        }
        if (ores > 0) {
            lastScanSummary = "Вокруг замечаю руду: " + firstOre + " (всего блоков руды рядом: " + ores + ").";
        } else if (logs > 0) {
            lastScanSummary = "Вижу рядом древесину. Похоже, здесь можно собрать брёвна.";
        } else {
            lastScanSummary = "Пока рядом не вижу руды или деревьев в пределах обзора.";
        }

        // Heuristic home marker: nearby door + solid roof above the player.
        boolean doorNearby = false;
        for (int x = -6; x <= 6 && !doorNearby; x++) {
            for (int z = -6; z <= 6 && !doorNearby; z++) {
                for (int y = -1; y <= 2; y++) {
                    net.minecraft.block.Block b = client.world.getBlockState(origin.add(x, y, z)).getBlock();
                    if (b instanceof net.minecraft.block.DoorBlock) { doorNearby = true; break; }
                }
            }
        }
        boolean roof = !client.world.getBlockState(origin.up(3)).isAir()
                && !client.world.getBlockState(origin.up(4)).isAir();
        if (doorNearby && roof) {
            knownHome = origin.getX() + ", " + origin.getY() + ", " + origin.getZ();
        }
    }

    static String getTaskLabel() {
        return switch (currentTask) {
            case FOLLOW -> "Следовать за игроком";
            case MINE -> "Поиск руды (наблюдение)";
            case WOOD -> "Поиск дерева (наблюдение)";
            case REST -> "Отдых";
        };
    }

    static String getScanSummary() { return lastScanSummary; }
    static String getHomeLabel() { return knownHome; }
    static int getBuddyEnergy() { return buddyEnergy; }

    static void setTask(BuddyTask task) {
        currentTask = task;
        switch (task) {
            case FOLLOW -> say("Хорошо, я буду рядом!", Emotion.HAPPY, 4500);
            case MINE -> say("Ищу руды поблизости. Пока только отмечаю их для тебя.", Emotion.CURIOUS, 5500);
            case WOOD -> say("Осматриваюсь в поисках деревьев.", Emotion.CURIOUS, 5000);
            case REST -> say("Наконец-то передышка!", Emotion.TIRED, 5000);
        }
    }

    enum BuddyTask { FOLLOW, MINE, WOOD, REST }

    private static void say(String text, Emotion mood, int duration) {
        message = text;
        emotion = mood;
        messageUntil = System.currentTimeMillis() + duration;
    }

    private static void renderHud(DrawContext context, net.minecraft.client.render.RenderTickCounter tickCounter) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.options.hudHidden) return;
        long now = System.currentTimeMillis();
        int center = client.getWindow().getScaledWidth() / 2;
        int bottom = client.getWindow().getScaledHeight();

        // Compact companion face, placed above the experience bar.
        int faceW = 58, faceH = 30;
        int x = center - faceW / 2;
        int y = bottom - 67;
        context.fill(x, y, x + faceW, y + faceH, 0xCC17202B);
        context.fill(x + 2, y + 2, x + faceW - 2, y + faceH - 2, 0xEE263747);
        boolean blink = now < blinkUntil;
        int eyeY = y + 10;
        int eyeW = blink ? 11 : 8;
        int eyeH = blink ? 2 : 10;
        int leftX = x + 14 + (emotion == Emotion.CURIOUS ? 2 : 0);
        int rightX = x + 36 - (emotion == Emotion.CURIOUS ? 2 : 0);
        int eyeColor = emotion == Emotion.SCARED ? 0xFFFF7777 : emotion == Emotion.TIRED ? 0xFFB7C7D8 : 0xFF9DEBFF;
        context.fill(leftX, eyeY, leftX + eyeW, eyeY + eyeH, eyeColor);
        context.fill(rightX, eyeY, rightX + eyeW, eyeY + eyeH, eyeColor);
        if (!blink && emotion != Emotion.TIRED) {
            context.fill(leftX + 2, eyeY + 2, leftX + 4, eyeY + 5, 0xFFFFFFFF);
            context.fill(rightX + 2, eyeY + 2, rightX + 4, eyeY + 5, 0xFFFFFFFF);
        }
        if (emotion == Emotion.SURPRISED || emotion == Emotion.SCARED) {
            context.fill(x + 27, y + 22, x + 31, y + 25, 0xFFFFD6A0);
        } else if (emotion == Emotion.HAPPY) {
            context.fill(x + 25, y + 22, x + 33, y + 24, 0xFF9DEBFF);
        }

        if (now < messageUntil) {
            Text line = Text.literal(message);
            int textWidth = client.textRenderer.getWidth(line);
            int tx = MathHelper.clamp(center - textWidth / 2, 4, client.getWindow().getScaledWidth() - textWidth - 4);
            int ty = bottom - 86;
            context.fill(tx - 5, ty - 3, tx + textWidth + 5, ty + 13, 0xAA101820);
            context.drawTextWithShadow(client.textRenderer, line, tx, ty, 0xFFFFFFFF);
        }
    }
}
