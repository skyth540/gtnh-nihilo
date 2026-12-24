package com.skyth.gtnhnihilo.content;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.Item;
import net.minecraft.item.ItemFood;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.NextTickListEntry;
import net.minecraft.world.WorldServer;
import net.minecraftforge.oredict.OreDictionary;

import com.cricketcraft.chisel.api.carving.CarvingUtils;
import com.skyth.gtnhnihilo.Check;
import com.skyth.gtnhnihilo.recipe.Stacks;
import com.skyth.gtnhnihilo.recipe.VisceraBoneMeal;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.relauncher.ReflectionHelper;
import cpw.mods.fml.relauncher.Side;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTRecipe;

/** Stringberry Bush and Rotten Viscera. */
public final class PlantSelfTest {

    private PlantSelfTest() {}

    public static void run(WorldServer w, EntityPlayer p, int x, int y, int z, Check check) {
        stringberryBush(w, p, x, y, z, check);
        stringberry(w, check);
        if (VisceraBoneMeal.viscera() != null) rottenViscera(w, x + 16, y, z, check);
        tenMinutes(w, p, x + 40, y, z, check);
    }

    private static void stringberryBush(WorldServer w, EntityPlayer p, int x, int y, int z, Check check) {
        BlockStringberryBush bush = (BlockStringberryBush) SkyContent.stringberryBush;
        Item item = Item.getItemFromBlock(bush);
        w.setBlock(x, y, z, Blocks.stone);
        ItemStack s = new ItemStack(item, 3);
        boolean onStone = item.onItemUse(s, p, w, x, y, z, 1, 0.5f, 1, 0.5f);
        w.setBlock(x, y, z, Blocks.grass);
        boolean onGrass = item.onItemUse(s, p, w, x, y, z, 1, 0.5f, 1, 0.5f);
        boolean onSmall = item.onItemUse(s, p, w, x, y + 1, z, 1, 0.5f, 1, 0.5f);
        check.check(
            "Stringberry Bush: planted on grass, not on stone or a small bush",
            !onStone && onGrass && !onSmall && s.stackSize == 2 && w.getBlock(x, y + 1, z) == bush,
            onStone + " " + onGrass + " " + onSmall + " " + s.stackSize);

        Random rand = new Random(5);
        w.setBlock(x, y + 1, z, bush, 0, 3);
        w.setBlock(x + 1, y + 1, z, Blocks.glowstone); // light at any time of day
        w.setBlock(x + 1, y + 3, z, Blocks.glowstone);
        int ripe = -1;
        for (int i = 1; i <= 6000; i++) {
            for (int h = 1; h <= 5; h++) if (w.getBlock(x, y + h, z) == bush) bush.updateTick(w, x, y + h, z, rand);
            if (ripe < 0 && w.getBlockMetadata(x, y + 1, z) == BlockStringberryBush.RIPE) ripe = i;
        }
        boolean stack = true;
        for (int h = 1; h <= 3; h++)
            stack &= w.getBlock(x, y + h, z) == bush && w.getBlockMetadata(x, y + h, z) == BlockStringberryBush.RIPE;
        check.check(
            "Stringberry Bush ripens and grows three high, no higher",
            ripe > 3 && ripe < 400 && stack && w.isAirBlock(x, y + 4, z),
            "ripe after " + ripe + " random ticks, three ripe " + stack);

        int ripened = 0;
        for (int i = 0; i < 2000; i++) {
            w.setBlockMetadataWithNotify(x, y + 1, z, BlockStringberryBush.FULL, 2);
            bush.updateTick(w, x, y + 1, z, rand);
            if (w.getBlockMetadata(x, y + 1, z) == BlockStringberryBush.RIPE) ripened++;
        }
        w.setBlockMetadataWithNotify(x, y + 1, z, BlockStringberryBush.RIPE, 2);
        check.check(
            "a full-grown Stringberry Bush ripens on 1 random tick in 5, about every 6 minutes",
            ripened > 330 && ripened < 470,
            ripened + " of 2000");

        w.setBlock(x, y + 3, z + 1, Blocks.leaves);
        w.setBlock(x, y + 4, z + 1, Blocks.stone); // changes beside the leaves
        w.setBlock(x, y + 1, z + 1, Blocks.stone); // and beside the bush
        check.check(
            "a change beside a Stringberry Bush doesn't tick it, as it does leaves",
            !ticking(w, x, y + 1, z) && (ticking(w, x, y + 3, z + 1) || !Loader.isModLoaded("RandomThings")),
            "bush " + ticking(w, x, y + 1, z) + ", leaves " + ticking(w, x, y + 3, z + 1));
        for (int h = 1; h <= 4; h++) w.setBlockToAir(x, y + h, z + 1);

        drops(w, x, y, z);
        p.setPosition(x + 0.5, y + 2, z + 0.5);
        boolean picked = bush.onBlockActivated(w, x, y + 1, z, p, 1, 0, 0, 0);
        boolean again = bush.onBlockActivated(w, x, y + 1, z, p, 1, 0, 0, 0);
        List<ItemStack> got = drops(w, x, y, z);
        check.check(
            "picking a ripe Stringberry Bush gives 1 stringberry and leaves it full-grown",
            picked && !again
                && got.size() == 1
                && got.get(0)
                    .getItem() == SkyContent.stringberry
                && got.get(0).stackSize == 1
                && w.getBlockMetadata(x, y + 1, z) == BlockStringberryBush.FULL,
            got.toString());

        w.setBlockToAir(x, y + 3, z);
        w.setBlockToAir(x, y + 2, z);
        w.setBlock(x, y + 1, z, bush, 0, 3);
        for (int i = 0; i < 60 && bush.func_149851_a(w, x, y + 1, z, false); i++)
            bush.func_149853_b(w, rand, x, y + 1, z);
        check.check(
            "bone meal grows a Stringberry Bush to full size and one on top, but doesn't ripen it",
            w.getBlockMetadata(x, y + 1, z) == BlockStringberryBush.FULL && w.getBlock(x, y + 2, z) == bush,
            "meta " + w.getBlockMetadata(x, y + 1, z));
        List<ItemStack> broken = bush.getDrops(w, x, y + 1, z, BlockStringberryBush.RIPE, 0);
        check.check(
            "a broken Stringberry Bush drops itself",
            broken.size() == 1 && broken.get(0)
                .isItemEqual(new ItemStack(item)),
            broken.toString());
        for (int h = 0; h <= 4; h++) for (int dx = 0; dx <= 1; dx++) w.setBlockToAir(x + dx, y + h, z);
    }

