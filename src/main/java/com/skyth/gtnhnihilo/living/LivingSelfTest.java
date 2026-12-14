package com.skyth.gtnhnihilo.living;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.world.WorldServer;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.common.util.ForgeDirection;

import gregtech.api.enums.Materials;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.implementations.MTEBasicMachine;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTUtility;

/** Headless checks for the living-world machines, called from SelfTest. */
public final class LivingSelfTest {

    @FunctionalInterface
    public interface Check {

        void check(String name, boolean ok, String detail);
    }

    private LivingSelfTest() {}

    static void run(WorldServer w, EntityPlayer p, int x, int y, int z, Check c) {
        c.check(
            "living: MTEs registered",
            SkyLiving.biomeChanger != null && SkyLiving.genesisChamber != null
                && SkyLiving.biomeChanger.getItemDamage() == SkyLiving.ID_BIOME_CHANGER
                && SkyLiving.genesisChamber.getItemDamage() == SkyLiving.ID_GENESIS,
            "");
        c.check("living: Assembler builds the Genesis Chamber", assembles(SkyLiving.genesisChamber), "");
        boolean noMachine = true;
        for (int t = 1; t <= 5; t++)
            noMachine &= SkyLiving.BIOME_CHANGERS[t] != null && !assembles(SkyLiving.BIOME_CHANGERS[t]);
        c.check(
            "living: the Biome Shrine replaces the Biome Changer (shrine registered, no machine recipes)",
            SkyLiving.shrine != null && noMachine,
            "shrine=" + SkyLiving.shrine);
        if (SkyLiving.shrine != null) shrineWater(w, x + 400, y + 20, z + 400, c);
        if (cpw.mods.fml.common.Loader.isModLoaded("TConstruct")) deadBushDrying(c);
        if (SkyLiving.shrine != null && p instanceof net.minecraft.entity.player.EntityPlayerMP mp)
            shrineHand(w, mp, x + 420, y + 20, z + 400, c);
        if (SkyLiving.shrine != null && p instanceof net.minecraft.entity.player.EntityPlayerMP mp2)
            shrineProjector(w, mp2, x + 440, y + 20, z + 400, c);
        int made = 0;
        for (int i = 0; i < ItemBiomeCatalyst.NAMES.length; i++) if (!ItemBiomeCatalyst.retired(i)) made++;
        java.util.Set<Integer> types = new java.util.HashSet<>();
        int desertRecipes = 0;
        for (GTRecipe r : RecipeMaps.mixerRecipes.getAllRecipes()) if (r.mOutputs != null && r.mOutputs.length > 0
            && r.mOutputs[0] != null
            && r.mOutputs[0].getItem() == SkyLiving.biomeCatalyst) {
                int t = r.mOutputs[0].getItemDamage();
                types.add(t);
                if (t == ItemBiomeCatalyst.DESERT) desertRecipes++;
            }
        // the Mixer takes 500 L of each oil for the desert catalyst
        int desertOils = 0;
        for (gregtech.api.enums.Materials oil : SkyLiving.DESERT_OILS) {
            GTRecipe r = RecipeMaps.mixerRecipes.findRecipeQuery()
                .items(
                    new ItemStack(net.minecraft.init.Blocks.sand, 64),
                    new ItemStack(net.minecraft.init.Blocks.sandstone, 64),
                    new ItemStack(net.minecraft.init.Blocks.cactus, 64),
                    new ItemStack(net.minecraft.init.Blocks.deadbush, 64),
                    new ItemStack(com.skyth.gtnhnihilo.content.SkyContent.reclamationBoneMeal, 64),
                    gregtech.api.util.GTOreDictUnificator
                        .get(gregtech.api.enums.OrePrefixes.dust, gregtech.api.enums.Materials.InfusedFire, 64),
                    gregtech.api.util.GTOreDictUnificator
                        .get(gregtech.api.enums.OrePrefixes.dust, gregtech.api.enums.Materials.InfusedEarth, 64))
                .fluids(oil.getFluid(1000))
                .voltage(gregtech.api.enums.GTValues.V[2])
                .find();
            if (r != null && r.mOutputs[0].getItem() == SkyLiving.biomeCatalyst
                && r.mOutputs[0].getItemDamage() == ItemBiomeCatalyst.DESERT) desertOils++;
        }
        c.check("living: every biome catalyst has a Mixer recipe", types.size() == made, "types=" + types.size());
        c.check(
            "living: the desert catalyst is one Mixer recipe that takes 500 L of any of 5 oils",
            desertOils == 5 && desertRecipes == 1,
            "oils=" + desertOils + " recipes=" + desertRecipes);
        c.check(
            "living: Biome Shrine NEI page per catalyst",
            SkyLiving.BIOME_CHANGER.getAllRecipes()
                .size() == made,
            "n=" + SkyLiving.BIOME_CHANGER.getAllRecipes()
                .size());

        StringBuilder eggs = new StringBuilder();
        boolean eggsOk = SkyLiving.EGGS.size() == 10;
        for (var e : SkyLiving.EGGS.entrySet()) {
            eggs.append(e.getKey())
                .append('=')
                .append(
                    e.getValue()
                        .getDisplayName())
                .append(' ');
            if (e.getValue()
                .getItem() == null) eggsOk = false;
        }
        c.check("living: Genesis Chamber egg recipes", eggsOk, eggs.toString());

        biomeChangerRun(w, p, x, y, z, c);
        genesisRun(w, p, x + 3, y, z, c);
        eggSpawns(w, p, x + 6, y, z, "ender_eye", "chylex.hee.entity.boss.EntityMiniBossEnderEye", c);
        eggSpawns(w, p, x + 9, y, z, "fire_fiend", "chylex.hee.entity.boss.EntityMiniBossFireFiend", c);
    }

