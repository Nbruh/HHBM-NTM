package com.hbm.addons;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.stats.Achievement;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;

public class AggressionManager {

    private static final String NBT_POINTS_BASE = "AggroPoints";
    private static final String NBT_COUNTED_BASE = "AggroCounted";

    private static Map<String, Integer> points = new HashMap<>();

    private static Map<String, Set<Item>> countedItems = new HashMap<>();

    private static final Map<Item, Integer> ITEM_POINTS = new HashMap<>();
    static {
        ITEM_POINTS.put(Items.diamond_helmet, 30);
        ITEM_POINTS.put(Items.diamond_sword, 5);
        ITEM_POINTS.put(Items.iron_sword, 2);
    }

    private static final Map<String, Integer> ACH_POINTS = new HashMap<>();
    static {
        ACH_POINTS.put("achievement.mineWood", 1);
        ACH_POINTS.put("achievement.buildWorkBench", 1);
        ACH_POINTS.put("achievement.buildPickaxe", 2);
        ACH_POINTS.put("achievement.buildFurnace", 2);
        ACH_POINTS.put("achievement.acquireIron", 3);
        ACH_POINTS.put("achievement.diamonds", 5);
        ACH_POINTS.put("achievement.killEnemy", 9);
        ACH_POINTS.put("achievement.portal", 5);
        ACH_POINTS.put("achievement.theEnd", 10);
        ACH_POINTS.put("achievement.theEnd2", 20);
    }

    private static String worldId(EntityPlayer p) {
        MinecraftServer s = MinecraftServer.getServer();
        if (s != null && s.getFolderName() != null) return s.getFolderName();
        return p.worldObj.getWorldInfo().getWorldName();
    }

    private static String memKey(EntityPlayer p) {
        return worldId(p) + ":" + p.getUniqueID().toString();
    }

    private static String nbtPoints(EntityPlayer p) {
        return NBT_POINTS_BASE + "_" + worldId(p);
    }

    private static String nbtCounted(EntityPlayer p) {
        return NBT_COUNTED_BASE + "_" + worldId(p);
    }

    public static void addPoints(EntityPlayer p, int amount) {
    	if (!AddonsConfig.systemEnabled) return;
        String key = memKey(p);
        int current = points.containsKey(key) ? points.get(key) : 0;
        int newPoints = Math.max(0, current + amount);
        points.put(key, newPoints);
        System.out.println("[Aggro] +" + amount + " points: " + newPoints);
        savePoints(p);
    }
    
    public static void resetPlayer(EntityPlayer p) {
        String key = memKey(p);
        points.put(key, 0);

        NBTTagCompound root = p.getEntityData();
        NBTTagCompound persisted = root.getCompoundTag(EntityPlayer.PERSISTED_NBT_TAG);
        persisted.setInteger(nbtPoints(p), 0);
        root.setTag(EntityPlayer.PERSISTED_NBT_TAG, persisted);
    }

    public static int getAggroLevel(EntityPlayer p) {
        int pts = getPoints(p);
        if (pts >= 30) return 3;
        if (pts >= 10) return 2;
        if (pts >= 1) return 1;
        return 0;
    }

    public static int getPoints(EntityPlayer p) {
        String key = memKey(p);
        if (!points.containsKey(key)) {
            loadPoints(p);
        }
        Integer v = points.get(key);
        return v == null ? 0 : v;
    }


    public static void savePoints(EntityPlayer p) {
        NBTTagCompound root = p.getEntityData();
        NBTTagCompound persisted = root.getCompoundTag(EntityPlayer.PERSISTED_NBT_TAG);
        persisted.setInteger(nbtPoints(p), getPoints(p));

        Set<Item> counted = countedItems.get(memKey(p));
        if (counted != null && !counted.isEmpty()) {
            int[] ids = new int[counted.size()];
            int idx = 0;
            for (Item it : counted) {
                ids[idx++] = Item.getIdFromItem(it);
            }
            persisted.setIntArray(nbtCounted(p), ids);
        } else {
            persisted.removeTag(nbtCounted(p));
        }

        root.setTag(EntityPlayer.PERSISTED_NBT_TAG, persisted);
    }

    public static void loadPoints(EntityPlayer p) {
        String key = memKey(p);
        NBTTagCompound persisted = p.getEntityData().getCompoundTag(EntityPlayer.PERSISTED_NBT_TAG);

        if (persisted.hasKey(nbtPoints(p))) {
            points.put(key, persisted.getInteger(nbtPoints(p)));
        } else {
            points.put(key, 0);
        }

        if (persisted.hasKey(nbtCounted(p))) {
            Set<Item> set = new HashSet<>();
            for (int id : persisted.getIntArray(nbtCounted(p))) {
                Item it = (Item) Item.itemRegistry.getObjectById(id);
                if (it != null) set.add(it);
            }
            countedItems.put(key, set);
        } else {
            countedItems.put(key, new HashSet<Item>());
        }
    }


    @SubscribeEvent
    public void onPlayerJoin(EntityJoinWorldEvent e) {
        if (e.world.isRemote) return;
        if (!(e.entity instanceof EntityPlayer)) return;

        EntityPlayer p = (EntityPlayer) e.entity;
        loadPoints(p);
        System.out.println("[Aggro] Points loaded for " + p.getCommandSenderName()
                + " [" + worldId(p) + "]: " + getPoints(p));
    }

    @SubscribeEvent
    public void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent e) {
        savePoints(e.player);
    }


    public static void scanInventory(EntityPlayer p) {
        if (p.worldObj.isRemote) return;

        String key = memKey(p);
        Set<Item> counted = countedItems.get(key);
        if (counted == null) {
            loadPoints(p);
            counted = countedItems.get(key);
            if (counted == null) {
                counted = new HashSet<>();
                countedItems.put(key, counted);
            }
        }

        for (int i = 0; i < 4; i++) {
            ItemStack st = p.inventory.armorInventory[i];
            if (st != null) checkItemOnce(p, counted, st.getItem());
        }
        for (int i = 0; i < 36; i++) {
            ItemStack st = p.inventory.mainInventory[i];
            if (st != null) checkItemOnce(p, counted, st.getItem());
        }
    }

    private static void checkItemOnce(EntityPlayer p, Set<Item> counted, Item item) {
        if (counted.contains(item)) return;
        Integer val = ITEM_POINTS.get(item);
        if (val != null) {
            counted.add(item);
            addPoints(p, val);
            System.out.println("[Aggro] Added +" + val + " for item: " + Item.itemRegistry.getNameForObject(item));
        }
    }


    private static final Map<String, Long> lastAward = new HashMap<String, Long>();

    public static void onAchievement(EntityPlayer p, Achievement a) {
        Integer reward = ACH_POINTS.get(a.statId);
        if (reward == null) return;

        String key = memKey(p) + ":" + a.statId;
        long now = System.currentTimeMillis();

        Long last = lastAward.get(key);
        if (last != null && now - last < 3000) {
            System.out.println("[Aggro] Copy " + a.statId + " for 3 sec "
                    + p.getCommandSenderName() + " - ignore");
            return;
        }
        lastAward.put(key, now);

        addPoints(p, reward);
        System.out.println("[Aggro] achievement " + a.statId + " — +" + reward);
    }
}