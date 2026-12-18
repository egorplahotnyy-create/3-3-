package dev.visualclient;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;

/** Бьёт игрока под прицелом, когда вы в падении после прыжка (критический удар). */
public final class Zeroox {
    public static void tick(MinecraftClient mc) {
        if (!Module.ZEROOX.enabled || mc.player == null || mc.interactionManager == null
                || mc.currentScreen != null) return;
        ClientPlayerEntity me = mc.player;
        if (me.isOnGround() || me.getVelocity().y >= 0 || me.isTouchingWater() || me.isClimbing()) return;
        if (!(mc.crosshairTarget instanceof EntityHitResult hit) || hit.getType() != HitResult.Type.ENTITY) return;
        if (!(hit.getEntity() instanceof PlayerEntity target) || !Killer.isTarget(me, target)) return;
        if (me.getAttackCooldownProgress(0.5f) < 0.95f) return;
        mc.interactionManager.attackEntity(me, target);
        me.swingHand(Hand.MAIN_HAND);
    }
}