    /** The Genesis Chamber's egg really hatches the mob it names (HEE eggs are HEE's own spawn egg item). */
    private static void eggSpawns(WorldServer w, EntityPlayer p, int x, int y, int z, String key, String cls, Check c) {
        ItemStack egg = SkyLiving.EGGS.get(key);
        Class<?> type;
        try {
            type = Class.forName(cls);
        } catch (Throwable t) {
            c.check("living: " + key + " egg hatches", false, "no class " + cls);
            return;
        }
        if (egg == null) {
            c.check("living: " + key + " egg hatches", false, "no egg recipe");
            return;
        }
        w.setBlock(x, y, z, net.minecraft.init.Blocks.stone);
        egg.getItem()
            .onItemUse(egg.copy(), p, w, x, y, z, 1, 0.5f, 1f, 0.5f);
        net.minecraft.util.AxisAlignedBB box = net.minecraft.util.AxisAlignedBB
            .getBoundingBox(x - 4, y - 2, z - 4, x + 5, y + 8, z + 5);
        java.util.List<?> found = w.getEntitiesWithinAABB(type, box);
        c.check("living: " + key + " egg hatches its mini-boss", !found.isEmpty(), found.size() + " spawned");
        for (Object e : found) ((net.minecraft.entity.Entity) e).setDead();
        w.setBlockToAir(x, y, z);
    }

    private static boolean assembles(ItemStack out) {
        for (GTRecipe r : RecipeMaps.assemblerRecipes.getAllRecipes())
            if (r.mOutputs != null && r.mOutputs.length > 0 && GTUtility.areStacksEqual(r.mOutputs[0], out))
                return true;
        return false;
    }

    private static IGregTechTileEntity place(WorldServer w, EntityPlayer p, ItemStack stack, int x, int y, int z) {
        ((ItemBlock) stack.getItem()).placeBlockAt(stack.copy(), p, w, x, y, z, 1, 0.5f, 0.5f, 0.5f, 0);
        IGregTechTileEntity te = (IGregTechTileEntity) w.getTileEntity(x, y, z);
        te.setFrontFacing(ForgeDirection.NORTH);
        return te;
    }

    private static void tick(IGregTechTileEntity te, int ticks, long eu) {
        for (int t = 0; t < ticks; t++) {
            te.increaseStoredEnergyUnits(eu, true);
            ((net.minecraft.tileentity.TileEntity) te).updateEntity();
        }
    }

