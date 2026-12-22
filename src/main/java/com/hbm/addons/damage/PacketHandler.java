package com.hbm.addons.damage;

import cpw.mods.fml.common.network.NetworkRegistry;
import cpw.mods.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import cpw.mods.fml.relauncher.Side;

public class PacketHandler {

    public static final SimpleNetworkWrapper INSTANCE =
            NetworkRegistry.INSTANCE.newSimpleChannel("my_aggro_mod_dmg");

    public static void register() {
        INSTANCE.registerMessage(DamagePacket.Handler.class, DamagePacket.class, 0, Side.CLIENT);
    }
}