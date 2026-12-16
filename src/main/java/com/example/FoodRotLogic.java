package com.example;

import com.mojang.serialization.Codec;
import net.minecraft.component.ComponentType;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;

import java.util.HashMap;
import java.util.Map;

public class FoodRotLogic {

    // Компоненты данных для 1.21.1: оставшееся время (в секундах), макс. время и метка засахаривания
    public static final ComponentType<Integer> ROT_SECONDS = Registry.register(
            Registries.DATA_COMPONENT_TYPE,
            Identifier.of("foodrot", "rot_seconds"),
            ComponentType.<Integer>builder().codec(Codec.INT).packetCodec(PacketCodecs.VAR_INT).build()
    );

    public static final ComponentType<Integer> MAX_ROT_SECONDS = Registry.register(
            Registries.DATA_COMPONENT_TYPE,
            Identifier.of("foodrot", "max_rot_seconds"),
            ComponentType.<Integer>builder().codec(Codec.INT).packetCodec(PacketCodecs.VAR_INT).build()
    );

    public static final ComponentType<Boolean> SUGARED = Registry.register(
            Registries.DATA_COMPONENT_TYPE,
            Identifier.of("foodrot", "sugared"),
            ComponentType.<Boolean>builder().codec(Codec.BOOL).packetCodec(PacketCodecs.BOOL).build()
    );

    private static final Map<Item, Integer> BASE_TIMERS_MINUTES = new HashMap<>();

    public static void init() {
        // 1. Сырое мясо и рыба (8 - 12 мин)
        BASE_TIMERS_MINUTES.put(Items.TROPICAL_FISH, 8);
        BASE_TIMERS_MINUTES.put(Items.PUFFERFISH, 8);
        BASE_TIMERS_MINUTES.put(Items.COD, 10);
        BASE_TIMERS_MINUTES.put(Items.SALMON, 10);
        BASE_TIMERS_MINUTES.put(Items.BEEF, 12);
        BASE_TIMERS_MINUTES.put(Items.PORKCHOP, 12);
        BASE_TIMERS_MINUTES.put(Items.MUTTON, 12);
        BASE_TIMERS_MINUTES.put(Items.CHICKEN, 12);
        BASE_TIMERS_MINUTES.put(Items.RABBIT, 12);

        // 2. Свежие ягоды, фрукты и овощи (15 - 25 мин)
        BASE_TIMERS_MINUTES.put(Items.SWEET_BERRIES, 15);
        BASE_TIMERS_MINUTES.put(Items.GLOW_BERRIES, 15);
        BASE_TIMERS_MINUTES.put(Items.MELON_SLICE, 15);
        BASE_TIMERS_MINUTES.put(Items.APPLE, 25);
        BASE_TIMERS_MINUTES.put(Items.CARROT, 25);
        BASE_TIMERS_MINUTES.put(Items.POTATO, 25);
        BASE_TIMERS_MINUTES.put(Items.BEETROOT, 25);

        // 3. Супы и рагу (25 мин)
        BASE_TIMERS_MINUTES.put(Items.MUSHROOM_STEW, 25);
        BASE_TIMERS_MINUTES.put(Items.BEETROOT_SOUP, 25);
        BASE_TIMERS_MINUTES.put(Items.RABBIT_STEW, 25);

        // 4. Жареная еда и выпечка (35 - 50 мин)
        BASE_TIMERS_MINUTES.put(Items.COOKED_COD, 35);
        BASE_TIMERS_MINUTES.put(Items.COOKED_SALMON, 35);
        BASE_TIMERS_MINUTES.put(Items.COOKED_CHICKEN, 40);
        BASE_TIMERS_MINUTES.put(Items.COOKED_MUTTON, 40);
        BASE_TIMERS_MINUTES.put(Items.COOKED_RABBIT, 40);
        BASE_TIMERS_MINUTES.put(Items.COOKED_BEEF, 45);
        BASE_TIMERS_MINUTES.put(Items.COOKED_PORKCHOP, 45);
        BASE_TIMERS_MINUTES.put(Items.BAKED_POTATO, 50);
        BASE_TIMERS_MINUTES.put(Items.BREAD, 50);
        BASE_TIMERS_MINUTES.put(Items.PUMPKIN_PIE, 50);
        BASE_TIMERS_MINUTES.put(Items.CAKE, 50);

        // 5. Сухие припасы и золотая еда (60 - 75 мин)
        BASE_TIMERS_MINUTES.put(Items.COOKIE, 60);
        BASE_TIMERS_MINUTES.put(Items.GOLDEN_CARROT, 60);
        BASE_TIMERS_MINUTES.put(Items.GOLDEN_APPLE, 75);
    }

