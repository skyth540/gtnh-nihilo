package com.skyth.gtnhnihilo.dev;

import net.minecraft.command.CommandBase;
import net.minecraft.command.ICommandSender;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ChatComponentText;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.common.util.ForgeDirection;

import com.gtnewhorizon.structurelib.alignment.constructable.IConstructable;

import gregtech.api.GregTechAPI;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;

/**
 * Dev only (-Dgtnhnihilo.showcase=true): "/nihilo_place x y z mteId facing [build]" places a GT machine in the
 * overworld facing the given side (2..5) and, with build=1, builds its multiblock around it. Used to set up
 * screenshot scenes on a test server.
 */
public final class Showcase extends CommandBase {

    public static boolean enabled() {
        return Boolean.getBoolean("gtnhnihilo.showcase");
    }

    @Override
    public String getCommandName() {
        return "nihilo_place";
    }

    @Override
    public String getCommandUsage(ICommandSender sender) {
        return "/nihilo_place x y z mteId facing [build]";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 2;
    }

    @Override
    public void processCommand(ICommandSender sender, String[] a) {
        int x = Integer.parseInt(a[0]), y = Integer.parseInt(a[1]), z = Integer.parseInt(a[2]);
        int id = Integer.parseInt(a[3]), facing = Integer.parseInt(a[4]);
        boolean build = a.length > 5 && a[5].equals("1");
        WorldServer w = DimensionManager.getWorld(0);
        ItemStack stack = new ItemStack(GregTechAPI.sBlockMachines, 1, id);
        boolean placed = stack.getItem()
            .onItemUse(stack.copy(), FakePlayerFactory.getMinecraft(w), w, x, y, z, 1, 0.5f, 1f, 0.5f);
        String msg = "placed=" + placed;
        if (w.getTileEntity(x, y, z) instanceof IGregTechTileEntity te) {
            te.setFrontFacing(ForgeDirection.getOrientation(facing));
            msg += " mte=" + te.getMetaTileEntity();
            if (build && te.getMetaTileEntity() instanceof IConstructable c) {
                c.construct(new ItemStack(GregTechAPI.sBlockMachines, 1, id), false);
                msg += " built";
            }
        }
        sender.addChatMessage(new ChatComponentText("[showcase] " + msg));
    }
}
