package com.skyth.gtnhnihilo.peltier;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidStack;

import com.skyth.gtnhnihilo.client.PeltierSound;

import gregtech.api.enums.GTValues;
import gregtech.api.enums.Textures;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.implementations.MTEBasicGenerator;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.render.TextureFactory;
import mcp.mobius.waila.api.IWailaConfigHandler;
import mcp.mobius.waila.api.IWailaDataAccessor;

/**
 * Dimensional Peltier Generator (MV, HV, EV): one end of a single-block pair in two places. Each generator makes its
 * own power from the pair's Heat Difference, up to 1 amp of its voltage, less 5% efficiency per tier (see
 * {@link PeltierHeat#generatorOutput}). Free power, no fuel, no tank; right-click opens the link screen. Both chunks
 * must be loaded. Paired by name (see {@link PeltierLink}).
 */
public class MTEPeltierGenerator extends MTEBasicGenerator implements PeltierLink.End {

    public static final int KIND = 0;
    private static final int RECHECK = 20;
    private static final ITexture HOT = TextureFactory.of(PeltierIcon.GENERATOR_HOT),
        COLD = TextureFactory.of(PeltierIcon.GENERATOR_COLD), HOT_GLOW = glow(PeltierIcon.GENERATOR_HOT_GLOW),
        COLD_GLOW = glow(PeltierIcon.GENERATOR_COLD_GLOW);

    /** Client side: the running sound while it plays (a client-only class, so not named here). */
    private Object sound;

    private final PeltierLink link = new PeltierLink();
    /** EU/t this generator puts out once warmed up ({@link #state} says why when 0). */
    private long share;
    /** 0 when cold, 1 at full power; see {@link PeltierHeat#warmUp}. */
    private double warm;
    private boolean checked;
    private PeltierLink.State state = PeltierLink.State.UNNAMED;
    private int otherHeat;

    public MTEPeltierGenerator(int id, String name, String nameRegional, int tier) {
        super(id, name, nameRegional, tier, new String[0]);
    }

