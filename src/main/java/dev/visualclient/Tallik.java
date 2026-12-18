package dev.visualclient;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.item.Items;
import net.minecraft.screen.slot.SlotActionType;

/** При низком здоровье перекладывает тотем из хотбара во вторую руку. */
public final class Tallik {
    private static int cooldown;

    public static void tick(MinecraftClient mc) {
        if (cooldown > 0) cooldown--;
        if (!Module.TALLIK.enabled || mc.player == null || mc.interactionManager == null || cooldown > 0) return;
        ClientPlayerEntity p = mc.player;
        if (!p.isAlive() || p.getHealth() > Config.tallikHealth) return;
        if (p.getOffHandStack().isOf(Items.TOTEM_OF_UNDYING)) return;
        // Пока открыт сундук или другой контейнер, клики по инвентарю игрока сервер отклонит.
        if (p.currentScreenHandler != p.playerScreenHandler) return;
        for (int i = 0; i < 9; i++) {
            if (p.getInventory().getStack(i).isOf(Items.TOTEM_OF_UNDYING)) {
                mc.interactionManager.clickSlot(p.playerScreenHandler.syncId, 36 + i, 40, SlotActionType.SWAP, p);
                cooldown = 4;
                return;
            }
        }
    }
}
