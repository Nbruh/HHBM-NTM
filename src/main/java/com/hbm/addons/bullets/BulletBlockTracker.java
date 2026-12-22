package com.hbm.addons.bullets;

import com.hbm.addons.AggressionHandler;
import com.hbm.addons.AddonsConfig;
import com.hbm.entity.projectile.EntityBulletBaseMK4;
import com.hbm.entity.projectile.EntityBulletBaseNT;
import com.hbm.handler.BulletConfiguration;
import com.hbm.items.weapon.sedna.BulletConfig;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;

public class BulletBlockTracker {

    private static class Rec {
        float hits;
        long lastHit;
        int sentStage = -1;
        int dim, x, y, z;
    }

    private static final Set<Entity> bullets = new HashSet<Entity>();
    private static final Map<String, Rec> damage = new HashMap<String, Rec>();

    private static boolean isBullet(Entity e) {
        if (e == null) return false;
        return e.getClass().getSimpleName().startsWith("EntityBullet");
    }

    @SubscribeEvent
    public void onBulletSpawn(EntityJoinWorldEvent e) {
        if (!AddonsConfig.systemEnabled || !AddonsConfig.bulletBlockDamageEnabled) return;
        if (e.world == null || e.world.isRemote) return;

        if (!isBullet(e.entity)) return;

        String className = e.entity.getClass().getSimpleName();
        if (AddonsConfig.bulletBlockExcludeSet.contains(className)) return;
      
        bullets.add(e.entity);
    }

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;

        if (!AddonsConfig.systemEnabled || !AddonsConfig.bulletBlockDamageEnabled) {
            bullets.clear();
            return;
        }

        long now = System.currentTimeMillis();

        Object[] keys = damage.keySet().toArray();
        for (Object o : keys) {
            String key = (String) o;
            Rec rec = damage.get(key);
            if (rec == null) continue;
            if (now - rec.lastHit > AddonsConfig.bulletBlockDecayMs) {
                if (rec.sentStage >= 0) {
                    World w = DimensionManager.getWorld(rec.dim);
                    if (w != null) w.destroyBlockInWorldPartially(getFakeId(rec), rec.x, rec.y, rec.z, -1);
                }
                damage.remove(key);
            }
        }

        Entity[] arr = bullets.toArray(new Entity[0]);
        for (Entity b : arr) {
            processBullet(b, now);
        }

        Iterator<Entity> bit = bullets.iterator();
        while (bit.hasNext()) {
            if (bit.next().isDead) bit.remove();
        }
    }

    private void processBullet(Entity b, long now) {
        World w = b.worldObj;
        if (w == null) return;

        BulletConfiguration conf = null;
        if (b instanceof EntityBulletBaseNT) {
            conf = ((EntityBulletBaseNT) b).getConfig();
        }

        if (b instanceof EntityBulletBaseMK4) {
            BulletConfig cfg = ((EntityBulletBaseMK4) b).getBulletConfig();
            if (cfg != null && AddonsConfig.fireNoBlockDamage && cfg.id == 73) {
                return;
            }
        }

        if (conf != null && conf.incendiary > 0 && AddonsConfig.fireNoBlockDamage) {
            return;
        }

        Vec3 prev = Vec3.createVectorHelper(b.prevPosX, b.prevPosY, b.prevPosZ);

        double endX = b.posX, endY = b.posY, endZ = b.posZ;
        if (b.isDead) {
            double dirX = b.posX - b.prevPosX;
            double dirY = b.posY - b.prevPosY;
            double dirZ = b.posZ - b.prevPosZ;
            double len = Math.sqrt(dirX * dirX + dirY * dirY + dirZ * dirZ);
            if (len < 0.001) {
                dirX = b.motionX; dirY = b.motionY; dirZ = b.motionZ;
                len = Math.sqrt(dirX * dirX + dirY * dirY + dirZ * dirZ);
            }
            if (len > 0.001) {
                endX += dirX / len * 2.0;
                endY += dirY / len * 2.0;
                endZ += dirZ / len * 2.0;
            }
        }

        Vec3 cur = Vec3.createVectorHelper(endX, endY, endZ);

        MovingObjectPosition mop = w.rayTraceBlocks(prev, cur);
        if (mop == null || mop.typeOfHit != MovingObjectPosition.MovingObjectType.BLOCK) return;
        if (mop.hitVec == null) return;

        int x = mop.blockX, y = mop.blockY, z = mop.blockZ;
        Block bl = w.getBlock(x, y, z);
        int meta = w.getBlockMetadata(x, y, z);

        int maxHits = getHitsFor(bl, meta);
        if (maxHits <= 0) return;
        
        
        String key = w.provider.dimensionId + ":" + x + ":" + y + ":" + z;
        Rec rec = damage.get(key);

        if (rec != null && now - rec.lastHit < 200) return;

        if (rec == null) {
            rec = new Rec();
            rec.dim = w.provider.dimensionId;
            rec.x = x; rec.y = y; rec.z = z;
            damage.put(key, rec);
        }

        rec.lastHit = now;
        rec.hits += AggressionHandler.getGunMultiplier(b);

        int stage = (int) (rec.hits / maxHits * 10.0f);
        if (stage > 9) stage = 9;
        if (stage != rec.sentStage) {
            rec.sentStage = stage;
            w.destroyBlockInWorldPartially(getFakeId(rec), x, y, z, stage);
        }

        if (rec.hits >= maxHits) {
            damage.remove(key);
            w.destroyBlockInWorldPartially(getFakeId(rec), x, y, z, -1);
            w.playAuxSFX(2001, x, y, z, Block.getIdFromBlock(bl) + (meta << 12));
            w.setBlockToAir(x, y, z);
        }
    }

    private static int getHitsFor(Block bl, int meta) {
        java.util.ArrayList<String> names = new java.util.ArrayList<String>();

        String reg = (String) Block.blockRegistry.getNameForObject(bl);
        if (reg != null) {
            reg = reg.toLowerCase();
            int idx = reg.indexOf(':');
            if (idx >= 0) reg = reg.substring(idx + 1);
            names.add(reg);
            int dot = reg.lastIndexOf('.');
            if (dot >= 0) names.add(reg.substring(dot + 1));
        }

        String loc = bl.getUnlocalizedName();
        if (loc != null) {
            if (loc.endsWith(".name")) loc = loc.substring(0, loc.length() - 5);
            names.add(loc.toLowerCase());
            int dot = loc.lastIndexOf('.');
            if (dot >= 0) names.add(loc.substring(dot + 1).toLowerCase());
        }

        System.out.println("[AGGRO] Map size: " + AddonsConfig.bulletBlockHits.size()
                + " | trying: " + names + " meta=" + meta);

        for (String name : names) {
            Integer exact = AddonsConfig.bulletBlockHits.get(name + ":" + meta);
            if (exact != null) return exact.intValue();
            Integer any = AddonsConfig.bulletBlockHits.get(name);
            if (any != null) return any.intValue();
        }
        return 0;
    }

    private static int getFakeId(Rec rec) {
        int h = rec.x * 92837111 ^ rec.y * 689287499 ^ rec.z * 283923481;
        return 1000000 + Math.abs(h) % 900000;
    }
}