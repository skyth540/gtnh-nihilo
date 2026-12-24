package com.skyth.gtnhnihilo.peltier;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.management.ItemInWorldManager;
import net.minecraft.server.management.UserListOps;
import net.minecraft.server.management.UserListOpsEntry;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.WorldProvider;
import net.minecraft.world.WorldServer;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.common.util.ForgeDirection;

import org.apache.commons.io.IOUtils;

import com.gtnewhorizon.structurelib.alignment.constructable.ChannelDataAccessor;
import com.mojang.authlib.GameProfile;
import com.skyth.gtnhnihilo.Check;

import cpw.mods.fml.common.Loader;
import gregtech.api.GregTechAPI;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Textures;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.common.misc.GTStructureChannels;
import serverutils.lib.data.ForgePlayer;
import serverutils.lib.data.ForgeTeam;
import serverutils.lib.data.TeamType;
import serverutils.lib.data.Universe;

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
        try (InputStream in = PeltierSelfTest.class.getResourceAsStream("/assets/gtnhnihilo/sounds.json")) {
            if (in != null) sounds = new String(IOUtils.toByteArray(in), StandardCharsets.UTF_8);
        } catch (IOException e) {}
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
        Map<String, Integer> real = new HashMap<>();
        for (int id : DimensionManager.getStaticDimensionIDs()) {
            try {
                WorldProvider pr = DimensionManager.createProviderFor(id);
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
        StringBuilder stations = new StringBuilder();
        for (String planet : new String[] { "Mars", "Jupiter", "Venus" }) {
            try {
                stations.append(
                    PeltierSpace.station(
                        (WorldProvider) Class
                            .forName(
                                "galaxyspace.SolarSystem.satellites." + planet.toLowerCase(Locale.ROOT)
                                    + ".dimension.WorldProvider"
                                    + planet
                                    + "SS")
                            .getConstructor()
                            .newInstance()));
            } catch (ReflectiveOperationException e) {
                stations.append('?');
            }
        }
        c.check(
            "Peltier distance: a player's space station has its planet's tier (Mars 2, Jupiter 3, Venus 4)",
            "234".contentEquals(stations),
            stations.toString());
        c.check(
            "Peltier formulas: Generator 1A at 1,000 less 5% a tier (MV 23, HV 87 at 200; EV 409 at 250, 1,638 at 1,000+); Array diff x slices x 10 x efficiency, coils 5% to 100%",
            PeltierHeat.generatorOutput(200, 2) == 23 && PeltierHeat.generatorOutput(-200, 3) == 87
                && PeltierHeat.generatorOutput(250, 4) == 409
                && PeltierHeat.generatorOutput(1500, 4) == 1638
                && PeltierHeat.arrayOutput(90, 4, 50) == 1800
                && Math.abs(PeltierHeat.warmUp(0, PeltierHeat.WARM_TICKS) - 0.95) < 0.001
                && PeltierHeat.warmUp(0, 20) < 0.01
                && PeltierHeat.warmUp(0.5, 20) > 0.5
                && PeltierHeat.warmUp(1, 20) == 1
                && PeltierHeat.arrayOutput(-60, 8, 75) == 3600
                && PeltierHeat.coilEfficiency(1) == 5
                && PeltierHeat.coilEfficiency(4) == 25
                && PeltierHeat.coilEfficiency(9) == 100
                && PeltierHeat.coilEfficiency(10) == 0,
            PeltierHeat.generatorOutput(200, 3) + " " + PeltierHeat.arrayOutput(90, 4, 50));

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
        EntityPlayer stranger = FakePlayerFactory.get(ow, new GameProfile(null, "[SkyPeltierOther]"));
        links(a, third, stranger, po, c);
        requests(a, (EntityPlayerMP) po, (EntityPlayerMP) stranger, c);
        if (Loader.isModLoaded("serverutilities")) Teams.test(a, third, po, stranger, c);
        a = reload(a, b, c);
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
        // the only maintenance hatch on the end cap, where the row for one more slice is looked for too
        nether.setBlock(ax + 1, y, az, SkyPeltier.housing, 0, 3);
        int cap = az + 3 + 4 * an.slices();
        for (int up : new int[] { 4, 5 }) {
            nether.setBlockToAir(ax - 2, y + up, cap);
            nether.setBlockToAir(ax + 2, y + up, cap);
            int spine = nether.getBlock(ax - 2, y + up, cap - 1) == SkyPeltier.housing ? ax - 2 : ax + 2;
            for (int sx : new int[] { ax - 2, ax + 2 })
                if (up == 4 || sx == spine) nether.setBlock(sx, y + up, cap, SkyPeltier.housing, 0, 3);
            place(nether, pn, ItemList.Hatch_Maintenance.get(1L), spine, y + up, cap);
            an.checkStructure(true, cn);
            c.check(
                "Peltier Array: a Maintenance Hatch on the end cap's spine counts once, row " + up,
                an.mMachine && an.mMaintenanceHatches.size() == 1 && an.slices() == 3,
                "formed " + an.mMachine + " hatches " + an.mMaintenanceHatches.size() + " slices " + an.slices());
            nether.setBlock(spine, y + up, cap, SkyPeltier.housing, 0, 3);
        }
        place(nether, pn, ItemList.Hatch_Maintenance.get(1L), ax + 1, y, az);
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
        long pair = MTEPeltierArray.pairOutput(ao, an);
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
        an.checkStructure(true, cn);
        int kept = junctionMeta(nether, ax, y, az);
        cn.disableWorking();
        for (int t = 0; t < 41; t++) tick(cn);
        c.check(
            "Peltier Array: checking the structure again leaves the glow alone, switching the array off puts it out",
            kept == hotMeta && junctionMeta(nether, ax, y, az) == 0 && an.warm() == 0,
            "warm " + an.warm() + " " + kept + " " + junctionMeta(nether, ax, y, az));
        c.check(
            "Peltier Housing and the Interface tell GT's multiblocks to check again when placed or broken",
            GregTechAPI.isMachineBlock(SkyPeltier.housing, 0)
                && GregTechAPI.isMachineBlock(SkyPeltier.junction, hotMeta),
            "");
        c.check(
            "Peltier Housing's casing texture slot (hatches on it) holds the housing's own texture",
            Textures.BlockIcons.getTextureIndex(Textures.BlockIcons.getCasingTextureForId(SkyPeltier.HOUSING_TEXTURE))
                == SkyPeltier.HOUSING_TEXTURE
                && Textures.BlockIcons.getCasingTextureForId(SkyPeltier.HOUSING_TEXTURE) != null,
            "id " + SkyPeltier.HOUSING_TEXTURE);
        PeltierLink.unregister(ao);
        PeltierLink.unregister(an);
    }

    /** Who may change a link, what a link may be called, and that links survive a save. */
    private static void links(MTEPeltierGenerator a, MTEPeltierGenerator third, EntityPlayer stranger,
        EntityPlayer owner, Check c) {
        c.check(
            "Peltier link: only the machine's owner may change it",
            PeltierLink.mayChange(a, owner) && !PeltierLink.mayChange(a, stranger),
            PeltierLink.mayChange(a, owner) + " " + PeltierLink.mayChange(a, stranger));

        PeltierLink.create(a, "selftest");
        PeltierLink.create(a, "Selftest");
        int both = 0;
        for (String[] f : PeltierLink.links(a)) if (f[0].equalsIgnoreCase("selftest")) both++;
        PeltierLink.setLink(a, "selftest");
        PeltierLink.setLink(third, "Selftest");
        boolean apart = PeltierLink.other(a).state == PeltierLink.State.ALONE;
        third.base()
            .setOwnerUuid(stranger.getUniqueID());
        PeltierLink.setLink(third, "selftest");
        boolean foreign = PeltierLink.other(a).state == PeltierLink.State.ALONE;
        PeltierLink.setLink(third, "");
        PeltierLink.delete(third, "selftest");
        third.base()
            .setOwnerUuid(owner.getUniqueID());
        c.check(
            "Peltier link: names differing only in case are two links, and another player's link of the same name is not joined",
            both == 2 && apart && foreign,
            both + " " + apart + " " + foreign);

        PeltierNet.apply(a, PeltierNet.Action.SELECT, "selftest none");
        boolean unknown = a.link().name.equals("selftest") && !PeltierLink.exists(a, "selftest none");
        String clean = PeltierNet.cleanName(" \u00a7ca\nb                                        c");
        c.check(
            "Peltier link screen: joining a link that isn't there does nothing; names are cut to size with no control characters",
            unknown && clean.equals("cab"),
            unknown + " '" + clean + "'");

        PeltierLink.Registry saved = new PeltierLink.Registry("selftest"),
            loaded = new PeltierLink.Registry("selftest");
        saved.create("0|x", "empty");
        saved.place("0|x", "used", new int[] { -1, 5, 6, 7 });
        saved.place("0|x", "used", new int[] { -1, 5, 6, 7 });
        saved.place("0|x", "used", new int[] { 0, 1, 2, 3 });
        NBTTagCompound tag = new NBTTagCompound();
        saved.writeToNBT(tag);
        loaded.readFromNBT(tag);
        c.check(
            "Peltier links are saved and loaded, empty ones too",
            loaded.links("0|x")
                .size() == 2
                && loaded.ends("0|x", "used")
                    .size() == 2
                && Arrays.equals(
                    loaded.ends("0|x", "used")
                        .get(0),
                    new int[] { -1, 5, 6, 7 }),
            tag.toString());

        PeltierLink.setLink(a, "");
        boolean gone = PeltierLink.delete(a, "selftest") && PeltierLink.delete(a, "Selftest");
        c.check("Peltier link: a link with no machine on it can be deleted", gone, "");
    }

    /**
     * The link screen's requests as the server handles them: from a stranger, the owner, an operator and too far off.
     */
    private static void requests(MTEPeltierGenerator a, EntityPlayerMP owner, EntityPlayerMP stranger, Check c) {
        MinecraftServer server = MinecraftServer.getServer();
        WorldServer w = (WorldServer) a.base()
            .getWorld();
        PeltierLink.create(a, "selftest one");
        PeltierLink.create(a, "selftest two");
        PeltierLink.setLink(a, "selftest one");

        boolean seen = ask(a, stranger, PeltierNet.Action.SELECT, "selftest two", 1);
        ask(a, stranger, PeltierNet.Action.CREATE, "selftest three", 1);
        ask(a, stranger, PeltierNet.Action.DELETE, "selftest two", 1);
        ask(a, stranger, PeltierNet.Action.CLEAR, "", 1);
        boolean refused = a.link().name.equals("selftest one") && PeltierLink.exists(a, "selftest two")
            && !PeltierLink.exists(a, "selftest three");
        c.check(
            "Peltier link screen: another player may look, but can't join, add, remove or leave",
            seen && refused,
            seen + " " + refused + " '" + a.link().name + "'");

        boolean far = !ask(a, owner, PeltierNet.Action.SELECT, "selftest two", 9)
            && a.link().name.equals("selftest one");
        boolean near = ask(a, owner, PeltierNet.Action.SELECT, "selftest two", 1)
            && a.link().name.equals("selftest two");
        c.check(
            "Peltier link screen: the owner can change the link, but not from 9 blocks away",
            far && near,
            far + " " + near);

        // a real player, not a fake one: fake players are never operators
        GameProfile profile = new GameProfile(
            UUID.nameUUIDFromBytes("SkyPeltierOp".getBytes(StandardCharsets.UTF_8)),
            "[SkyPeltierOp]");
        EntityPlayerMP op = new EntityPlayerMP(server, w, profile, new ItemInWorldManager(w));
        ask(a, op, PeltierNet.Action.SELECT, "selftest one", 1);
        boolean before = a.link().name.equals("selftest two");
        UserListOps ops = server.getConfigurationManager()
            .func_152603_m();
        ops.func_152687_a(new UserListOpsEntry(profile, 2));
        boolean after;
        try {
            ask(a, op, PeltierNet.Action.SELECT, "selftest one", 1);
            after = a.link().name.equals("selftest one");
        } finally {
            ops.func_152684_c(profile);
        }
        c.check(
            "Peltier link screen: a player who doesn't own the machine can change its link only as an operator",
            before && after,
            before + " " + after);
        PeltierLink.setLink(a, "");
        PeltierLink.delete(a, "selftest one");
        PeltierLink.delete(a, "selftest two");
    }

    /** One request from a player standing {@code away} blocks east of the end; true if the server lets them see it. */
    private static boolean ask(MTEPeltierGenerator a, EntityPlayerMP p, int op, String name, int away) {
        IGregTechTileEntity t = a.base();
        p.setPosition(t.getXCoord() + 0.5 + away, t.getYCoord() + 0.5, t.getZCoord() + 0.5);
        return PeltierNet.handle(new PeltierNet.Action(t.getXCoord(), t.getYCoord(), t.getZCoord(), op, name), p) == a;
    }

    /**
     * Saves a half-warm running generator and loads it as a chunk does, its other end loading later. Returns the loaded
     * one, which stands in the old one's place.
     */
    private static MTEPeltierGenerator reload(MTEPeltierGenerator a, MTEPeltierGenerator b, Check c) {
        String name = "selftest reload";
        PeltierLink.create(a, name);
        PeltierLink.setLink(a, name);
        PeltierLink.setLink(b, name);
        for (int t = 0; t < 21; t++) tick(a.base());
        a.warmForTest(0.5);
        boolean ran = a.state() == PeltierLink.State.OK && a.share() > 0;
        long full = a.share(), stored = a.base()
            .getStoredEU();

        TileEntity old = (TileEntity) a.base();
        WorldServer w = (WorldServer) old.getWorldObj();
        NBTTagCompound tag = new NBTTagCompound();
        old.writeToNBT(tag);
        // unloading a chunk drops its machines without breaking them, so the link stays filed
        w.getChunkFromBlockCoords(old.xCoord, old.zCoord).chunkTileEntityMap.values()
            .remove(old);
        w.func_147457_a(old);
        w.setTileEntity(old.xCoord, old.yCoord, old.zCoord, TileEntity.createAndLoadEntity(tag));
        IGregTechTileEntity base = (IGregTechTileEntity) w.getTileEntity(old.xCoord, old.yCoord, old.zCoord);
        MTEPeltierGenerator loaded = (MTEPeltierGenerator) base.getMetaTileEntity();

        // the other end is in a chunk that isn't loaded yet
        PeltierLink.Registry links = PeltierLink.Registry.get();
        String group = loaded.kind() + "|" + base.getOwnerUuid();
        int[] away = { w.provider.dimensionId, old.xCoord + 1000000, old.yCoord, old.zCoord };
        PeltierLink.unregister(b);
        links.place(group, name, away);
        for (int t = 0; t < 21; t++) tick(base);
        PeltierLink.State waiting = loaded.state();
        long idle = base.getStoredEU();
        links.place("", "", away);
        PeltierLink.register(b);

        // from the tick the pair is found again, it makes what it would have made without the reload
        double warm = 0.5;
        long expected = stored;
        int ticks = 0;
        for (int t = 0; t < 40; t++) {
            tick(base);
            if (loaded.share() == 0) continue;
            warm = PeltierHeat.warmUp(warm, 1);
            expected += Math.round(full * warm);
            ticks++;
        }
        c.check(
            "Peltier Generator: saved and loaded half warm, it waits for its other end to load, then goes on from half power",
            ran && loaded != a
                && waiting == PeltierLink.State.UNLOADED
                && idle == stored
                && ticks >= 20
                && loaded.share() == full
                && base.getStoredEU() == expected,
            "ran=" + ran
                + " waiting="
                + waiting
                + " share="
                + full
                + "/"
                + loaded.share()
                + " ticks="
                + ticks
                + " stored "
                + stored
                + "->"
                + idle
                + "->"
                + base.getStoredEU()
                + " expected "
                + expected);
        PeltierLink.setLink(loaded, "");
        PeltierLink.setLink(b, "");
        PeltierLink.delete(loaded, name);
        return loaded;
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
        ChannelDataAccessor.setChannelData(trigger, GTStructureChannels.STRUCTURE_LENGTH.get(), slices);
        ChannelDataAccessor.setChannelData(trigger, GTStructureChannels.SOLENOID.get(), 3); // EV solenoids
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

    /** Two players in one ServerUtilities team, then no longer. */
    private static final class Teams {

        static void test(MTEPeltierGenerator a, MTEPeltierGenerator third, EntityPlayer owner, EntityPlayer mate,
            Check c) {
            Universe u = Universe.get();
            ForgePlayer one = new ForgePlayer(u, owner.getUniqueID(), "SkyPeltierOne"),
                two = new ForgePlayer(u, mate.getUniqueID(), "SkyPeltierTwo");
            ForgePlayer hadOne = u.players.put(one.getId(), one), hadTwo = u.players.put(two.getId(), two);
            ForgeTeam team = new ForgeTeam(u, u.generateTeamUID((short) 0), "skypeltier", TeamType.PLAYER);
            String shared = "selftest team";
            third.base()
                .setOwnerUuid(mate.getUniqueID());
            try {
                PeltierLink.create(a, shared);
                PeltierLink.setLink(a, shared);
                boolean before = !PeltierLink.mayChange(a, mate) && !PeltierLink.exists(third, shared);
                team.owner = one;
                one.team = team;
                two.team = team;
                boolean may = PeltierLink.mayChange(a, mate) && PeltierLink.exists(third, shared);
                PeltierLink.setLink(third, shared);
                boolean paired = PeltierLink.other(a).state != PeltierLink.State.ALONE
                    && PeltierLink.other(third).state != PeltierLink.State.ALONE;
                boolean kept = !PeltierLink.delete(third, shared);
                two.team = u.getTeam("");
                boolean left = !PeltierLink.mayChange(a, mate) && PeltierLink.other(a).state == PeltierLink.State.ALONE;
                boolean spaced = PeltierLink.tooClose(a) && PeltierLink.tooClose(third);
                c.check(
                    "Peltier link: a ServerUtilities team shares its links and its machines pair; leaving the team ends that",
                    before && may && paired && kept && left,
                    before + " " + may + " " + paired + " " + kept + " " + left);
                c.check("Peltier spacing: another player's machine counts too", spaced, "");
            } finally {
                PeltierLink.setLink(a, "");
                PeltierLink.setLink(third, "");
                PeltierLink.delete(third, shared);
                PeltierLink.delete(a, shared);
                third.base()
                    .setOwnerUuid(owner.getUniqueID());
                if (hadOne == null) u.players.remove(one.getId());
                else u.players.put(one.getId(), hadOne);
                if (hadTwo == null) u.players.remove(two.getId());
                else u.players.put(two.getId(), hadTwo);
            }
        }
    }

    private static void tick(IGregTechTileEntity... tes) {
        for (IGregTechTileEntity te : tes) ((TileEntity) te).updateEntity();
    }
}
