package com.skyth.gtnhnihilo.content;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.block.Block;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;

import com.skyth.gtnhnihilo.recipe.StoneGenTable;
import com.skyth.gtnhnihilo.recipe.TwilightPool;
import com.skyth.gtnhnihilo.world.StoneGenWorld;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/**
 * What the stone-generation fluids are like outside a tank.
 * <ul>
 * <li>{@link Kind#HOT}: molten metals and obsidian. They stay liquid wherever they're poured and burn like lava.</li>
 * <li>Room-temperature liquids (acids, oil, salt and alien water): they stay liquid in the Overworld, the Twilight
 * Forest and the Nether (salt water boils there, like water) and on the planets whose stone they make; elsewhere they
 * boil away. Off their planet, flowing lava or molten metal touching one makes plain cobblestone (StoneGenWorld).</li>
 * <li>{@link Kind#CRYO}: liquefied gases. Liquid only on their own cold bodies.</li>
 * </ul>
 * Swimming in one does something, checked twice a second for every living thing in it.
 */
public final class FluidNature {

    public enum Kind {
        HOT,
        ACID,
        TOXIC,
        OIL,
        ALIEN,
        SALT,
        CRYO
    }

    private static final Map<String, Kind> KINDS = new HashMap<>();
    static {
        for (String n : new String[] { "molten.lead", "molten.iron", "molten.copper", "molten.tin", "molten.obsidian" })
            KINDS.put(n, Kind.HOT);
        KINDS.put("sulfuricacid", Kind.ACID);
        KINDS.put("hydrofluoricacid_gt5u", Kind.ACID);
        KINDS.put("chlorobenzene", Kind.TOXIC);
        KINDS.put("liquid_extra_heavy_oil", Kind.OIL);
        KINDS.put("unknowwater", Kind.ALIEN);
        KINDS.put("saltwater", Kind.SALT);
    }
    /** {@link #kind} by fluid name, for the fluids asked about so far (from the client and the server thread). */
    private static final Map<String, Optional<Kind>> LOOKED_UP = new ConcurrentHashMap<>();

    private FluidNature() {}

    /** The kind of a stone-generation fluid; CRYO for the liquefied gases, null for anything else. */
    public static Kind kind(Fluid f) {
        return f == null ? null
            : LOOKED_UP.computeIfAbsent(f.getName(), n -> Optional.ofNullable(lookUp(f)))
                .orElse(null);
    }

    private static Kind lookUp(Fluid f) {
        Kind k = KINDS.get(f.getName());
        if (k != null) return k;
        for (StoneGenTable.Row r : StoneGenTable.allRows()) if (r.body() != null && r.isCatalyst(f)) return Kind.CRYO;
        return null;
    }

    /** A liquid that sits at room temperature (not hot, not cryogenic). */
    public static boolean roomTemperature(Fluid f) {
        Kind k = kind(f);
        return k != null && k != Kind.HOT && k != Kind.CRYO;
    }

    /** Lava or a molten metal: the hot half of a cobblestone generator. */
    public static boolean hot(Fluid f) {
        return f == FluidRegistry.LAVA || kind(f) == Kind.HOT;
    }

    /** Whether the fluid stays liquid in this world by its nature; if not, it may still by the stone table. */
    public static boolean staysLiquid(Fluid f, World w) {
        Kind k = kind(f);
        if (k == null || k == Kind.CRYO) return false;
        if (k == Kind.HOT) return true;
        int dim = w.provider.dimensionId;
        return dim == 0 || dim == TwilightPool.twilightDimension() || dim == -1 && k != Kind.SALT;
    }

    /** LivingUpdateEvent: every 10 ticks, whatever the entity stands or swims in. */
    public static final class Swim {

        @SubscribeEvent
        public void onLiving(LivingEvent.LivingUpdateEvent e) {
            EntityLivingBase m = e.entityLiving;
            if (m.worldObj.isRemote || m.ticksExisted % 10 != 0) return;
            Fluid f = fluidAt(m.worldObj, m.posX, m.boundingBox.minY + 0.1, m.posZ);
            if (f == null) f = fluidAt(m.worldObj, m.posX, m.posY + m.getEyeHeight(), m.posZ);
            Kind k = kind(f);
            if (k != null) apply(m, k, f);
        }
    }

    private static Fluid fluidAt(World w, double x, double y, double z) {
        Block b = w.getBlock(MathHelper.floor_double(x), MathHelper.floor_double(y), MathHelper.floor_double(z));
        return b.getMaterial()
            .isLiquid() ? StoneGenWorld.fluidOf(b) : null;
    }

    /** One dose, every half second while in the fluid. */
    public static void apply(EntityLivingBase m, Kind k, Fluid f) {
        switch (k) {
            case HOT:
                if (!m.isImmuneToFire()) {
                    m.setFire(15);
                    m.attackEntityFrom(DamageSource.lava, 4f);
                }
                break;
            case ACID:
                m.attackEntityFrom(DamageSource.magic, "hydrofluoricacid_gt5u".equals(f.getName()) ? 3f : 2f);
                effect(m, Potion.poison, 100, 0);
                effect(m, Potion.confusion, 200, 0);
                effect(m, Potion.blindness, 60, 0);
                break;
            case TOXIC:
                effect(m, Potion.poison, 100, 0);
                effect(m, Potion.confusion, 200, 0);
                break;
            case OIL:
                effect(m, Potion.moveSlowdown, 60, 1);
                effect(m, Potion.blindness, 60, 0);
                break;
            case ALIEN:
                effect(m, Potion.confusion, 200, 0);
                effect(m, Potion.weakness, 200, 0);
                break;
            case SALT:
                effect(m, Potion.hunger, 60, 0);
                break;
            case CRYO:
                m.attackEntityFrom(DamageSource.generic, 1f);
                effect(m, Potion.moveSlowdown, 60, 1);
                if (f.getName()
                    .contains("fluorine")
                    || f.getName()
                        .contains("hydricsulfur"))
                    effect(m, Potion.poison, 100, 0);
                break;
        }
    }

    private static void effect(EntityLivingBase m, Potion p, int ticks, int amp) {
        m.addPotionEffect(new PotionEffect(p.id, ticks, amp));
    }
}
