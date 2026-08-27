package com.example.createletsrace;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.apache.logging.log4j.core.util.UuidUtil;

import com.mojang.serialization.codecs.RecordCodecBuilder;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

public class CartRoster extends SavedData{
    
    private List<RaceCart> raceCarts;

    public static CartRoster create()
    {
        return new CartRoster();
    }

    public CartRoster() {
        raceCarts = new ArrayList<>();
    }
    
    public RaceCart getRaceCartById(String cartId) {
        for (RaceCart cart : raceCarts) {
            if (cart.getCartId().equals(cartId)) {
                return cart;
            }
        }
        return null; // Return null if no cart with the given ID is found
    }

    public List<RaceCart> getAllCarts()
    {
        return raceCarts;
    }

    public void addRaceCart(RaceCart cart) {
        raceCarts.add(cart);
        this.setDirty();
    }

    @Override
    public CompoundTag save(CompoundTag tag, Provider provider) {
        
        ListTag cartList = new ListTag();
        for(var cart : raceCarts)
        {
            var cartTag = new CompoundTag();
            cartTag.putString("cart_id", cart.getCartId());
            cartTag.putUUID("sublevel_id", cart.getSubLevel() == null? UUID.fromString(null) : cart.getSubLevel().getUniqueId());
            cartTag.putString("primary_frequency", cart.getPrimaryFrequencyItem().getDescriptionId());

            cartList.add(cartTag);
        }
        
        tag.put("cart_roster", cartList);

        return tag;
    }

    // Load existing instance of saved data
    public static CartRoster load(CompoundTag tag, HolderLookup.Provider lookupProvider, ServerLevel level) {
        CartRoster data = new CartRoster();

        var cartListTag = tag.getList("cart_roster", Tag.TAG_COMPOUND);

        var container = SubLevelContainer.getContainer(level);
        
        for(int idx = 0; idx < cartListTag.size(); idx++)
        {
            var cart = cartListTag.getCompound(idx);
            var cartId = cart.getString("cart_id");
            var subLevel = container.getSubLevel(cart.getUUID("sublevel_id"));

            if(subLevel == null)
            {
                continue;
            }

            ResourceLocation loc = ResourceLocation.parse(cart.getString("primary_frequency"));
            Item frequencyItem = BuiltInRegistries.ITEM.get(loc);

            var newCart = new RaceCart(cartId, subLevel, frequencyItem);
            newCart.InitRedstoneLinks(level);

            data.addRaceCart(newCart);
        }
        
        // Load saved data
        return data;
    }

}
