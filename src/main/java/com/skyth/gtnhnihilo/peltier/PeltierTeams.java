package com.skyth.gtnhnihilo.peltier;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

import cpw.mods.fml.common.Loader;
import serverutils.lib.data.ForgePlayer;
import serverutils.lib.data.Universe;

/** Who shares a player's Peltier machines: their ServerUtilities team, or only them without a team or that mod. */
final class PeltierTeams {

    private static final boolean TEAMS = Loader.isModLoaded("serverutilities");

    private PeltierTeams() {}

    /** The player and the members of their team, the player first. */
    static Set<UUID> of(UUID player) {
        return TEAMS ? Teams.of(player) : Collections.singleton(player);
    }

    /** Its own class, so that nothing of ServerUtilities loads without it. */
    private static final class Teams {

        static Set<UUID> of(UUID player) {
            ForgePlayer p = Universe.loaded() ? Universe.get()
                .getPlayer(player) : null;
            if (p == null || !p.hasTeam()) return Collections.singleton(player);
            Set<UUID> all = new LinkedHashSet<>();
            all.add(player);
            for (ForgePlayer m : p.team.getMembers()) all.add(m.getId());
            return all;
        }
    }
}