    private static void biomeChangerRun(WorldServer w, EntityPlayer p, int x, int y, int z, Check c) {
        // the shrine sits in the middle of a chunk so a 3x3 ritual's rings stay inside it
        int sx = (x & ~15) + 8, sz = (z & ~15) + 8;
        int cx = sx >> 4, cz = sz >> 4;
        BiomeGenBase before = w.getBiomeGenForCoords(sx, sz);
        int type = before == BiomeGenBase.forest ? ItemBiomeCatalyst.JUNGLE : ItemBiomeCatalyst.FOREST;
        BiomeGenBase target = ItemBiomeCatalyst.biome(new ItemStack(SkyLiving.biomeCatalyst, 1, type));

        // one chunk: 5x5 ring of oak logs and leaves
        TileBiomeShrine t = shrineAt(w, sx, y, sz);
        t.insert(new ItemStack(SkyLiving.biomeCatalyst, BiomeShrine.CATALYSTS[0], type));
        boolean refused = !t.start(null); // no ring yet
        buildRing(w, sx, y, sz, 1, type);
        boolean started = t.start(null);
        runRitual(t);
        // let the blocks the lightning threw fly: they vanish in the air and never land
        net.minecraft.util.AxisAlignedBB sky = net.minecraft.util.AxisAlignedBB
            .getBoundingBox(sx - 8, y - 4, sz - 8, sx + 9, y + 80, sz + 9);
        int thrown = w.getEntitiesWithinAABB(net.minecraft.entity.item.EntityFallingBlock.class, sky)
            .size();
        java.util.List<ThrownBlock> flying = new java.util.ArrayList<>();
        for (Object o : w.getEntitiesWithinAABB(ThrownBlock.class, sky)) flying.add((ThrownBlock) o);
        double highest = 0;
        for (int k = 0; k < 220; k++) {
            for (ThrownBlock e : flying) if (!e.isDead) {
                e.onUpdate();
                highest = Math.max(highest, e.posY);
            }
            t.updateEntity();
        }
        int left = 0;
        for (ThrownBlock e : flying) if (!e.isDead) left++;
        left += highest > 250 ? 0 : 100; // they have to get out of sight
        boolean painted = MTEBiomeChanger.chunkIs(w, cx, cz, target);
        boolean ringGone = true;
        StringBuilder stayed = new StringBuilder();
        for (int[] q : BiomeShrine.ringPositions(sx, y, sz, 1)) if (!w.isAirBlock(q[0], q[1], q[2])) {
            ringGone = false;
            stayed.append(' ')
                .append(q[0] - sx)
                .append(',')
                .append(q[2] - sz)
                .append('=')
                .append(
                    w.getBlock(q[0], q[1], q[2])
                        .getLocalizedName());
        }
        c.check(
            "living: ritual throws the struck ring blocks up out of sight and they never land",
            thrown == 8 && left == 0 && ringGone,
            "thrown=" + thrown + " left=" + left + " still there:" + stayed);
        c.check(
            "living: Biome Shrine ritual turns its chunk, using the catalyst and the ring",
            refused && started && painted && ringGone && t.catalysts == null,
            "refused without ring=" + refused
                + " started="
                + started
                + " biome="
                + w.getBiomeGenForCoords(sx, sz).biomeName
                + " ring gone="
                + ringGone
                + " left="
                + t.count());

        // ring rule: half of each block in any order; player-placed leaves (no-decay bit) count
        {
            java.util.List<int[]> qs = BiomeShrine.ringPositions(sx, y, sz, 1);
            BiomeShrine.Kind[] k = BiomeShrine.ring(type);
            java.util.Random rnd = new java.util.Random(3);
            java.util.List<Boolean> mix = new java.util.ArrayList<>();
            for (int i = 0; i < qs.size(); i++) mix.add(i < qs.size() / 2);
            java.util.Collections.shuffle(mix, rnd);
            for (int i = 0; i < qs.size(); i++) {
                int[] q = qs.get(i);
                w.setBlock(q[0], q[1] - 1, q[2], net.minecraft.init.Blocks.stone);
                BiomeShrine.Kind kind = k[mix.get(i) ? 0 : 1];
                w.setBlock(q[0], q[1], q[2], kind.block, Math.max(0, kind.meta) | 4, 2);
            }
            boolean mixed = BiomeShrine.ringComplete(w, sx, y, sz, 1, type);
            // one block swapped: 9 of one kind, 7 of the other
            int[] q = qs.get(mix.indexOf(false));
            w.setBlock(q[0], q[1], q[2], k[0].block, Math.max(0, k[0].meta), 2);
            boolean uneven = BiomeShrine.ringComplete(w, sx, y, sz, 1, type);
            for (int[] r : qs) w.setBlockToAir(r[0], r[1], r[2]);
            c.check(
                "living: Biome Shrine ring is half of each block in any order (no-decay leaves count), 9/7 is refused",
                mixed && !uneven
                    && BiomeShrine.perKind(1) == 8
                    && BiomeShrine.perKind(2) == 12
                    && BiomeShrine.perKind(3) == 16,
                "shuffled 8/8=" + mixed + " 9/7=" + uneven);
        }

        // 3x3: 112 catalysts, three rings, nine chunks
        for (int i = -1; i <= 1; i++)
            for (int j = -1; j <= 1; j++) MTEBiomeChanger.setChunkBiome(w, cx + i, cz + j, before);
        t.insert(new ItemStack(SkyLiving.biomeCatalyst, 112, type));
        for (int r = 1; r <= 3; r++) buildRing(w, sx, y, sz, r, type);
        int size = BiomeShrine.size(w, sx, y, sz, type, t.count());
        t.start(null);
        runRitual(t);
        int turned = 0;
        for (int i = -1; i <= 1; i++)
            for (int j = -1; j <= 1; j++) if (MTEBiomeChanger.chunkIs(w, cx + i, cz + j, target)) turned++;
        c.check(
            "living: Biome Shrine with 112 catalysts and 3 rings turns 3x3 chunks",
            size == 2 && turned == 9 && t.count() == 0,
            "size=" + size + " chunks=" + turned + " left=" + t.count());

        // 2x2: 48 catalysts and two rings, a 49th catalyst stays
        for (int i = -1; i <= 1; i++)
            for (int j = -1; j <= 1; j++) MTEBiomeChanger.setChunkBiome(w, cx + i, cz + j, before);
        t.insert(new ItemStack(SkyLiving.biomeCatalyst, 49, type));
        for (int r = 1; r <= 2; r++) buildRing(w, sx, y, sz, r, type);
        size = BiomeShrine.size(w, sx, y, sz, type, t.count());
        t.start(null);
        runRitual(t);
        turned = 0;
        for (int[] ch : BiomeShrine.chunks(sx, sz, 1)) if (MTEBiomeChanger.chunkIs(w, ch[0], ch[1], target)) turned++;
        c.check(
            "living: Biome Shrine with 48 catalysts and 2 rings turns 2x2 chunks",
            size == 1 && turned == 4 && t.count() == 1,
            "size=" + size + " chunks=" + turned + " left=" + t.count());
        t.takeAll();
        for (int i = -1; i <= 1; i++)
            for (int j = -1; j <= 1; j++) MTEBiomeChanger.setChunkBiome(w, cx + i, cz + j, before);

        // a ring block mined during the charge stops the ritual: no biome change, catalysts all back, ring kept
        t.insert(new ItemStack(SkyLiving.biomeCatalyst, 8, type));
        buildRing(w, sx, y, sz, 1, type);
        boolean began = t.start(null);
        int[] gone = BiomeShrine.ringPositions(sx, y, sz, 1)
            .get(0);
        w.setBlockToAir(gone[0], gone[1], gone[2]);
        runRitual(t);
        int kept = 0;
        for (int[] q : BiomeShrine.ringPositions(sx, y, sz, 1)) if (!w.isAirBlock(q[0], q[1], q[2])) kept++;
        boolean unchanged = !MTEBiomeChanger.chunkIs(w, cx, cz, target);
        c.check(
            "living: a ring block mined mid-ritual stops it, biome unchanged, catalysts kept",
            began && !t.busy() && unchanged && t.count() == 8 && kept == 15,
            "began=" + began
                + " busy="
                + t.busy()
                + " unchanged="
                + unchanged
                + " left="
                + t.count()
                + " ring="
                + kept);

        // the same, mined after the first blocks went: the spent catalysts come back
        buildRing(w, sx, y, sz, 1, type);
        t.start(null);
        for (int i = 0; i < TileBiomeShrine.CHARGE_TICKS + TileBiomeShrine.TICKS_PER_BLOCK * 4; i++) t.updateEntity();
        int[] last = BiomeShrine.ringPositions(sx, y, sz, 1)
            .get(15);
        w.setBlockToAir(last[0], last[1], last[2]);
        runRitual(t);
        c.check(
            "living: a ring block mined during the strikes stops it and gives the spent catalysts back",
            !t.busy() && !MTEBiomeChanger.chunkIs(w, cx, cz, target) && t.count() == 8,
            "busy=" + t.busy() + " left=" + t.count());
        t.takeAll();
        for (int[] q : BiomeShrine.ringPositions(sx, y, sz, 1)) w.setBlockToAir(q[0], q[1], q[2]);

        // every catalyst's biome sticks, Ocean (biome id 0) included, and every type has a ring
        StringBuilder bad = new StringBuilder();
        for (int k = 0; k < ItemBiomeCatalyst.NAMES.length; k++) {
            if (ItemBiomeCatalyst.retired(k)) continue;
            BiomeGenBase want = ItemBiomeCatalyst.biome(new ItemStack(SkyLiving.biomeCatalyst, 1, k));
            MTEBiomeChanger.setChunkBiome(w, cx, cz, want);
            BiomeGenBase got = w.getBiomeGenForCoords(sx, sz);
            if (got != want || BiomeShrine.ring(k) == null) bad.append(ItemBiomeCatalyst.NAMES[k])
                .append(' ');
        }
        c.check("living: every catalyst's biome sticks and has a ring", bad.length() == 0, bad.toString());
        MTEBiomeChanger.setChunkBiome(w, cx, cz, before);
        w.setBlockToAir(sx, y, sz);
    }