    /**
     * Ten minutes of the world's own ticks, with whatever other mods add to them: a hedge of 40 bushes, picked as they
     * ripen, and Viscera lying on the ground.
     */
    @SuppressWarnings("unchecked")
    private static void tenMinutes(WorldServer w, EntityPlayer p, int x, int y, int z, Check check) {
        Block bush = SkyContent.stringberryBush, viscera = VisceraBoneMeal.viscera();
        Method ticks = ReflectionHelper.findMethod(WorldServer.class, w, new String[] { "func_147456_g" });
        for (int dx = 0; dx < 10; dx++) for (int dz = 0; dz < 4; dz++) {
            w.setBlock(x + dx, y, z + dz, Blocks.glowstone);
            w.setBlock(x + dx, y + 1, z + dz, bush, BlockStringberryBush.FULL, 3);
        }
        for (int dx = -1; dx <= 1; dx++)
            for (int dz = -1; dz <= 1; dz++) w.setBlock(x + 5 + dx, y, z + 8 + dz, Blocks.stone);
        EntityItem thrown = viscera == null ? null
            : new EntityItem(w, x + 5.5, y + 1.2, z + 8.5, new ItemStack(viscera, 5));
        if (thrown != null) w.spawnEntityInWorld(thrown);
        RottenViscera.Rotting rotting = new RottenViscera.Rotting();
        TickEvent.WorldTickEvent end = new TickEvent.WorldTickEvent(Side.SERVER, TickEvent.Phase.END, w);
        int ripened = 0, rotAt = -1, gone = -1;
        p.setPosition(x + 0.5, y + 20, z + 0.5);
        w.playerEntities.add(p); // blocks only tick around players
        try {
            for (int t = 1; t <= 12000; t++) {
                w.getWorldInfo()
                    .incrementTotalWorldTime(w.getTotalWorldTime() + 1);
                w.tickUpdates(false);
                ticks.invoke(w);
                for (int dx = 0; dx < 10; dx++) for (int dz = 0; dz < 4; dz++)
                    if (w.getBlockMetadata(x + dx, y + 1, z + dz) == BlockStringberryBush.RIPE) {
                        ripened++;
                        w.setBlock(x + dx, y + 1, z + dz, bush, BlockStringberryBush.FULL, 3);
                    }
                if (thrown == null || gone > 0) continue;
                thrown.onUpdate();
                rotting.onTick(end);
                if (thrown.isDead) gone = t;
                else if (rotAt < 0 && thrown.getEntityItem()
                    .getItemDamage() == RottenViscera.ROTTEN) rotAt = t;
            }
        } catch (ReflectiveOperationException e) {
            check.check("ten minutes of world ticks", false, e.toString());
        } finally {
            w.playerEntities.remove(p);
        }
        // 40 bushes for 10 minutes at one berry in 5.7 minutes: 70, give or take 8
        check.check(
            "a hedge of Stringberry Bushes ripens about every 6 minutes",
            ripened > 36 && ripened < 104,
            ripened + " berries from 40 bushes in 10 minutes");
        if (thrown != null) check.check(
            "Viscera on the ground rots after 3 minutes and then lies there for 5 more",
            rotAt >= RottenViscera.ROT_TICKS && rotAt <= RottenViscera.ROT_TICKS + 40
                && Math.abs(gone - rotAt - 6000) <= 40,
            "rotten after " + rotAt + " ticks, gone after " + gone);
        for (int dx = 0; dx < 10; dx++)
            for (int dz = 0; dz < 10; dz++) for (int dy = 4; dy >= 0; dy--) w.setBlockToAir(x + dx, y + dy, z + dz);
    }

