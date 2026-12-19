package com.skyth.gtnhnihilo.peltier;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;

import com.cleanroommc.modularui.api.drawable.IKey;
import com.cleanroommc.modularui.api.widget.IWidget;
import com.cleanroommc.modularui.drawable.ItemDrawable;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.value.sync.IntSyncValue;
import com.cleanroommc.modularui.value.sync.InteractionSyncHandler;
import com.cleanroommc.modularui.value.sync.LongSyncValue;
import com.cleanroommc.modularui.value.sync.PanelSyncManager;
import com.cleanroommc.modularui.widgets.ButtonWidget;
import com.cleanroommc.modularui.widgets.ListWidget;
import com.cleanroommc.modularui.widgets.layout.Flow;

import gregtech.common.gui.modularui.multiblock.base.MTEMultiBlockBaseGui;

/** The Array's controller screen: GT's own, with a link button after the other buttons. */
public class PeltierArrayGui extends MTEMultiBlockBaseGui<MTEPeltierArray> {

    public PeltierArrayGui(MTEPeltierArray array) {
        super(array);
    }

    /** Under GT's own lines: what it puts out now, and what it climbs to as it warms up. */
    @Override
    protected ListWidget<IWidget, ?> createTerminalTextWidget(PanelSyncManager sync, ModularPanel panel) {
        ListWidget<IWidget, ?> list = super.createTerminalTextWidget(sync, panel);
        LongSyncValue now = new LongSyncValue(multiblock::outputNow);
        LongSyncValue full = new LongSyncValue(multiblock::outputFull);
        IntSyncValue warm = new IntSyncValue(() -> (int) Math.floor(multiblock.warm() * 100));
        sync.syncValue("peltierNow", now);
        sync.syncValue("peltierFull", full);
        sync.syncValue("peltierWarm", warm);
        list.child(
            IKey.dynamic(
                () -> StatCollector.translateToLocalFormatted(
                    "gtnhnihilo.peltier.screen.output",
                    String.format("%,d", now.getLongValue())))
                .asWidget()
                .setEnabledIf(w -> full.getLongValue() > 0));
        list.child(
            IKey.dynamic(
                () -> StatCollector.translateToLocalFormatted(
                    "gtnhnihilo.peltier.screen.warming",
                    warm.getIntValue(),
                    String.format("%,d", full.getLongValue())))
                .asWidget()
                .setEnabledIf(w -> full.getLongValue() > 0 && warm.getIntValue() < 100));
        return list;
    }

    @Override
    protected Flow createLeftPanelGapRow(ModularPanel panel, PanelSyncManager sync) {
        Flow row = super.createLeftPanelGapRow(panel, sync);
        InteractionSyncHandler open = new InteractionSyncHandler();
        open.setOnMousePressed(mouse -> {
            if (open.getSyncManager()
                .getPlayer() instanceof EntityPlayerMP mp) {
                mp.closeScreen();
                PeltierNet.show(multiblock, mp);
            }
        });
        row.child(
            new ButtonWidget<>().syncHandler(open)
                .overlay(new ItemDrawable(new ItemStack(SkyPeltier.junction)))
                .addTooltipLine(StatCollector.translateToLocal("gtnhnihilo.peltier.gui.open_link"))
                .size(18, 18));
        return row;
    }
}
