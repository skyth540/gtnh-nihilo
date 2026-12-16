package com.skyth.gtnhnihilo.living;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;

/**
 * Token of Travel: counts the blocks its holder walks on the ground, up to {@link #FULL}. Its bar fills as it counts
 * (backwards to a tool's: 0% to 100%), and a full one glows with no bar. Every Biome Shrine ritual uses up one full
 * token, set in the middle of
 * the shrine.
 * <p>
 * Only one token counts at a time: the first one in the inventory that isn't full. Riding,
 * flying, swimming and jumps over 4 blocks in a tick (teleports) don't count.
 */
public class ItemTravelToken extends Item {

    public static final int FULL = 1000;
    private static final String KEY = "steps"; // blocks walked (the key predates the name)
    /** Whole steps are written to the token every this many ticks (each write syncs the slot). */
    private static final int FLUSH_TICKS = 10;

    /** Per player (server side): last position on the ground and the part of a step not yet written. */
    private static final Map<EntityPlayer, double[]> WALK = new WeakHashMap<>();

    public ItemTravelToken() {
        setUnlocalizedName("gtnhnihilo.travel_token");
        setTextureName("gtnhnihilo:travel_token");
        setMaxStackSize(1);
        setMaxDamage(FULL); // the bar (and DuraDisplay's %) reads the steps as durability, see getDamage
        setNoRepair(); // no anvil or crafting-grid merging of two tokens
        setCreativeTab(com.skyth.gtnhnihilo.content.SkyContent.TAB);
    }

    public static int steps(ItemStack s) {
        return s != null && s.hasTagCompound() ? s.getTagCompound()
            .getInteger(KEY) : 0;
    }

    public static boolean full(ItemStack s) {
        return s != null && s.getItem() instanceof ItemTravelToken && steps(s) >= FULL;
    }

    public static void setSteps(ItemStack s, int n) {
        if (!s.hasTagCompound()) s.setTagCompound(new NBTTagCompound());
        s.getTagCompound()
            .setInteger(KEY, Math.max(0, Math.min(FULL, n)));
    }

    /** A full token, for NEI and the self-test. */
    public static ItemStack charged() {
        ItemStack s = new ItemStack(SkyLiving.travelToken);
        setSteps(s, FULL);
        return s;
    }

    @Override
    public void onUpdate(ItemStack stack, World world, Entity entity, int slot, boolean held) {
        if (world.isRemote || !(entity instanceof EntityPlayer p) || full(stack)) return;
        // only the first token that still counts
        for (int i = 0; i < slot && i < p.inventory.mainInventory.length; i++) {
            ItemStack o = p.inventory.mainInventory[i];
            if (o != null && o.getItem() == this && !full(o)) return;
        }
        if (p.inventory.mainInventory.length <= slot || p.inventory.mainInventory[slot] != stack) return;
        double[] w = WALK.get(p);
        boolean walking = p.onGround && p.ridingEntity == null && !p.capabilities.isFlying && !p.isInWater();
        if (w == null) {
            WALK.put(p, new double[] { p.posX, p.posZ, 0 });
            return;
        }
        double dx = p.posX - w[0], dz = p.posZ - w[1];
        w[0] = p.posX;
        w[1] = p.posZ;
        double d = Math.sqrt(dx * dx + dz * dz);
        if (walking && d <= 4) w[2] += d;
        if (w[2] >= 1 && p.ticksExisted % FLUSH_TICKS == 0) {
            int whole = (int) w[2];
            w[2] -= whole;
            setSteps(stack, steps(stack) + whole);
        }
    }

    // ---- bar: fills as it counts (0% to 100%), gone on a full token ----

    /** Damage is the steps still to walk: an empty token reads 0%, a full one is undamaged and shows no bar. */
    @Override
    public int getDamage(ItemStack stack) {
        return FULL - Math.min(FULL, steps(stack));
    }

    @Override
    public int getDisplayDamage(ItemStack stack) {
        return getDamage(stack);
    }

    @Override
    public boolean isDamaged(ItemStack stack) {
        return !full(stack);
    }

    /** The steps are the only state: nothing else writes damage to a token. */
    @Override
    public void setDamage(ItemStack stack, int damage) {}

    @Override
    public boolean showDurabilityBar(ItemStack stack) {
        return !full(stack);
    }

    @Override
    public double getDurabilityForDisplay(ItemStack stack) {
        return 1.0 - Math.min(FULL, steps(stack)) / (double) FULL;
    }

    @Override
    @cpw.mods.fml.relauncher.SideOnly(cpw.mods.fml.relauncher.Side.CLIENT)
    public boolean hasEffect(ItemStack stack) {
        return full(stack);
    }

    @Override
    @cpw.mods.fml.relauncher.SideOnly(cpw.mods.fml.relauncher.Side.CLIENT)
    public boolean hasEffect(ItemStack stack, int pass) {
        return full(stack);
    }

    @Override
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void addInformation(ItemStack stack, EntityPlayer player, List list, boolean advanced) {
        int n = Math.min(FULL, steps(stack));
        list.add(StatCollector.translateToLocalFormatted("gtnhnihilo.travel_token.steps", n, FULL));
        list.add(
            StatCollector
                .translateToLocal(n >= FULL ? "gtnhnihilo.travel_token.full" : "gtnhnihilo.travel_token.walk"));
    }
}