    private static TileBiomeShrine shrineAt(WorldServer w, int x, int y, int z) {
        w.setBlock(x, y - 1, z, net.minecraft.init.Blocks.stone);
        w.setBlock(x, y, z, SkyLiving.shrine);
        return (TileBiomeShrine) w.getTileEntity(x, y, z);
    }

    /** Builds a ring alternating the biome's two blocks (half of each), on a stone floor. */
    private static void buildRing(WorldServer w, int x, int y, int z, int n, int type) {
        BiomeShrine.Kind[] k = BiomeShrine.ring(type);
        int i = 0;
        for (int[] q : BiomeShrine.ringPositions(x, y, z, n)) {
            w.setBlock(q[0], q[1] - 1, q[2], net.minecraft.init.Blocks.stone);
            BiomeShrine.Kind kind = k[i++ % 2];
            w.setBlock(q[0], q[1], q[2], kind.block, Math.max(0, kind.meta), 2);
        }
    }

    /** A projector set to 2 rings builds both from an inventory, half of each block, then reports done. */
    private static void shrineProjector(WorldServer w, net.minecraft.entity.player.EntityPlayerMP p, int x, int y,
        int z, Check c) {
        for (int dx = -5; dx <= 5; dx++) for (int dz = -5; dz <= 5; dz++) {
            w.setBlock(x + dx, y - 1, z + dz, net.minecraft.init.Blocks.stone);
            w.setBlockToAir(x + dx, y, z + dz);
        }
        w.setBlock(x, y, z, SkyLiving.shrine);
        TileBiomeShrine t = (TileBiomeShrine) w.getTileEntity(x, y, z);
        int type = ItemBiomeCatalyst.MESA;
        t.insert(new ItemStack(SkyLiving.biomeCatalyst, 2, type)); // the projector adds the other 46
        BiomeShrine.Kind[] k = BiomeShrine.ring(type);
        net.minecraft.inventory.InventoryBasic inv = new net.minecraft.inventory.InventoryBasic("test", false, 4);
        inv.setInventorySlotContents(2, new ItemStack(SkyLiving.biomeCatalyst, 60, type));
        for (int i = 0; i < 2; i++) {
            ItemStack s = k[i].display();
            s.stackSize = 64;
            inv.setInventorySlotContents(i, s);
        }
        ItemStack projector = new ItemStack(net.minecraft.init.Items.stick);
        com.gtnewhorizon.structurelib.alignment.constructable.ChannelDataAccessor
            .setChannelData(projector, ShrineBuilder.CHANNEL, 2);
        com.gtnewhorizon.structurelib.structure.ISurvivalBuildEnvironment env = com.gtnewhorizon.structurelib.structure.ISurvivalBuildEnvironment
            .create(com.gtnewhorizon.structurelib.structure.IItemSource.fromInventory(inv), p);
        // the message for a wrong 5x5 ring counts what is off: 13 of one, 2 of the other, 1 empty
        java.util.List<int[]> r1 = BiomeShrine.ringPositions(x, y, z, 1);
        for (int i = 0; i < r1.size(); i++) {
            int[] q = r1.get(i);
            if (i == 15) continue;
            BiomeShrine.Kind kk = k[i < 13 ? 0 : 1];
            w.setBlock(q[0], q[1], q[2], kk.block, Math.max(0, kk.meta), 2);
        }
        String report = BiomeShrine.ringReport(w, x, y, z, 1, type)
            .getUnformattedText();
        c.check(
            "living: an unfinished ring's message says how many are too many, missing and in the way",
            report.contains("5 too many") && report.contains("6 more") && report.contains("1 spot"),
            report);
        for (int[] q : r1) w.setBlockToAir(q[0], q[1], q[2]);
        int placed = t.survivalConstruct(projector, 1000, env);
        int again = t.survivalConstruct(projector, 1000, env);
        int size = BiomeShrine.size(w, x, y, z, type, t.count());
        int left0 = inv.getStackInSlot(0) == null ? 0 : inv.getStackInSlot(0).stackSize;
        int left1 = inv.getStackInSlot(1) == null ? 0 : inv.getStackInSlot(1).stackSize;
        int catalystsLeft = inv.getStackInSlot(2) == null ? 0 : inv.getStackInSlot(2).stackSize;
        int onShrine = t.count();
        for (int dx = -5; dx <= 5; dx++) for (int dz = -5; dz <= 5; dz++) {
            w.setBlockToAir(x + dx, y, z + dz);
            w.setBlockToAir(x + dx, y - 1, z + dz);
        }
        c.check(
            "living: Hologram Projector with 2 rings tops the shrine up to 48 catalysts and builds both rings from the inventory",
            placed == 40 + 46 && again == -1
                && size == 1
                && left0 == 44
                && left1 == 44
                && onShrine == 48
                && catalystsLeft == 14,
            "placed=" + placed
                + " again="
                + again
                + " size="
                + size
                + " left="
                + left0
                + "/"
                + left1
                + " shrine="
                + onShrine
                + " catalysts left="
                + catalystsLeft);

        // creative build of a Cold Taiga ring: spruce leaves that don't decay
        w.setBlock(x, y - 1, z, net.minecraft.init.Blocks.stone);
        w.setBlock(x, y, z, SkyLiving.shrine);
        TileBiomeShrine t2 = (TileBiomeShrine) w.getTileEntity(x, y, z);
        // empty shrine: the projector's channels (C in the NEI preview) say 3 rings of Cold Taiga
        ItemStack cold = new ItemStack(net.minecraft.init.Items.stick);
        com.gtnewhorizon.structurelib.alignment.constructable.ChannelDataAccessor
            .setChannelData(cold, ShrineBuilder.CHANNEL, 3);
        com.gtnewhorizon.structurelib.alignment.constructable.ChannelDataAccessor
            .setChannelData(cold, ShrineBuilder.BIOME, ItemBiomeCatalyst.COLD_TAIGA + 1);
        t2.construct(cold, false);
        int coldCatalysts = t2.count();
        int coldSize = BiomeShrine.size(w, x, y, z, ItemBiomeCatalyst.COLD_TAIGA, coldCatalysts);
        int leaves = 0, decaying = 0;
        for (int[] q : BiomeShrine.ringPositions(x, y, z, 1))
            if (w.getBlock(q[0], q[1], q[2]) == net.minecraft.init.Blocks.leaves) {
                int m = w.getBlockMetadata(q[0], q[1], q[2]);
                if ((m & 3) == 1) leaves++;
                if ((m & 4) == 0) decaying++;
            }
        boolean complete = BiomeShrine.ringComplete(w, x, y, z, 1, ItemBiomeCatalyst.COLD_TAIGA);
        // symmetrical: every position holds the same block as its mirror images
        boolean symmetric = true;
        for (int[] q : BiomeShrine.ringPositions(x, y, z, 1)) {
            int dx = q[0] - x, dz = q[2] - z;
            net.minecraft.block.Block here = w.getBlock(q[0], q[1], q[2]);
            symmetric &= here == w.getBlock(x - dx, y, z + dz) && here == w.getBlock(x + dx, y, z - dz)
                && here == w.getBlock(x + dz, y, z + dx);
        }
        complete &= symmetric;
        for (int n = 1; n <= 3; n++)
            for (int[] q : BiomeShrine.ringPositions(x, y, z, n)) w.setBlockToAir(q[0], q[1], q[2]);
        w.setBlockToAir(x, y, z);
        w.setBlockToAir(x, y - 1, z);
        c.check(
            "living: a projector set to 3 rings of Cold Taiga fills an empty shrine with 112 catalysts and builds 3 symmetrical rings, leaves that don't decay",
            complete && leaves == 8 && decaying == 0 && coldCatalysts == 112 && coldSize == 2,
            "complete=" + complete
                + " spruce="
                + leaves
                + " decaying="
                + decaying
                + " catalysts="
                + coldCatalysts
                + " size="
                + coldSize);
    }

