package com.skyth.gtnhnihilo.peltier;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.StatCollector;
import net.minecraftforge.common.util.ForgeDirection;

import gregtech.api.enums.GTValues;
import gregtech.api.enums.Textures;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.implementations.MTEBasicGenerator;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.render.TextureFactory;

/**
 * Dimensional Peltier Generator (MV, HV, EV): one end of a single-block pair in two places. Each generator makes its
 * own power from the pair's Heat Difference, up to 1 amp of its voltage, less 5% efficiency per tier (see
 * {@link PeltierHeat#generatorOutput}). Free power, no fuel, no tank; right-click opens the link screen. Both chunks
 * must be loaded. Paired by name (see {@link PeltierLink}).
 */
public class MTEPeltierGenerator extends MTEBasicGenerator implements PeltierLink.End {

    public static final int KIND = 0;
    private static final int RECHECK = 20;
    /** Client side: the running sound while it plays. */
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

    @Override
    public int cap() {
        return PeltierHeat.GENERATOR_FULL;
    }

    @Override
    public int slices() {
        return 1;
    }

    @Override
    public int efficiency() {
        return 100;
    }

    @Override
    public boolean outputs() {
        return true;
    }

    /** EU/t this generator puts out now. */
    public long share() {
        return share;
    }

    public PeltierLink.State state() {
        return state;
    }

    private void update() {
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
        sound = com.skyth.gtnhnihilo.client.PeltierSound.update(getBaseMetaTileEntity(), sound);
    }

    /** GT skips client ticks unless asked: they restart the running sound if it ended. */
    @Override
    public boolean needsClientTick() {
        return true;
    }

    @Override
    public void onPostTick(IGregTechTileEntity base, long tick) {
        if (!base.isServerSide()) {
            sound = com.skyth.gtnhnihilo.client.PeltierSound.update(base, sound);
            return;
        }
        // check on the first tick too, so a freshly loaded generator doesn't read as stopped and lose its warmth
        if (!checked || tick % RECHECK == 0) {
            update();
            checked = true;
        }
        boolean on = share > 0 && base.isAllowedToWork();
        // the other end not loaded yet (a restart, a chunk loading late) keeps the warmth
        warm = on ? PeltierHeat.warmUp(warm, 1) : state == PeltierLink.State.UNLOADED ? warm : 0;
        long eu = Math.round(share * warm);
        if (on && eu > 0)
            base.increaseStoredEnergyUnits(Math.min(eu, maxEUStore() - base.getUniversalEnergyStored()), true);
        base.setActive(on);
    }

    @Override
    public boolean onRightclick(IGregTechTileEntity base, EntityPlayer p, ForgeDirection side, float x, float y,
        float z) {
        // no fuel and no tank: right-clicking opens the link screen (GT handles tools before this)
        if (base.isServerSide() && p instanceof net.minecraft.entity.player.EntityPlayerMP mp)
            PeltierNet.show(this, mp);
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
                    .toLowerCase()));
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
    public boolean allowPutStack(IGregTechTileEntity base, int slot, ForgeDirection side, ItemStack s) {
        return false;
    }

    // ---- looks: an HV casing with the teleporter's eye on top and sides, energy out at the front ----

    @Override
    public ITexture[] getFront(byte c) {
        return new ITexture[] { super.getFront(c)[0], Textures.BlockIcons.OVERLAYS_ENERGY_OUT[mTier] };
    }

    @Override
    public ITexture[] getFrontActive(byte c) {
        return getFront(c);
    }

    // no face: plain hull on top and bottom
    @Override
    public ITexture[] getTop(byte c) {
        return new ITexture[] { super.getTop(c)[0] };
    }

    @Override
    public ITexture[] getTopActive(byte c) {
        return getTop(c);
    }

    /** A hot panel on the side left of the front and a cold one on the right, running or not. */
    @Override
    public ITexture[] getTexture(gregtech.api.interfaces.tileentity.IGregTechTileEntity base, ForgeDirection side,
        ForgeDirection facing, int colorIndex, boolean active, boolean redstone) {
        boolean flat = facing == ForgeDirection.UP || facing == ForgeDirection.DOWN;
        ForgeDirection hot = flat ? ForgeDirection.EAST : facing.getRotation(ForgeDirection.UP);
        if (side != hot && side != hot.getOpposite())
            return super.getTexture(base, side, facing, colorIndex, active, redstone);
        boolean isHot = side == hot;
        ITexture hull = super.getSides((byte) colorIndex)[0];
        ITexture panel = TextureFactory.of(isHot ? PeltierIcon.GENERATOR_HOT : PeltierIcon.GENERATOR_COLD);
        if (!active) return new ITexture[] { hull, panel };
        return new ITexture[] { hull, panel, TextureFactory.builder()
            .addIcon(isHot ? PeltierIcon.GENERATOR_HOT_GLOW : PeltierIcon.GENERATOR_COLD_GLOW)
            .glow()
            .build() };
    }

    // any side that is not hot or cold: plain hull
    @Override
    public ITexture[] getSides(byte c) {
        return new ITexture[] { super.getSides(c)[0] };
    }

    @Override
    public ITexture[] getSidesActive(byte c) {
        return getSides(c);
    }

    @Override
    public void getWailaNBTData(net.minecraft.entity.player.EntityPlayerMP player,
        net.minecraft.tileentity.TileEntity te, NBTTagCompound tag, net.minecraft.world.World world, int x, int y,
        int z) {
        super.getWailaNBTData(player, te, tag, world, x, y, z);
        PeltierWaila.put(tag, getBaseMetaTileEntity().isAllowedToWork() ? Math.round(share * warm) : 0, mTier);
    }

    @Override
    public void getWailaBody(ItemStack stack, List<String> tip, mcp.mobius.waila.api.IWailaDataAccessor acc,
        mcp.mobius.waila.api.IWailaConfigHandler config) {
        super.getWailaBody(stack, tip, acc, config);
        PeltierWaila.line(tip, acc.getNBTData());
    }
}
