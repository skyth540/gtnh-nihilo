package com.skyth.gtnhnihilo.peltier;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.WorldServer;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.common.util.ForgeDirection;

import com.mojang.authlib.GameProfile;
import com.skyth.gtnhnihilo.recipe.PoolSelfTest.Check;

import gregtech.api.enums.ItemList;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;

/**
 * Self-test of the Peltier generators: the heat table, the formulas, links (join, a third controller, leaving), a
 * Generator pair between the Overworld and the Nether, and an Array pair built unevenly (the weaker end sets the pace).
 */
public final class PeltierSelfTest {

    private PeltierSelfTest() {}

    public static void run(WorldServer ow, int x, int y, int z, Check c) {
        WorldServer nether = MinecraftServer.getServer()
            .worldServerForDimension(-1);
        WorldServer end = MinecraftServer.getServer()
            .worldServerForDimension(1);
        int netherHeat = PeltierHeat.at(nether, x, 64, z), endHeat = PeltierHeat.at(end, x, 64, z);
        String sounds = "";
        try (java.io.InputStream in = PeltierSelfTest.class.getResourceAsStream("/assets/gtnhnihilo/sounds.json")) {
            if (in != null) sounds = new String(
                org.apache.commons.io.IOUtils.toByteArray(in),
                java.nio.charset.StandardCharsets.UTF_8);
        } catch (java.io.IOException e) {}
        boolean ogg = PeltierSelfTest.class.getResource("/assets/gtnhnihilo/sounds/peltier_loop.ogg") != null;
        c.check(
            "Peltier running sound is registered and packed",
            sounds.contains("\"peltier_loop\"") && ogg,
            "json=" + sounds.contains("peltier_loop") + " ogg=" + ogg);
        c.check(
            "Peltier heat in \u00b0F, as the readout shows: Nether 200, End 50, plains 80, desert 200, ice plains 0",
            netherHeat == 200 && endHeat == 50
                && PeltierHeat.biome(BiomeGenBase.plains) == 80
                && PeltierHeat.biome(BiomeGenBase.desert) == 200
                && PeltierHeat.biome(BiomeGenBase.icePlains) == 0,
            netherHeat + " " + endHeat + " " + PeltierHeat.biome(BiomeGenBase.desert));
        // the NEI calculator's list: every world on it exists, with the heat it has in game
        StringBuilder wrong = new StringBuilder();
        java.util.Map<String, Integer> real = new java.util.HashMap<>();
        for (int id : net.minecraftforge.common.DimensionManager.getStaticDimensionIDs()) {
            try {
                net.minecraft.world.WorldProvider pr = net.minecraftforge.common.DimensionManager.createProviderFor(id);
                pr.registerWorld(ow);
                pr.dimensionId = id;
                BiomeGenBase bb = pr.worldChunkMgr == null ? null : pr.worldChunkMgr.getBiomeGenAt(0, 0);
                if (bb != null) real.put(
                    pr.getDimensionName(),
                    PeltierHeat.overrides()
                        .getOrDefault(pr.getDimensionName(), PeltierHeat.biome(bb) + PeltierHeat.planet(pr)));
            } catch (Throwable ignored) {}
        }
        int worlds = 0;
        for (PeltierWorlds.Place p : PeltierWorlds.all()) {
            if (p.icon() == null) wrong.append(" no icon: ")
                .append(p.name);
            if (p.dimName == null) continue;
            worlds++;
            Integer h = p.dimName.equals("Nether") ? Integer.valueOf(netherHeat)
                : p.dimName.equals("The End") ? Integer.valueOf(endHeat) : real.get(p.dimName);
            if (h == null || h != p.heat) wrong.append(" ")
                .append(p.name)
                .append(" ")
                .append(p.heat)
                .append("/")
                .append(h);
        }
        c.check(
            "Peltier calculator in NEI: " + worlds + " worlds' heats match the game, and every place has an icon",
            wrong.length() == 0 && worlds >= 8,
            wrong.toString());
        // space: rocket tiers apart, the Nether and the End are the Overworld
        int mars = PeltierSpace.dim("Mars"), venus = PeltierSpace.dim("Venus"), pluto = PeltierSpace.dim("Pluto"),
            ross = PeltierSpace.dim("Ross128b");
        c.check(
            "Peltier distance: 25% a rocket tier apart (Overworld-Nether x1, -Mars x1.25, Venus-Pluto x1.75; Ross128b tier 3)",
            PeltierSpace.bonus(0, -1) == 1 && PeltierSpace.bonus(-1, 1) == 1
                && mars != 0
                && PeltierSpace.bonus(0, mars) == 1.25
                && venus != 0
                && pluto != 0
                && PeltierSpace.bonus(venus, pluto) == 1.75
                && PeltierSpace.bonus("Overworld", "Pluto") == 2.5
                && ross != 0
                && PeltierSpace.tier(ross) == 3
                && PeltierHeat.difference(200, -100, 1.5) == 450,
            "Mars " + mars
                + " t"
                + PeltierSpace.tier(mars)
                + ", Venus t"
                + PeltierSpace.tier(venus)
                + ", Pluto t"
                + PeltierSpace.tier(pluto)
                + ", Ross128b t"
                + PeltierSpace.tier(ross));
        c.check(
            "Peltier formulas: Generator 1A at 1,000 less 5% a tier (MV 23, HV 87 at 200; EV 409 at 250, 1,638 at 1,000+); Array diff x slices x 10 x efficiency, coils 5% to 100%",
            PeltierHeat.generatorOutput(200, 2) == 23 && PeltierHeat.generatorOutput(-200, 3) == 87
                && PeltierHeat.generatorOutput(250, 4) == 409
                && PeltierHeat.generatorOutput(1500, 4) == 1638
                && PeltierHeat.arrayOutput(100, 90, 4, 50) == 1800
                && Math.abs(PeltierHeat.warmUp(0, PeltierHeat.WARM_TICKS) - 0.95) < 0.001
                && PeltierHeat.warmUp(0, 20) < 0.01
                && PeltierHeat.warmUp(0.5, 20) > 0.5
                && PeltierHeat.arrayOutput(-60, 90, 8, 75) == 3600
                && PeltierHeat.coilEfficiency(1) == 5
                && PeltierHeat.coilEfficiency(4) == 25
                && PeltierHeat.coilEfficiency(9) == 100
                && PeltierHeat.coilEfficiency(10) == 0,
            PeltierHeat.generatorOutput(200, 3) + " " + PeltierHeat.arrayOutput(100, 90, 4, 50));

        c.check(
            "Peltier WAILA tier: up to 3.9A of a tier, then 1A of the next (136 MV, 511 MV, 512 HV, 5 ULV)",
            PeltierWaila.outTier(136) == 2 && PeltierWaila.outTier(511) == 2
                && PeltierWaila.outTier(512) == 3
                && PeltierWaila.outTier(5) == 0,
            PeltierWaila.outTier(136) + " " + PeltierWaila.outTier(512));

        EntityPlayer po = FakePlayerFactory.get(ow, new GameProfile(null, "[SkyPeltierTest]"));
        EntityPlayer pn = FakePlayerFactory.get(nether, new GameProfile(null, "[SkyPeltierTest]"));
        clear(ow, x, y, z);
        clear(nether, x, y, z);

        // ---- Generator pair
        IGregTechTileEntity mo = place(ow, po, SkyPeltier.generator, x, y, z);
        IGregTechTileEntity mn = place(nether, pn, SkyPeltier.generator, x, y, z);
        MTEPeltierGenerator a = (MTEPeltierGenerator) mo.getMetaTileEntity(),
            b = (MTEPeltierGenerator) mn.getMetaTileEntity();
        tick(mo, mn);
        PeltierLink.create(a, "selftest generator");
        PeltierLink.setLink(a, "selftest generator");
        boolean alone = PeltierLink.other(a).state == PeltierLink.State.ALONE;
        boolean listed = false;
        for (String[] f : PeltierLink.links(b)) listed |= f[0].equals("selftest generator");
        PeltierLink.setLink(b, "selftest generator");
        for (int t = 0; t < 41; t++) tick(mo, mn); // pair up
        a.warmForTest(1); // skip the warm-up, so a second of ticks shows power
        b.warmForTest(1);
        long before = mo.getStoredEU();
        for (int t = 0; t < 21; t++) tick(mo, mn);
        long share = PeltierHeat.generatorOutput(PeltierLink.difference(a, b), 3);
        c.check(
            "Peltier Generator: a link waits alone, shows on the other's list, then each makes its own power",
            alone && listed
                && a.state() == PeltierLink.State.OK
                && a.share() == share
                && b.share() == share
                && share > 0
                && mo.getStoredEU() > before,
            "alone=" + alone
                + " listed="
                + listed
                + " state="
                + a.state()
                + " share="
                + a.share()
                + "/"
                + share
                + " heat "
                + a.heat()
                + "/"
                + b.heat()
                + " stored "
                + before
                + "->"
                + mo.getStoredEU());

        // a third generator on the link, in the Overworld: crowded
        IGregTechTileEntity m3 = place(ow, po, SkyPeltier.generator, x + 2, y, z);
        MTEPeltierGenerator third = (MTEPeltierGenerator) m3.getMetaTileEntity();
        tick(m3);
        PeltierLink.setLink(third, "selftest generator");
        PeltierLink.State crowded = PeltierLink.other(a).state;
        PeltierLink.setLink(third, "");
        PeltierLink.State back = PeltierLink.other(a).state;
        PeltierLink.setLink(b, "");
        PeltierLink.State left = PeltierLink.other(a).state;
        c.check(
            "Peltier link: a third controller jams it, leaving frees it, the other leaving stops it",
            crowded == PeltierLink.State.CROWDED && back == PeltierLink.State.OK && left == PeltierLink.State.ALONE,
            crowded + " " + back + " " + left);
        // spacing: a Peltier machine on any link two blocks away halves this one; off its link it no longer counts
        PeltierLink.create(third, "selftest neighbour");
        PeltierLink.setLink(third, "selftest neighbour");
        boolean near = PeltierLink.tooClose(a);
        PeltierLink.setLink(third, "");
        boolean apart = !PeltierLink.tooClose(a);
        PeltierLink.delete(third, "selftest neighbour");
        c.check(
            "Peltier spacing: another Peltier machine within 2 chunks halves the power",
            near && apart,
            near + " " + apart);
        PeltierLink.unregister(a);
        PeltierLink.unregister(b);
        PeltierLink.unregister(third);
        ow.setBlockToAir(x, y, z);
        ow.setBlockToAir(x + 2, y, z);
        nether.setBlockToAir(x, y, z);

        // ---- Array pair, built unevenly: 2 slices in the Overworld, 3 in the Nether
        int ax = x, az = z + 10;
        IGregTechTileEntity co = buildArray(ow, po, ax, y, az, 2);
        IGregTechTileEntity cn = buildArray(nether, pn, ax, y, az, 3);
        MTEPeltierArray ao = (MTEPeltierArray) co.getMetaTileEntity(), an = (MTEPeltierArray) cn.getMetaTileEntity();
        IGregTechTileEntity dyn = place(ow, po, ItemList.Hatch_Dynamo_EV.get(1L), ax, y + 2, az);
        // a maintenance hatch on the housing beside each controller
        place(ow, po, ItemList.Hatch_Maintenance.get(1L), ax + 1, y, az);
        place(nether, pn, ItemList.Hatch_Maintenance.get(1L), ax + 1, y, az);
        ao.checkStructure(true, co);
        an.checkStructure(true, cn);
        PeltierLink.create(ao, "selftest array");
        PeltierLink.setLink(ao, "selftest array");
        PeltierLink.setLink(an, "selftest array");
        for (int t = 0; t < 240; t++) {
            ao.mWrench = ao.mScrewdriver = ao.mSoftMallet = ao.mHardHammer = ao.mSolderingTool = ao.mCrowbar = true;
            an.mWrench = an.mScrewdriver = an.mSoftMallet = an.mHardHammer = an.mSolderingTool = an.mCrowbar = true;
            co.enableWorking();
            cn.enableWorking();
            tick(co, cn, dyn);
        }
        long pair = PeltierLink.pairOutput(ao, an);
        c.check(
            "Peltier Array pair: 2 slices + 3 slices run as 2; only the end with a dynamo puts out, the whole pair as far as it has warmed up",
            ao.mMachine && an.mMachine
                && ao.slices() == 2
                && an.slices() == 3
                && pair > 0
                && ao.warm() > 0
                && ao.mEUt == Math.round(pair * ao.warm()) // still warming up
                && an.mEUt <= 0
                && dyn.getStoredEU() > 0,
            "formed " + ao.mMachine
                + "/"
                + an.mMachine
                + " slices "
                + ao.slices()
                + "/"
                + an.slices()
                + " cap "
                + ao.cap()
                + " eff "
                + ao.efficiency()
                + " heat "
                + ao.heat()
                + "/"
                + an.heat()
                + " eut "
                + ao.mEUt
                + "/"
                + an.mEUt
                + " expected "
                + pair
                + " dynamo "
                + dyn.getStoredEU());
        int side = ForgeDirection.NORTH.getOpposite()
            .ordinal();
        int coldMeta = junctionMeta(ow, ax, y, az), hotMeta = junctionMeta(nether, ax, y, az);
        c.check(
            "Peltier Array: junction faces toward the air gap turn blue at the cold end (Overworld), red at the hot end (Nether)",
            coldMeta == BlockPeltierJunction.meta(BlockPeltierJunction.COLD, side)
                && hotMeta == BlockPeltierJunction.meta(BlockPeltierJunction.HOT, side),
            "overworld " + coldMeta + " nether " + hotMeta + " side " + side);
        c.check(
            "Peltier Housing's casing texture slot (hatches on it) holds the housing's own texture",
            gregtech.api.enums.Textures.BlockIcons.getTextureIndex(
                gregtech.api.enums.Textures.BlockIcons.getCasingTextureForId(SkyPeltier.HOUSING_TEXTURE))
                == SkyPeltier.HOUSING_TEXTURE
                && gregtech.api.enums.Textures.BlockIcons.getCasingTextureForId(SkyPeltier.HOUSING_TEXTURE) != null,
            "id " + SkyPeltier.HOUSING_TEXTURE);
        PeltierLink.unregister(ao);
        PeltierLink.unregister(an);
    }

