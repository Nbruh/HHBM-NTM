package com.hbm.addons;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.config.Configuration;

import com.hbm.addons.bullets.BulletBlockTracker;
import com.hbm.addons.damage.ClientHudHandler;
import com.hbm.addons.damage.DamageCaptureHandler;
import com.hbm.addons.damage.PacketHandler;

@Mod(modid = "hbm_hc", name = "HHBM-NTM", version = "1.0.0")
public class AggroMod {

    private static AggressionHandler handler;
    private static AggressionManager manager;

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        AddonsConfig.load(new Configuration(event.getSuggestedConfigurationFile()));
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        PacketHandler.register();

        handler = new AggressionHandler();
        manager = new AggressionManager();

        MinecraftForge.EVENT_BUS.register(handler);
        FMLCommonHandler.instance().bus().register(handler);

        MinecraftForge.EVENT_BUS.register(manager);
        FMLCommonHandler.instance().bus().register(manager);

        DamageCaptureHandler capture = new DamageCaptureHandler();
        MinecraftForge.EVENT_BUS.register(capture);
        
        BulletBlockTracker tracker = new BulletBlockTracker();
        MinecraftForge.EVENT_BUS.register(tracker);          // EntityJoinWorldEvent
        FMLCommonHandler.instance().bus().register(tracker); // ServerTickEvent

        if (event.getSide().isClient()) {
            MinecraftForge.EVENT_BUS.register(new ClientHudHandler());
        }

    }
}