    /** Catalysts clicked onto the shrine leave the hand; breaking the shrine gives back only those. */
    private static void shrineHand(WorldServer w, net.minecraft.entity.player.EntityPlayerMP p, int x, int y, int z,
        Check c) {
        w.setBlock(x, y - 1, z, net.minecraft.init.Blocks.stone);
        w.setBlock(x, y, z, SkyLiving.shrine);
        int slot = p.inventory.currentItem;
        p.inventory.setInventorySlotContents(slot, new ItemStack(SkyLiving.biomeCatalyst, 49, ItemBiomeCatalyst.MESA));
        for (int k = 0; k < 1; k++)
            p.theItemInWorldManager.activateBlockOrUseItem(p, w, p.getHeldItem(), x, y, z, 1, 0.5F, 1F, 0.5F);
        ItemStack held = p.inventory.getStackInSlot(slot);
        int inHand = held == null ? 0 : held.stackSize;
        TileBiomeShrine t = (TileBiomeShrine) w.getTileEntity(x, y, z);
        int onShrine = t == null ? -1 : t.count();
        w.func_147480_a(x, y, z, true); // break it, with drops
        int dropped = 0;
        for (Object o : w.getEntitiesWithinAABB(
            net.minecraft.entity.item.EntityItem.class,
            net.minecraft.util.AxisAlignedBB.getBoundingBox(x - 2, y - 2, z - 2, x + 3, y + 3, z + 3))) {
            ItemStack s = ((net.minecraft.entity.item.EntityItem) o).getEntityItem();
            if (s.getItem() == SkyLiving.biomeCatalyst) dropped += s.stackSize;
            ((net.minecraft.entity.item.EntityItem) o).setDead();
        }
        p.inventory.setInventorySlotContents(slot, null);
        w.setBlockToAir(x, y - 1, z);
        c.check(
            "living: a click puts the held catalysts on the shrine, breaking it gives back the same",
            inHand == 0 && onShrine == 49 && dropped == 49,
            "hand=" + inHand + " shrine=" + onShrine + " dropped=" + dropped);
    }