    public static boolean canRot(ItemStack stack) {
        if (stack.isEmpty()) return false;
        return BASE_TIMERS_MINUTES.containsKey(stack.getItem());
    }

    public static int getBaseMaxSeconds(Item item) {
        return BASE_TIMERS_MINUTES.getOrDefault(item, 0) * 60;
    }

    // Инициализация таймера, если предмет только что появился у игрока
    public static void ensureInitialized(ItemStack stack) {
        if (!canRot(stack)) return;
        if (!stack.contains(ROT_SECONDS) || !stack.contains(MAX_ROT_SECONDS)) {
            int maxSec = getBaseMaxSeconds(stack.getItem());
            stack.set(MAX_ROT_SECONDS, maxSec);
            stack.set(ROT_SECONDS, maxSec);
        }
    }

    // Применение засахаривания (таймер * 2.5)
    public static void applySugaring(ItemStack stack) {
        ensureInitialized(stack);
        if (isSugared(stack)) return;
        int current = stack.getOrDefault(ROT_SECONDS, getBaseMaxSeconds(stack.getItem()));
        int max = stack.getOrDefault(MAX_ROT_SECONDS, getBaseMaxSeconds(stack.getItem()));

        stack.set(ROT_SECONDS, (int) Math.round(current * 2.5));
        stack.set(MAX_ROT_SECONDS, (int) Math.round(max * 2.5));
        stack.set(SUGARED, true);
    }

    public static boolean isSugared(ItemStack stack) {
        return stack.getOrDefault(SUGARED, false);
    }

    // Обновление таймера (вызывается каждую секунду, deltaSeconds может быть дробным из-за хранилищ)
    // Возвращает новый ItemStack, если предмет превратился, или null если остался тем же
    public static ItemStack tickRot(ItemStack stack, double deltaSeconds) {
        if (!canRot(stack)) return null;
        ensureInitialized(stack);

        // Храним точное время в условных долях: для простоты и стакования используем целые секунды
        int current = stack.getOrDefault(ROT_SECONDS, 0);
        int step = (int) Math.max(1, Math.round(deltaSeconds));
        int next = current - step;

        if (next <= 0) {
            return getSpoiledResult(stack);
        } else {
            stack.set(ROT_SECONDS, next);
            return null;
        }
    }

    // Во что превращается еда по истечении таймера
    private static ItemStack getSpoiledResult(ItemStack original) {
        Item item = original.getItem();
        int count = original.getCount();

        if (item == Items.GOLDEN_CARROT) {
            ItemStack carrot = new ItemStack(Items.CARROT, count);
            ensureInitialized(carrot);
            return carrot;
        }
        if (item == Items.GOLDEN_APPLE) {
            ItemStack apple = new ItemStack(Items.APPLE, count);
            ensureInitialized(apple);
            return apple;
        }
        return new ItemStack(Items.ROTTEN_FLESH, count);
    }

    // Формирование текста в описании (Tooltip)
    public static void appendTooltip(ItemStack stack, java.util.List<Text> lines) {
        if (!canRot(stack)) return;

        int max = stack.getOrDefault(MAX_ROT_SECONDS, getBaseMaxSeconds(stack.getItem()));
        int current = stack.getOrDefault(ROT_SECONDS, max);
        if (max <= 0) return;

        double percent = (current * 100.0) / max;
        Formatting color;

        if (percent > 70.0) {
            color = Formatting.GREEN;       // 100 - 70%
        } else if (percent > 35.0) {
            color = Formatting.YELLOW;      // 70 - 35%
        } else if (percent > 5.0) {
            color = Formatting.RED;         // 35 - 5%
        } else {
            color = Formatting.DARK_GRAY;   // 5 - 0% (черный/темно-серый, чтобы читалось на темном фоне)
        }

        int mins = current / 60;
        int secs = current % 60;
        String timeStr = String.format("%02d:%02d", mins, secs);

        MutableText timerText = Text.literal("Испортится через: ")
                .formatted(Formatting.GRAY)
                .append(Text.literal(timeStr).formatted(color));

        lines.add(timerText);

        if (isSugared(stack)) {
            lines.add(Text.literal("✦ Засахарено (x2.5)").formatted(Formatting.AQUA));
        }
    }
                                     }
