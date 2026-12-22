package com.hbm.addons;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import net.minecraftforge.common.config.Configuration;

public class AddonsConfig {

    public static boolean systemEnabled = true;

    public static boolean damageNumbersEnabled = true;
    public static int     damageHoldMs   = 2000;
    public static int     damageFadeMs   = 1000;
    public static float   damageFontScale = 1.5f;

    public static boolean aggroGlobal = false;
    public static boolean fireNoBlockDamage = true;
    public static boolean bulletBlockDamageEnabled = true;
    public static boolean bulletBlockDebug = false;
    public static int     bulletBlockDecayMs = 15000;   
    public static String[] bulletBlockList = new String[0];
    public static final Map<String, Integer> bulletBlockHits = new HashMap<String, Integer>();
    public static String[] bulletBlockExcludeClasses = new String[0];
    public static final Set<String> bulletBlockExcludeSet = new HashSet<String>();

    public static void load(Configuration cfg) {
        try {
            cfg.load();

            systemEnabled = cfg.getBoolean(
                "enabled", "general", true,
                "Enable/disable the aggression system (true/false)"
            );

            damageNumbersEnabled = cfg.getBoolean(
                "enabled", "damage", true,
                "Enable/disable damage numbers near crosshair (true/false)"
            );
            damageHoldMs = cfg.getInt(
                "holdTime", "damage", 2000, 0, 10000,
                "How long (ms) numbers stay on screen after last hit"
            );
            damageFadeMs = cfg.getInt(
                "fadeTime", "damage", 1000, 100, 5000,
                "How long (ms) numbers fade out"
            );
            damageFontScale = cfg.getFloat(
                "fontScale", "damage", 1.5f, 1.0f, 3.0f,
                "Scale of the big total damage number"
            );

            bulletBlockDamageEnabled = cfg.getBoolean(
                "enabled", "bulletblocks", true,
                "Enable/disable bullets slowly breaking blocks (true/false)"
            );
            fireNoBlockDamage = cfg.getBoolean(
                "fireNoBlockDamage", "bulletblocks", true,
                "Fire/incendiary projectiles deal no block damage (true/false)"
            );
            bulletBlockDebug = cfg.getBoolean(
                "debug", "bulletblocks", false,
                "Log every bullet block hit (true/false)"
            );

            bulletBlockDecayMs = cfg.getInt(
                "decayTime", "bulletblocks", 15000, 0, 120000,
                "How long (ms) block damage persists before healing"
            );
            bulletBlockList = cfg.getStringList(
                "blockList", "bulletblocks",
                new String[] {
                	    // vanila
                	    "sandstone=6", "dirt=2", "grass=2", "stone=8", "cobblestone=8",
                	    "sand=4", "gravel=4",
                	    "leaves=1", "leaves2=1", "tallgrass=1", "deadbush=1",
                	    "yellow_flower=1", "double_plant=1",
                	    "log=6", "log2=6", "planks=6", "fence=3",
                	    "stonebrick=8", "brick_block=8",
                	    "soul_sand=4", "netherrack=2",
                	    // NTM
                	    "tile.concrete=24", "tile.concrete_smooth=24", "tile.concrete_pillar=24",
                	    "tile.brick_concrete=28", "tile.concrete_rebar=34", "tile.concrete_asbestos=20",
                	    "tile.reinforced_brick=58", "tile.reinforced_stone=48", "tile.reinforced_sand=20",
                	    "tile.deco_asbestos=4", "tile.deco_rusty_steel=12", "tile.platemetal=38",
                	    "tile.deco_steel=18", "tile.block_foam=1"
                	},
                "Blocks breakable by bullets. Format: blockName=hitsToBreak. Use F3+H to see block names"
            );

            parseBlockList();
            bulletBlockExcludeClasses = cfg.getStringList(
                "excludeClasses", "bulletblocks",
                new String[] { "EntityFireball", "EntityHBMFlame" },
                "Entity classes to ignore for block damage (fire/flame entities)"
            );
            updateExcludeSet();

        } finally {
            if (cfg.hasChanged()) cfg.save();
        }
        System.out.println("[AGGRO] Config loaded: enabled=" + systemEnabled
                + ", damageNumbers=" + damageNumbersEnabled
                + ", bulletBlocks=" + bulletBlockDamageEnabled
                + ", fireNoBlockDamage=" + fireNoBlockDamage);
    }

    private static void parseBlockList() {
    	        bulletBlockHits.clear();
        for (String entry : bulletBlockList) {
            if (entry == null || entry.trim().isEmpty()) continue;
            String[] parts = entry.split("=");
            if (parts.length != 2) {
                System.out.println("[AGGRO] Bad bulletblock entry (need name=hits): " + entry);
                continue;
            }
            try {
                String name = parts[0].trim().toLowerCase();
                if (name.startsWith("minecraft:")) name = name.substring("minecraft:".length());
                if (name.startsWith("tile."))      name = name.substring("tile.".length());
                bulletBlockHits.put(name, Integer.parseInt(parts[1].trim()));
            } catch (NumberFormatException ex) {            	
            }
        }
    }

    private static void updateExcludeSet() {
        bulletBlockExcludeSet.clear();
        for (String s : bulletBlockExcludeClasses) {
            if (s != null && !s.trim().isEmpty()) {
                bulletBlockExcludeSet.add(s.trim());
            }
        }
    }
}