    /** Any sapling, vanilla or modded, dries into a Dead Bush; other things don't. */
    private static void deadBushDrying(Check c) {
        java.util.List<ItemStack> tries = new java.util.ArrayList<>();
        tries.add(new ItemStack(net.minecraft.init.Blocks.sapling, 1, 0));
        tries.add(new ItemStack(net.minecraft.init.Blocks.sapling, 1, 4));
        ItemStack modded = null;
        for (ItemStack s : net.minecraftforge.oredict.OreDictionary.getOres("treeSapling"))
            if (s.getItem() != net.minecraft.item.Item.getItemFromBlock(net.minecraft.init.Blocks.sapling)) {
                modded = s.copy();
                if (modded.getItemDamage() == net.minecraftforge.oredict.OreDictionary.WILDCARD_VALUE)
                    modded.setItemDamage(0);
                break;
            }
        if (modded != null) tries.add(modded);
        StringBuilder bad = new StringBuilder();
        for (ItemStack s : tries) {
            ItemStack r = tconstruct.library.crafting.DryingRackRecipes.getDryingResult(s);
            int time = tconstruct.library.crafting.DryingRackRecipes.getDryingTime(s);
            if (r == null || r.getItem() != net.minecraft.item.Item.getItemFromBlock(net.minecraft.init.Blocks.deadbush)
                || time != DeadBushDrying.TICKS)
                bad.append(' ')
                    .append(s.getDisplayName());
        }
        ItemStack dirt = tconstruct.library.crafting.DryingRackRecipes
            .getDryingResult(new ItemStack(net.minecraft.init.Blocks.dirt));
        c.check(
            "living: any sapling dries into a Dead Bush on the drying rack (vanilla and modded), dirt doesn't",
            bad.length() == 0 && modded != null && dirt == null,
            "wrong:" + bad + " modded=" + (modded == null ? "none" : modded.getDisplayName()) + " dirt=" + dirt);
    }

