package com.example.createletsrace;

import com.simibubi.create.content.redstone.link.IRedstoneLinkable;
import com.simibubi.create.content.redstone.link.RedstoneLinkNetworkHandler.Frequency;

import net.createmod.catnip.data.Couple;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class RaceCartRedstoneLink implements IRedstoneLinkable {

    int power = 0;
    BlockPos currentBlockPos = new BlockPos(0, 0, 0);

    Frequency primaryFrequency = Frequency.of(new ItemStack(Items.REDSTONE));
    Frequency secondaryFrequency = Frequency.of(new ItemStack(Items.REDSTONE));

    public RaceCartRedstoneLink() {
    }

    @Override
    public int getTransmittedStrength() {
        
        return power;
    }

    @Override
    public void setReceivedStrength(int power) {
        
        this.power = power;
    }

    @Override
    public boolean isListening() {
        
        return false;
    }

    @Override
    public boolean isAlive() {
        
        return true;
    }

    public void SetFrequencyItems(Item primaryItem, Item secondaryItem) {
        this.primaryFrequency = Frequency.of(new ItemStack(primaryItem));
        this.secondaryFrequency = Frequency.of(new ItemStack(secondaryItem));
    }

    @Override
    public Couple<Frequency> getNetworkKey() {

        var couple = Couple.create(primaryFrequency, secondaryFrequency);

        return couple;


    }

    @Override
    public BlockPos getLocation() {
        
        return currentBlockPos;
    }

    public void setLocation(BlockPos pos)
    {
        currentBlockPos = pos;
    }
    
}