    /** Is the block waiting for a scheduled tick? */
    private static boolean ticking(WorldServer w, int x, int y, int z) {
        List<NextTickListEntry> all = w.getPendingBlockUpdates(w.getChunkFromBlockCoords(x, z), false);
        if (all != null)
            for (NextTickListEntry t : all) if (t.xCoord == x && t.yCoord == y && t.zCoord == z) return true;
        return false;
    }

    /** Same food value and ore names as Natura's raspberry, same string recipes as cotton. */
    private static void stringberry(WorldServer w, Check check) {
        ItemStack berry = new ItemStack(SkyContent.stringberry);
        ItemStack rasp = Stacks.resolve("Natura:berry@0", 1);
        if (rasp != null) {
            ItemFood a = SkyContent.stringberry, b = (ItemFood) rasp.getItem();
            check.check(
                "a stringberry is food like a raspberry",
                a.func_150905_g(berry) == b.func_150905_g(rasp) && a.func_150906_h(berry) == b.func_150906_h(rasp)
                    && a.getMaxItemUseDuration(berry) == b.getMaxItemUseDuration(rasp),
                a.func_150905_g(berry) + " " + a.func_150906_h(berry));
            Set<String> want = ores(rasp);
            want.remove("cropRaspberry");
            want.addAll(Arrays.asList(ItemStringberry.ORE, "cropCotton"));
            check.check(
                "a stringberry has the ore names of a raspberry and of cotton",
                ores(berry).equals(want),
                ores(berry).toString());
        }
        InventoryCrafting grid = new InventoryCrafting(new Container() {

            @Override
            public boolean canInteractWith(EntityPlayer player) {
                return true;
            }
        }, 2, 2);
        for (int i = 0; i < 3; i++) grid.setInventorySlotContents(i, berry.copy());
        ItemStack hand = CraftingManager.getInstance()
            .findMatchingRecipe(grid, w);
        GTRecipe mill = RecipeMaps.wiremillRecipes.findRecipeQuery()
            .items(berry)
            .voltage(32)
            .find();
        check.check(
            "3 stringberries -> 1 string in the hand, 1 -> 1 in the Wiremill",
            isString(hand) && mill != null && mill.mInputs[0].stackSize == 1 && isString(mill.mOutputs[0]),
            hand + ", " + (mill == null ? "no Wiremill recipe" : mill.mOutputs[0]));
    }

    private static boolean isString(ItemStack s) {
        return s != null && s.getItem() == Items.string && s.stackSize == 1;
    }

    private static Set<String> ores(ItemStack s) {
        return Arrays.stream(OreDictionary.getOreIDs(s))
            .mapToObj(OreDictionary::getOreName)
            .collect(Collectors.toCollection(TreeSet::new));
    }