    /** Water in the ring, with air outside and below it, only spreads toward the shrine. */
    private static void shrineWater(WorldServer w, int x, int y, int z, Check c) {
        for (int dx = -6; dx <= 6; dx++)
            for (int dy = -2; dy <= 1; dy++) for (int dz = -6; dz <= 6; dz++) w.setBlockToAir(x + dx, y + dy, z + dz);
        w.setBlock(x, y, z, SkyLiving.shrine);
        w.setBlock(x + 2, y, z, net.minecraft.init.Blocks.flowing_water, 0, 2);
        java.util.Random r = new java.util.Random(1);
        for (int round = 0; round < 40; round++)
            for (int dx = -6; dx <= 6; dx++) for (int dy = -2; dy <= 1; dy++) for (int dz = -6; dz <= 6; dz++)
                if (w.getBlock(x + dx, y + dy, z + dz) == net.minecraft.init.Blocks.flowing_water)
                    net.minecraft.init.Blocks.flowing_water.updateTick(w, x + dx, y + dy, z + dz, r);
        boolean in = w.getBlock(x + 1, y, z)
            .getMaterial() == net.minecraft.block.material.Material.water;
        boolean out = w.getBlock(x + 3, y, z)
            .getMaterial() == net.minecraft.block.material.Material.water
            || w.getBlock(x + 2, y - 1, z)
                .getMaterial() == net.minecraft.block.material.Material.water
            || w.getBlock(x + 2, y, z + 1)
                .getMaterial() == net.minecraft.block.material.Material.water;
        c.check(
            "living: ring water flows only toward the shrine (no walls or floor needed)",
            in && !out,
            "in=" + in + " out=" + out);
        for (int dx = -6; dx <= 6; dx++)
            for (int dy = -2; dy <= 1; dy++) for (int dz = -6; dz <= 6; dz++) w.setBlockToAir(x + dx, y + dy, z + dz);
    }

