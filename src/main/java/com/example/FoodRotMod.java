package com.example;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;

public class FoodRotMod implements ModInitializer {

    private int tickCounter = 0;

    @Override
    public void onInitialize() {
        FoodRotLogic.init();
        SugaringRecipe.init();

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            tickCounter++;

            // Каждую секунду (20 тиков) обновляем инвентарь игроков
            if (tickCounter % 20 == 0) {
                for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
                    processInventory(player.getInventory(), 1.0);
                }
            }

            // Каждые 4 секунды (80 тиков) обновляем эндер-сундук (в 4 раза медленнее)
            if (tickCounter % 80 == 0) {
                for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
                    processInventory(player.getEnderChestInventory(), 1.0);
                }
            }
        });
    }

    public static void processInventory(Inventory inventory, double deltaSeconds) {
        for (int i = 0; i < inventory.size(); i++) {
            ItemStack stack = inventory.getStack(i);
            if (FoodRotLogic.canRot(stack)) {
                ItemStack spoiled = FoodRotLogic.tickRot(stack, deltaSeconds);
                if (spoiled != null) {
                    inventory.setStack(i, spoiled);
                }
            }
        }
    }
}
