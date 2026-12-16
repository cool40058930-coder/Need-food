package com.example;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerBlockEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.block.entity.BarrelBlockEntity;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.block.entity.TrappedChestBlockEntity;
import net.minecraft.inventory.Inventory;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

public class ContainerTracker implements ModInitializer {

    private static final Set<BlockEntity> TRACKED_CONTAINERS =
            Collections.newSetFromMap(new WeakHashMap<>());

    private int tickCounter = 0;

    @Override
    public void onInitialize() {
        ServerBlockEntityEvents.BLOCK_ENTITY_LOAD.register((be, world) -> {
            if (isTracked(be)) {
                TRACKED_CONTAINERS.add(be);
            }
        });

        ServerBlockEntityEvents.BLOCK_ENTITY_UNLOAD.register((be, world) -> {
            TRACKED_CONTAINERS.remove(be);
        });

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            tickCounter++;

            for (BlockEntity be : TRACKED_CONTAINERS) {
                if (be.isRemoved() || be.getWorld() == null || be.getWorld().isClient()) continue;
                if (!(be instanceof Inventory inv)) continue;

                if (be instanceof TrappedChestBlockEntity) {
                    // Сундук-ловушка: 1.5x быстрее (минус 3 сек каждые 2 сек / 40 тиков)
                    if (tickCounter % 40 == 0) {
                        FoodRotMod.processInventory(inv, 3.0);
                    }
                } else if (be instanceof ChestBlockEntity) {
                    // Обычный сундук: 1.5x медленнее (минус 1 сек каждые 30 тиков)
                    if (tickCounter % 30 == 0) {
                        FoodRotMod.processInventory(inv, 1.0);
                    }
                } else if (be instanceof BarrelBlockEntity) {
                    // Бочка: 2x медленнее (минус 1 сек каждые 40 тиков)
                    if (tickCounter % 40 == 0) {
                        FoodRotMod.processInventory(inv, 1.0);
                    }
                } else if (be instanceof ShulkerBoxBlockEntity) {
                    // Шалкер: 3x медленнее (минус 1 сек каждые 60 тиков)
                    if (tickCounter % 60 == 0) {
                        FoodRotMod.processInventory(inv, 1.0);
                    }
                }
            }
        });
    }

    private static boolean isTracked(BlockEntity be) {
        return be instanceof ChestBlockEntity
                || be instanceof BarrelBlockEntity
                || be instanceof ShulkerBoxBlockEntity;
    }
}
