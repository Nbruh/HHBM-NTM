package com.hbm.items.weapon.sedna;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;

import com.hbm.items.weapon.sedna.ItemGunBaseNT.LambdaContext;

public class GunBalanceUtil {

    public static float getRecoilMultiplier(ItemStack stack, LambdaContext ctx) {
        EntityPlayer player = ctx.getPlayer();
        float mult = 1F;
        if(player != null && player.isSneaking()) mult *= 0.5F;
        if(ItemGunBaseNT.getIsAiming(stack)) mult *= 0.6F;
        return mult;
    }
}