package com.skyth.gtnhnihilo.living;

import net.minecraft.block.Block;
import net.minecraft.entity.item.EntityFallingBlock;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

import cpw.mods.fml.common.registry.IEntityAdditionalSpawnData;
import io.netty.buffer.ByteBuf;

/**
 * A ring block the shrine's lightning throws into the sky. It is drawn like a falling block but rises faster and
 * faster until it is out of sight, then disappears. It never places itself, drops nothing and is not saved. Clients
 * run the same flight, so it rises smoothly.
 */
public class ThrownBlock extends EntityFallingBlock implements IEntityAdditionalSpawnData {

    private static final int MAX_TICKS = 200;
    private Block block = Blocks.stone;

    public ThrownBlock(World w) {
        super(w);
        field_145813_c = false;
    }

    public ThrownBlock(World w, double x, double y, double z, Block block, int meta) {
        super(w, x, y, z, block, meta);
        this.block = block;
        field_145813_c = false; // no item
        motionX = motionZ = 0;
        motionY = 0.6;
    }

    @Override
    public Block func_145805_f() {
        return block;
    }

    @Override
    public void onUpdate() {
        prevPosX = posX;
        prevPosY = posY;
        prevPosZ = posZ;
        field_145812_b++;
        motionY = Math.min(3.0, motionY * 1.07);
        // straight up through anything in the way
        setPosition(posX + motionX, posY + motionY, posZ + motionZ);
        if (!worldObj.isRemote && (posY > 300 || field_145812_b >= MAX_TICKS)) setDead();
    }

    @Override
    public boolean writeToNBTOptional(NBTTagCompound nbt) {
        return false; // never saved
    }

    @Override
    public void writeSpawnData(ByteBuf buf) {
        buf.writeInt(Block.getIdFromBlock(block));
        buf.writeByte(field_145814_a);
        buf.writeFloat((float) motionY);
    }

    @Override
    public void readSpawnData(ByteBuf buf) {
        Block b = Block.getBlockById(buf.readInt());
        block = b == null ? Blocks.stone : b;
        field_145814_a = buf.readByte();
        motionY = buf.readFloat();
    }
}
