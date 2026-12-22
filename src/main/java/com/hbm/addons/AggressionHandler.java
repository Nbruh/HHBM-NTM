package com.hbm.addons;

import java.util.HashMap;
import java.util.Map;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

import com.hbm.items.ModItems;

import cpw.mods.fml.common.gameevent.TickEvent;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.monster.EntityPigZombie;
import net.minecraft.entity.monster.EntitySkeleton;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.server.MinecraftServer;
import net.minecraft.command.ServerCommandManager;
import net.minecraft.util.AxisAlignedBB;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.player.AchievementEvent;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;

public class AggressionHandler {

    private int tickCounter = 0;
    private static boolean commandRegistered = false;

    private static List<Item> gunPool = null;

    private static final Map<String, Float> GUN_MULTIPLIERS = new HashMap<String, Float>();
    static {
        GUN_MULTIPLIERS.put("gun_heavy_revolver", 3.0F);
        GUN_MULTIPLIERS.put("gun_uzi", 0.5F);
        GUN_MULTIPLIERS.put("gun_uzi_akimbo" , 0.5F);
        GUN_MULTIPLIERS.put("gun_b92", 4F);
        GUN_MULTIPLIERS.put("gun_amat", 12F);
        GUN_MULTIPLIERS.put("gun_amat_subtlety", 12F);
        GUN_MULTIPLIERS.put("gun_amat_penance", 12F);
        GUN_MULTIPLIERS.put("gun_minigun", 0.5F);
        GUN_MULTIPLIERS.put("gun_minigun_dual", 0.5F);
        GUN_MULTIPLIERS.put("gun_spas12", 0.5F);
        GUN_MULTIPLIERS.put("gun_autoshotgun", 0.5F);
        GUN_MULTIPLIERS.put("gun_carbine", 4F);
        GUN_MULTIPLIERS.put("gun_flaregun", 0F);
    }

    private static Field shooterFieldCache = null;
    private static boolean shooterFieldSearched = false;

    public static float getGunMultiplier(net.minecraft.entity.Entity bullet) {
        String gunName = getShooterGunName(bullet);
        System.out.println("[Aggro][MULT] bullet=" + bullet.getClass().getSimpleName()
                + " gun=" + gunName
                + " mult=" + (gunName != null && GUN_MULTIPLIERS.containsKey(gunName) ? GUN_MULTIPLIERS.get(gunName) : 1.0F));
        if (gunName != null) {
            Float m = GUN_MULTIPLIERS.get(gunName);
            if (m != null) return m.floatValue();
        }
        return 1.0F;
    }

    private static String getShooterGunName(net.minecraft.entity.Entity bullet) {
        net.minecraft.entity.EntityLivingBase shooter = null;

        if (bullet instanceof net.minecraft.entity.projectile.EntityThrowable) {
            shooter = ((net.minecraft.entity.projectile.EntityThrowable) bullet).getThrower();
        }

        if (shooter == null && !shooterFieldSearched) {
            try {
                Class<?> cls = bullet.getClass();
                outer:
                while (cls != null && cls != Object.class) {
                    for (Field f : cls.getDeclaredFields()) {
                        String n = f.getName().toLowerCase();
                        if ((n.contains("shooter") || n.contains("shootingentity") || n.contains("thrower"))
                                && net.minecraft.entity.Entity.class.isAssignableFrom(f.getType())) {
                            f.setAccessible(true);
                            shooterFieldCache = f;
                            break outer;
                        }
                    }
                    cls = cls.getSuperclass();
                }
            } catch (Exception ignored) {}
            shooterFieldSearched = true;
        }

        if (shooter == null && shooterFieldCache != null) {
            try {
                shooterFieldCache.setAccessible(true);
                shooter = (net.minecraft.entity.EntityLivingBase) shooterFieldCache.get(bullet);
            } catch (Exception ignored) {}
        }

        if (shooter == null) {
            System.out.println("[Aggro][MULT] shooter NOT found");
            return null;
        }

        ItemStack held = shooter.getHeldItem();
        if (held == null || held.getItem() == null) {
            System.out.println("[Aggro][MULT] shooter found, но рука пустая: " + shooter.getClass().getSimpleName());
            return null;
        }

        String fullName = Item.itemRegistry.getNameForObject(held.getItem());
        if (fullName == null) return null;

        int colon = fullName.lastIndexOf(':');
        String name = colon >= 0 ? fullName.substring(colon + 1) : fullName;
        if (name.startsWith("item.")) name = name.substring(5);
        return name;
    }