    private static void runRitual(TileBiomeShrine t) {
        for (int i = 0; i < 3000 && t.busy(); i++) t.updateEntity();
    }

    private static void genesisRun(WorldServer w, EntityPlayer p, int x, int y, int z, Check c) {
        ItemStack want = SkyLiving.EGGS.get("ender_guardian");
        if (want == null) {
            c.check("living: Genesis Chamber grows an egg", false, "no ender_guardian recipe");
            return;
        }
        IGregTechTileEntity te = place(w, p, SkyLiving.genesisChamber, x, y, z);
        MTEBasicMachine m = (MTEBasicMachine) te.getMetaTileEntity();
        int in = m.getInputSlot();
        m.setInventorySlotContents(in, new ItemStack(Items.egg));
        m.setInventorySlotContents(in + 1, new ItemStack(net.minecraft.init.Blocks.obsidian, 8));
        m.setInventorySlotContents(in + 2, new ItemStack(Items.ender_pearl, 4));
        m.setInventorySlotContents(in + 3, new ItemStack(net.minecraft.init.Blocks.end_stone, 4));
        m.setFillableStack(Materials.Biomass.getFluid(1000));
        tick(te, 800, 512);
        ItemStack out = m.getStackInSlot(m.getOutputSlot());
        c.check(
            "living: Genesis Chamber grows an Ender Guardian egg",
            out != null && GTUtility.areStacksEqual(out, want),
            "out=" + (out == null ? "nothing" : out.getDisplayName()));
        w.setBlockToAir(x, y, z);
    }
}
