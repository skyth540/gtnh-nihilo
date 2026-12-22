package com.skyth.gtnhnihilo.magic;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.world.World;

import com.skyth.gtnhnihilo.GTNHNihilo;

import WayofTime.alchemicalWizardry.api.rituals.IMasterRitualStone;
import WayofTime.alchemicalWizardry.api.rituals.RitualComponent;
import WayofTime.alchemicalWizardry.api.rituals.RitualEffect;
import WayofTime.alchemicalWizardry.api.rituals.Rituals;
import WayofTime.alchemicalWizardry.api.soulNetwork.SoulNetworkHandler;

/**
 * Blood Magic part of the magic integration: the <b>Ritual of the Sifting Tide</b>. Every sluice within 8 blocks of
 * the master stone (3 below to 4 above) has a 1 in 4 chance ({@link SiftingTide#ROLL_CHANCE}) to roll its pool again
 * for each block it finishes, at its own mesh tier, for {@value #LP_PER_ROLL} LP a roll (nothing when it doesn't). Weak
 * Activation Crystal, so it comes with the first Master Ritual Stone.
 * <p>
 * GTNH already has the other ways a ritual could help here: meteors (58 kinds, incl. ores, shards and hives) and the
 * GT World Accelerator (speed). This one adds yield, paid in blood, so it rewards a Blood Magic player without
 * touching the GT ore chain after the sluice.
 */
public final class BloodIntegration {

    public static final String KEY = "GTNHNihiloSiftingTide";
    public static final int LP_PER_ROLL = 40, ACTIVATION = 20000, CRYSTAL = 1;
    public static boolean registered;

    private BloodIntegration() {}

    static void init() {
        registered = Rituals.registerRitual(KEY, CRYSTAL, ACTIVATION, new Effect(), "Ritual of the Sifting Tide");
        GTNHNihilo.LOG.info("Blood Magic: Ritual of the Sifting Tide {}", registered ? "registered" : "NOT registered");
    }

    /** The ritual itself; the work is in {@link SiftingTide}. */
    public static final class Effect extends RitualEffect {

        @Override
        public void performEffect(IMasterRitualStone stone) {
            World w = stone.getWorld();
            if (w.isRemote || w.getTotalWorldTime() % SiftingTide.INTERVAL != 0) return;
            String owner = stone.getOwner();
            SiftingTide.scan(w, stone.getXCoord(), stone.getYCoord(), stone.getZCoord(), () -> {
                if (SoulNetworkHandler.getCurrentEssence(owner) < LP_PER_ROLL) {
                    SoulNetworkHandler.causeNauseaToPlayer(owner);
                    return false;
                }
                SoulNetworkHandler.syphonFromNetwork(owner, LP_PER_ROLL);
                return true;
            });
        }

        @Override
        public int getCostPerRefresh() {
            return LP_PER_ROLL;
        }

        /** 12 stones on the master's level: water around it, earth on the corners, air beyond. */
        @Override
        public List<RitualComponent> getRitualComponentList() {
            ArrayList<RitualComponent> l = new ArrayList<>();
            l.add(new RitualComponent(2, 0, 0, RitualComponent.WATER));
            l.add(new RitualComponent(-2, 0, 0, RitualComponent.WATER));
            l.add(new RitualComponent(0, 0, 2, RitualComponent.WATER));
            l.add(new RitualComponent(0, 0, -2, RitualComponent.WATER));
            l.add(new RitualComponent(2, 0, 2, RitualComponent.EARTH));
            l.add(new RitualComponent(2, 0, -2, RitualComponent.EARTH));
            l.add(new RitualComponent(-2, 0, 2, RitualComponent.EARTH));
            l.add(new RitualComponent(-2, 0, -2, RitualComponent.EARTH));
            l.add(new RitualComponent(3, 0, 0, RitualComponent.AIR));
            l.add(new RitualComponent(-3, 0, 0, RitualComponent.AIR));
            l.add(new RitualComponent(0, 0, 3, RitualComponent.AIR));
            l.add(new RitualComponent(0, 0, -3, RitualComponent.AIR));
            return l;
        }
    }
}