    private static final String[] GUN_NAMES = {
        "gun_light_revolver",
        "gun_heavy_revolver",
        "gun_uzi",
        "gun_greasegun",
        "gun_henry",
        "gun_b92",
    };

    private static class ArmorSet {
        final String tag;
        final String title;
        final Item[] pieces = new Item[4];
        int found;
        ArmorSet(String tag, String title) {
            this.tag = tag;
            this.title = title;
        }
    }

    private static List<ArmorSet> armorSets = null;

    private static final String[] LEVEL2_SETS = { "t51", "ajr" };
    private static final String[] LEVEL3_SETS = { "rpa", "ncrpa" };

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.START) return;

        MinecraftServer server = MinecraftServer.getServer();
        if (server == null) return;

        try {
            ServerCommandManager cm = (ServerCommandManager) server.getCommandManager();
            if (cm.getCommands().containsKey("aggro")) return;

            cm.registerCommand(new AddonsCommand());
        } catch (Exception ex) {
            System.err.println("[AGGRO CRITICAL] Failed to register command: " + ex.getMessage());
            ex.printStackTrace();
        }
    }

    @SubscribeEvent
    public void onTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        if (e.player.worldObj.isRemote) return;

        tickCounter++;
        if (tickCounter < 20) return;
        tickCounter = 0;

        AggressionManager.scanInventory(e.player);
    }

    @SubscribeEvent
    public void onAchievement(AchievementEvent e) {
        if (e.entityPlayer.worldObj.isRemote) return;
        AggressionManager.onAchievement(e.entityPlayer, e.achievement);
    }

    @SubscribeEvent
    public void onEntitySpawn(EntityJoinWorldEvent e) {
        if (!AddonsConfig.systemEnabled) return;

        if (e.world.isRemote) return;

        if (!(e.entity instanceof EntityZombie) && !(e.entity instanceof EntitySkeleton)) return;

        if (e.entity instanceof EntityPigZombie) return;

        EntityLiving mob = (EntityLiving) e.entity;
        int level = getAggroLevel(mob);
        if (level <= 0) return;

        equipByLevel(mob, level);
    }

    private int getAggroLevel(EntityLiving mob) {
        if (AddonsConfig.aggroGlobal) {
            int max = 0;
            List all = MinecraftServer.getServer().getConfigurationManager().playerEntityList;
            for (Object o : all) {
                EntityPlayer p = (EntityPlayer) o;
                max = Math.max(max, AggressionManager.getAggroLevel(p));
            }
            return max;
        }

        AxisAlignedBB box = mob.boundingBox.expand(64, 32, 64);
        List players = mob.worldObj.getEntitiesWithinAABB(EntityPlayer.class, box);
        int max = 0;
        for (Object o : players) {
            EntityPlayer p = (EntityPlayer) o;
            max = Math.max(max, AggressionManager.getAggroLevel(p));
        }
        return max;
    }

    private static boolean matchesTag(String lower, String tag) {
        int idx = lower.indexOf(tag);
        while (idx >= 0) {
            boolean startOk = (idx == 0) || !Character.isLetterOrDigit(lower.charAt(idx - 1));
            int end = idx + tag.length();
            boolean endOk = (end == lower.length()) || !Character.isLetterOrDigit(lower.charAt(end));
            if (startOk && endOk) return true;
            idx = lower.indexOf(tag, idx + 1);
        }
        return false;
    }

    private List<ArmorSet> findArmorSets() {
        if (armorSets != null) return armorSets;

        ArmorSet[] all = {
            new ArmorSet("t51", "T-51"),
            new ArmorSet("ajr", "Стальные рейнджеры"),
            new ArmorSet("rpa", "Анклав"),
            new ArmorSet("ncrpa", "НКР")
        };

        for (Object o : Item.itemRegistry) {
            Item item = (Item) o;
            String name = Item.itemRegistry.getNameForObject(item);
            if (name == null) continue;
            String lower = name.toLowerCase();

            for (ArmorSet s : all) {
                if (!matchesTag(lower, s.tag)) continue;
                if (lower.contains("helmet")) {
                    if (s.pieces[3] == null) { s.pieces[3] = item; s.found++; }
                } else if (lower.contains("plate") || lower.contains("chest")) {
                    if (s.pieces[2] == null) { s.pieces[2] = item; s.found++; }
                } else if (lower.contains("legs") || lower.contains("leggings")) {
                    if (s.pieces[1] == null) { s.pieces[1] = item; s.found++; }
                } else if (lower.contains("boots")) {
                    if (s.pieces[0] == null) { s.pieces[0] = item; s.found++; }
                }
            }
        }

        armorSets = new ArrayList<ArmorSet>();
        for (ArmorSet s : all) {
            if (s.found == 4) armorSets.add(s);
        }
        return armorSets;
    }

    private List<ArmorSet> getSetPool(int level) {
        List<ArmorSet> pool = new ArrayList<ArmorSet>();
        String[] tags = level >= 3 ? LEVEL3_SETS : LEVEL2_SETS;
        for (ArmorSet s : findArmorSets()) {
            for (String t : tags) {
                if (s.tag.equals(t)) { pool.add(s); break; }
            }
        }
        return pool;
    }

    private List<Item> getGunPool() {
        if (gunPool != null) return gunPool;

        gunPool = new ArrayList<Item>();

        for (String pattern : GUN_NAMES) {
            for (Object o : Item.itemRegistry) {
                Item item = (Item) o;
                String name = Item.itemRegistry.getNameForObject(item);
                if (name == null) continue;
                String lower = name.toLowerCase();

                if (lower.contains(pattern.toLowerCase())
                        && !lower.contains("ammo")
                        && !lower.contains("mag")
                        && !gunPool.contains(item)) {
                    gunPool.add(item);
                    break;
                }
            }
        }

        return gunPool;
    }

    private Item randomGun(java.util.Random rand) {
        List<Item> pool = getGunPool();
        if (pool.isEmpty()) return null;
        return pool.get(rand.nextInt(pool.size()));
    }

    private static Item swordForLevel(int level) {
        switch (level) {
            case 3: return ModItems.schrabidium_sword;
            case 2: return ModItems.desh_sword;
            default: return ModItems.titanium_sword;
        }
    }

    private void equipByLevel(EntityLiving mob, int level) {
        java.util.Random rand = mob.worldObj.rand;

        float chance = level == 1 ? 0.3F : level == 2 ? 0.5F : 0.7F;
        if (rand.nextFloat() > chance) return;

        if (mob instanceof EntityZombie && ((EntityZombie) mob).isChild()) {
            if (!(mob instanceof EntitySkeleton)) {
                mob.setCurrentItemOrArmor(0, new ItemStack(swordForLevel(level)));
            }
            return;
        }

        if (mob instanceof EntitySkeleton) {
            if (level >= 2) {
                Item gun = randomGun(rand);
                if (gun != null) {
                    mob.setCurrentItemOrArmor(0, new ItemStack(gun));
                } else {
                    System.err.println("[Aggro] Пул стволов пуст — выдаём лук");
                    mob.setCurrentItemOrArmor(0, new ItemStack(Items.bow));
                }
            } else {
                mob.setCurrentItemOrArmor(0, new ItemStack(Items.bow));
            }
        } else {
            ItemStack sword = new ItemStack(swordForLevel(level));
            if (level >= 3 && rand.nextInt(3) == 0) {
                Enchantment sharp = Enchantment.enchantmentsList[16];
                if (sharp != null) {
                    sword.addEnchantment(sharp, 1 + rand.nextInt(2));
                }
            }
            mob.setCurrentItemOrArmor(0, sword);
        }

        if (level < 2) return;

        List<ArmorSet> pool = getSetPool(level);
        if (pool.isEmpty()) {
            if (level >= 3) return;
            Item[] vanilla = new Item[]{ Items.diamond_boots, Items.diamond_leggings, Items.diamond_chestplate, Items.diamond_helmet };
            for (int i = 1; i <= 4; i++) {
                if (rand.nextFloat() < 0.25F * level) {
                    mob.setCurrentItemOrArmor(i, new ItemStack(vanilla[i - 1]));
                    mob.setEquipmentDropChance(i, 0.1F);
                }
            }
        } else {
            ArmorSet set = pool.get(rand.nextInt(pool.size()));
            for (int i = 1; i <= 4; i++) {
                Item it = set.pieces[i - 1];
                if (it != null && rand.nextFloat() < 0.25F * level) {
                    mob.setCurrentItemOrArmor(i, new ItemStack(it));
                    mob.setEquipmentDropChance(i, 0.1F);
                }
            }
        }
    }
}