    /** Metadata of the first junction casing behind an array's controller. */
    private static int junctionMeta(WorldServer w, int x, int y, int z) {
        for (int dz = -30; dz <= 30; dz++) for (int dx = -1; dx <= 1; dx++)
            for (int dy = 1; dy <= 3; dy++) if (w.getBlock(x + dx, y + dy, z + dz) == SkyPeltier.junction)
                return w.getBlockMetadata(x + dx, y + dy, z + dz);
        return -1;
    }

    private static IGregTechTileEntity buildArray(WorldServer w, EntityPlayer p, int x, int y, int z, int slices) {
        IGregTechTileEntity te = place(w, p, SkyPeltier.array, x, y, z);
        ItemStack trigger = SkyPeltier.array.copy();
        com.gtnewhorizon.structurelib.alignment.constructable.ChannelDataAccessor
            .setChannelData(trigger, gregtech.common.misc.GTStructureChannels.STRUCTURE_LENGTH.get(), slices);
        com.gtnewhorizon.structurelib.alignment.constructable.ChannelDataAccessor
            .setChannelData(trigger, gregtech.common.misc.GTStructureChannels.SOLENOID.get(), 3); // EV solenoids
        ((MTEPeltierArray) te.getMetaTileEntity()).construct(trigger, false);
        return te;
    }

    private static void clear(WorldServer w, int x, int y, int z) {
        for (int dx = -3; dx <= 5; dx++)
            for (int dy = -3; dy <= 6; dy++) for (int dz = -12; dz <= 30; dz++) w.setBlockToAir(x + dx, y + dy, z + dz);
    }

    private static IGregTechTileEntity place(WorldServer w, EntityPlayer p, ItemStack stack, int x, int y, int z) {
        ((ItemBlock) stack.getItem()).placeBlockAt(stack.copy(), p, w, x, y, z, 1, 0.5f, 0.5f, 0.5f, 0);
        IGregTechTileEntity te = (IGregTechTileEntity) w.getTileEntity(x, y, z);
        te.setFrontFacing(ForgeDirection.NORTH);
        return te;
    }

    private static void tick(IGregTechTileEntity... tes) {
        for (IGregTechTileEntity te : tes) ((net.minecraft.tileentity.TileEntity) te).updateEntity();
    }
}
