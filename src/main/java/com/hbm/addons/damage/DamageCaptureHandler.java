package com.hbm.addons.damage;

import com.hbm.addons.AddonsConfig;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

import com.hbm.addons.AddonsConfig;

public class DamageCaptureHandler {

    @SubscribeEvent
    public void onHurt(LivingHurtEvent e) {
        if (!AddonsConfig.systemEnabled) return;
        if (e.source == null) return;

        Entity attacker = e.source.getEntity();
        if (!(attacker instanceof EntityPlayerMP)) return;

        PacketHandler.INSTANCE.sendTo(new DamagePacket(e.ammount), (EntityPlayerMP) attacker);
    }
}