    public MTEPeltierGenerator(String name, int tier, String[] description, ITexture[][][] textures) {
        super(name, tier, description, textures);
    }

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity te) {
        return new MTEPeltierGenerator(mName, mTier, mDescriptionArray, mTextures);
    }

    // ---- the pair ----

    @Override
    public int kind() {
        return KIND;
    }

    @Override
    public IGregTechTileEntity base() {
        return getBaseMetaTileEntity();
    }

    @Override
    public PeltierLink link() {
        return link;
    }

    @Override
    public boolean ready() {
        return true;
    }

    @Override
    public int heat() {
        IGregTechTileEntity b = getBaseMetaTileEntity();
        return PeltierHeat.at(b.getWorld(), b.getXCoord(), b.getYCoord(), b.getZCoord());
    }

    /** EU/t this generator puts out once warmed up. */
    public long share() {
        return share;
    }

    public PeltierLink.State state() {
        return state;
    }

    private void findPair() {
        PeltierLink.Pair p = PeltierLink.other(this);
        state = p.state;
        if (p.state != PeltierLink.State.OK) {
            share = 0;
            return;
        }
        otherHeat = p.other.heat();
        long own = PeltierHeat.generatorOutput(PeltierLink.difference(this, p.other), mTier);
        share = PeltierLink.tooClose(this) ? own / 2 : own;
    }

    /** Self-test only: start already warm, so a few ticks show power. */
    void warmForTest(double w) {
        warm = w;
    }

    /** The active state reached the client: start or stop the running sound now. */
    @Override
    public void onClientSoundStateChanged() {
        sound = PeltierSound.update(getBaseMetaTileEntity(), sound);
    }

    /** GT's tanks skip client ticks: this one needs them to restart the running sound if it ended. */
    @Override
    public boolean needsClientTick() {
        return true;
    }

    @Override
    public void onPostTick(IGregTechTileEntity base, long tick) {
        if (!base.isServerSide()) {
            sound = PeltierSound.update(base, sound);
            return;
        }
        // check on the first tick too, so a freshly loaded generator doesn't read as stopped and lose its warmth
        if (!checked || tick % RECHECK == 0) {
            findPair();
            checked = true;
        }
        boolean on = share > 0 && base.isAllowedToWork();
        // the other end not loaded yet (a restart, a chunk loading late) keeps the warmth
        if (on) warm = PeltierHeat.warmUp(warm, 1);
        else if (state != PeltierLink.State.UNLOADED) warm = 0;
        long eu = Math.round(share * warm);
        if (on && eu > 0)
            base.increaseStoredEnergyUnits(Math.min(eu, maxEUStore() - base.getUniversalEnergyStored()), true);
        base.setActive(on);
    }

    @Override
    public boolean onRightclick(IGregTechTileEntity base, EntityPlayer p, ForgeDirection side, float x, float y,
        float z) {
        // GT handles tools before this
        if (base.isServerSide() && p instanceof EntityPlayerMP mp) PeltierNet.show(this, mp);
        return true;
    }

    @Override
    public void onFirstTick(IGregTechTileEntity base) {
        super.onFirstTick(base);
        if (base.isServerSide()) PeltierLink.register(this);
    }

    @Override
    public void onRemoval() {
        if (getBaseMetaTileEntity().isServerSide()) PeltierLink.unregister(this);
        super.onRemoval();
    }

    @Override
    public void saveNBTData(NBTTagCompound n) {
        super.saveNBTData(n);
        link.save(n);
        n.setDouble("peltierWarm", warm);
    }

    @Override
    public void loadNBTData(NBTTagCompound n) {
        super.loadNBTData(n);
        link.load(n);
        warm = n.getDouble("peltierWarm");
    }

    @Override
    public String[] getInfoData() {
        List<String> l = new ArrayList<>();
        l.add(StatCollector.translateToLocalFormatted("gtnhnihilo.peltier.info.name", link.name));
        l.add(StatCollector.translateToLocalFormatted("gtnhnihilo.peltier.info.heat_here", heat()));
        if (state == PeltierLink.State.OK) {
            l.add(StatCollector.translateToLocalFormatted("gtnhnihilo.peltier.info.heat_there", otherHeat));
            l.add(StatCollector.translateToLocalFormatted("gtnhnihilo.peltier.info.output", share));
            l.add(StatCollector.translateToLocalFormatted("gtnhnihilo.peltier.info.warm", Math.round(warm * 100)));
            if (PeltierLink.tooClose(this)) l.add(StatCollector.translateToLocal("gtnhnihilo.peltier.info.near"));
        } else l.add(
            StatCollector.translateToLocal(
                "gtnhnihilo.peltier.state." + state.name()
                    .toLowerCase(Locale.ROOT)));
        return l.toArray(new String[0]);
    }

    @Override
    public boolean isGivingInformation() {
        return true;
    }

    @Override
    public String[] getDescription() {
        return new String[] { StatCollector.translateToLocal("gtnhnihilo.peltier.info1"),
            StatCollector.translateToLocal("gtnhnihilo.peltier.warm"),
            StatCollector.translateToLocalFormatted(
                "gtnhnihilo.peltier.generator.formula",
                String.format("%,d", GTValues.V[mTier]),
                String.format("%,d", PeltierHeat.GENERATOR_FULL)),
            StatCollector.translateToLocalFormatted(
                "gtnhnihilo.peltier.generator.efficiency",
                PeltierHeat.generatorEfficiency(mTier)),
            StatCollector.translateToLocal("gtnhnihilo.peltier.generator.split"),
            StatCollector.translateToLocal("gtnhnihilo.peltier.space"),
            StatCollector.translateToLocal("gtnhnihilo.peltier.generator.link"),
            StatCollector.translateToLocal("gtnhnihilo.peltier.pair"),
            StatCollector.translateToLocal("gtnhnihilo.peltier.spacing") };
    }

    // ---- generator plumbing: no fuel ----

    @Override
    public int getCapacity() {
        return 0;
    }

    /** Sends at its own voltage, up to 2 amps. */
    @Override
    public long maxEUOutput() {
        return GTValues.V[mTier];
    }

    @Override
    public long maxAmperesOut() {
        return 2;
    }

    @Override
    public long maxEUStore() {
        return GTValues.V[mTier] * 64L;
    }

    @Override
    public int getPollution() {
        return 0;
    }

    @Override
    public int getEfficiency() {
        return 100;
    }

    @Override
    public RecipeMap<?> getRecipeMap() {
        return null;
    }

    @Override
    public boolean canTankBeFilled() {
        return false;
    }

    @Override
    public boolean isFluidInputAllowed(FluidStack fluid) {
        return false; // GT looks in the recipe map, and there is none
    }

    @Override
    public boolean allowPutStack(IGregTechTileEntity base, int slot, ForgeDirection side, ItemStack s) {
        return false;
    }

    // ---- looks: a plain hull of its tier, energy out at the front ----

    @Override
    public ITexture[] getFront(byte c) {
        return new ITexture[] { super.getFront(c)[0], Textures.BlockIcons.OVERLAYS_ENERGY_OUT[mTier] };
    }

    private static ITexture glow(PeltierIcon icon) {
        return TextureFactory.builder()
            .addIcon(icon)
            .glow()
            .build();
    }

    /** A hot panel on the side left of the front and a cold one on the right; they glow while it runs. */
    @Override
    public ITexture[] getTexture(IGregTechTileEntity base, ForgeDirection side, ForgeDirection facing, int colorIndex,
        boolean active, boolean redstone) {
        boolean flat = facing == ForgeDirection.UP || facing == ForgeDirection.DOWN;
        ForgeDirection hot = flat ? ForgeDirection.EAST : facing.getRotation(ForgeDirection.UP);
        if (side != hot && side != hot.getOpposite())
            return super.getTexture(base, side, facing, colorIndex, active, redstone);
        boolean isHot = side == hot;
        ITexture hull = getSides((byte) colorIndex)[0], panel = isHot ? HOT : COLD;
        return active ? new ITexture[] { hull, panel, isHot ? HOT_GLOW : COLD_GLOW } : new ITexture[] { hull, panel };
    }

    @Override
    public void getWailaNBTData(EntityPlayerMP player, TileEntity te, NBTTagCompound tag, World world, int x, int y,
        int z) {
        super.getWailaNBTData(player, te, tag, world, x, y, z);
        PeltierWaila.put(tag, getBaseMetaTileEntity().isAllowedToWork() ? Math.round(share * warm) : 0, mTier);
    }

    @Override
    public void getWailaBody(ItemStack stack, List<String> tip, IWailaDataAccessor acc, IWailaConfigHandler config) {
        super.getWailaBody(stack, tip, acc, config);
        PeltierWaila.line(tip, acc.getNBTData());
    }
}