    private static void rottenViscera(WorldServer w, int x, int y, int z, Check check) {
        Block viscera = VisceraBoneMeal.viscera();
        EntityItem young = new EntityItem(w, x, y, z, new ItemStack(viscera, 5));
        young.age = RottenViscera.ROT_TICKS - 1;
        RottenViscera.rot(young);
        EntityItem old = new EntityItem(w, x, y, z, new ItemStack(viscera, 5));
        old.age = RottenViscera.ROT_TICKS;
        RottenViscera.rot(old);
        EntityItem other = new EntityItem(w, x, y, z, new ItemStack(Blocks.dirt));
        other.age = RottenViscera.ROT_TICKS;
        RottenViscera.rot(other);
        check.check(
            "thrown Viscera rots after 3 minutes, all of the stack and nothing else",
            RottenViscera.ROT_TICKS < old.lifespan && young.getEntityItem()
                .isItemEqual(new ItemStack(viscera))
                && old.getEntityItem()
                    .isItemEqual(new ItemStack(viscera, 1, RottenViscera.ROTTEN))
                && old.getEntityItem().stackSize == 5
                && old.age == 0
                && other.getEntityItem()
                    .isItemEqual(new ItemStack(Blocks.dirt)),
            old.getEntityItem()
                .toString());

        List<ItemStack> fromFresh = CarvingUtils.getChiselRegistry()
            .getItemsForChiseling(new ItemStack(viscera, 1, RottenViscera.FRESH));
        List<ItemStack> fromRotten = CarvingUtils.getChiselRegistry()
            .getItemsForChiseling(new ItemStack(viscera, 1, RottenViscera.ROTTEN));
        check.check(
            "Rotten Viscera chisels into fresh, nothing chisels into rotten",
            metas(fromFresh).equals("0 2 3") && metas(fromRotten).equals("0 2 3"),
            "fresh into " + metas(fromFresh) + ", rotten into " + metas(fromRotten));

        // a closed 5x5 room, 3 high, with a Rotten Viscera floor
        for (int dx = -3; dx <= 3; dx++) for (int dy = 0; dy <= 4; dy++) for (int dz = -3; dz <= 3; dz++) {
            boolean wall = Math.abs(dx) == 3 || Math.abs(dz) == 3 || dy == 4;
            w.setBlock(
                x + dx,
                y + dy,
                z + dz,
                dy == 0 ? viscera : wall ? Blocks.stone : Blocks.air,
                dy == 0 ? RottenViscera.ROTTEN : 0,
                3);
        }
        EnumDifficulty was = w.difficultySetting;
        w.difficultySetting = EnumDifficulty.NORMAL;
        w.setBlock(x, y + 3, z, Blocks.glowstone);
        int lit = spawns(w, x, y, z);
        w.setBlockToAir(x, y + 3, z);
        int dark = spawns(w, x, y, z);
        for (int i = 0; i < 300; i++) viscera.updateTick(w, x - 2 + i % 5, y, z - 2 + i / 5 % 5, w.rand);
        int ticked = remove(w, x, y, z);
        check.check(
            "Rotten Viscera's own ticks spawn monsters with no player at the right distance",
            ticked >= 1 && ticked <= 6 + 4,
            ticked + " after 300 ticks");
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) w.setBlock(x + dx, y, z + dz, viscera);
        int fresh = spawns(w, x, y, z);
        for (int dx = -2; dx <= 2; dx++)
            for (int dz = -2; dz <= 2; dz++) w.setBlock(x + dx, y, z + dz, viscera, RottenViscera.ROTTEN, 3);
        w.difficultySetting = EnumDifficulty.PEACEFUL;
        int peaceful = spawns(w, x, y, z);
        w.difficultySetting = was;
        check.check(
            "Rotten Viscera spawns monsters in dark and light, up to 6, none on Peaceful or on fresh Viscera",
            dark >= 1 && dark <= 6 + 4
                && lit >= 1
                && lit <= 6 + 4
                && peaceful == 0
                && fresh == 0
                && viscera.getTickRandomly(),
            "dark " + dark + ", lit " + lit + ", peaceful " + peaceful + ", fresh " + fresh);
        for (int dx = -3; dx <= 3; dx++)
            for (int dy = 0; dy <= 4; dy++) for (int dz = -3; dz <= 3; dz++) w.setBlockToAir(x + dx, y + dy, z + dz);
    }

    private static String metas(List<ItemStack> stacks) {
        return stacks.stream()
            .map(s -> "" + s.getItemDamage())
            .sorted()
            .collect(Collectors.joining(" "));
    }

    /** Monsters after 300 tries on the room's floor. */
    private static int spawns(WorldServer w, int x, int y, int z) {
        for (int i = 0; i < 300; i++) RottenViscera.spawn(w, x - 2 + i % 5, y + 1, z - 2 + i / 5 % 5);
        return remove(w, x, y, z);
    }

    /** Removes the room's monsters and counts them. */
    private static int remove(WorldServer w, int x, int y, int z) {
        int n = 0;
        for (Object o : w.getEntitiesWithinAABB(IMob.class, box(x, y, z))) {
            w.removePlayerEntityDangerously((Entity) o); // at once; a dead one would be counted again
            n++;
        }
        return n;
    }

    private static List<ItemStack> drops(WorldServer w, int x, int y, int z) {
        List<ItemStack> out = new ArrayList<>();
        for (Object o : w.getEntitiesWithinAABB(EntityItem.class, box(x, y, z))) {
            EntityItem it = (EntityItem) o;
            if (it.isDead) continue;
            out.add(it.getEntityItem());
            it.setDead();
        }
        return out;
    }

    private static AxisAlignedBB box(int x, int y, int z) {
        return AxisAlignedBB.getBoundingBox(x - 3, y - 2, z - 3, x + 4, y + 5, z + 4);
    }
}
