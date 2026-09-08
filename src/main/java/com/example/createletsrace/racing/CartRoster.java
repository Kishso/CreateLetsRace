package com.example.createletsrace.racing;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.UUID;

import org.apache.logging.log4j.core.util.UuidUtil;

import com.example.createletsrace.CreateLetsRace;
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
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.saveddata.SavedData;

public class CartRoster extends SavedData{
    
    private List<RaceCart> raceCarts;

    private HashMap<String, RaceCart> currentSelections;

    public static CartRoster create()
    {
        return new CartRoster();
    }

    public CartRoster() {
        raceCarts = new ArrayList<>();
        currentSelections = new HashMap<>();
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

    public int getCartCount()
    {
        return raceCarts.size();
    }

    public void addRaceCart(RaceCart cart) {
        raceCarts.add(cart);
        this.setDirty();
    }

    public void initPlayerSelection(String racerId)
    {
        // Get next available cart
        var availableCarts = new LinkedHashSet<RaceCart>(raceCarts);
        availableCarts.removeAll(currentSelections.values());

        currentSelections.put(racerId, availableCarts.getFirst());
        CreateLetsRace.LOGGER.info("Racer {} has selected cart {}", racerId, currentSelections.get(racerId).getCartId());
    }

    public void incrementSelection(String racerId)
    {
        var currentSelection = currentSelections.get(racerId);
        currentSelections.remove(racerId);

        var availableCarts = new LinkedHashSet<RaceCart>(raceCarts);
        availableCarts.removeAll(currentSelections.values());

        boolean matchFound = false;
        for(var cart : availableCarts)
        {
            if(matchFound)
            {
                currentSelections.put(racerId, cart);
                break;
            }

            if(currentSelection == cart)
            {
                matchFound = true;
            }

            if(matchFound && availableCarts.getLast() == cart)
            {
                currentSelections.put(racerId, availableCarts.getFirst());
            }
        }
        CreateLetsRace.LOGGER.info("Racer {} has selected cart {}", racerId, currentSelections.get(racerId).getCartId());
    }

    public void decrementSelection(String racerId)
    {
        var currentSelection = currentSelections.get(racerId);
        currentSelections.remove(racerId);

        var availableCarts = new LinkedHashSet<RaceCart>(raceCarts);
        availableCarts.removeAll(currentSelections.values());

        RaceCart lastCart = availableCarts.getLast();
        for(var cart : availableCarts)
        {
            if(currentSelection == cart)
            {
                currentSelections.put(racerId, lastCart);
                break;
            }

            lastCart = cart;
        }
        CreateLetsRace.LOGGER.info("Racer {} has selected cart {}", racerId, currentSelections.get(racerId).getCartId());
    }

    public RaceCart getPlayerSelection(String racerId)
    {
        return currentSelections.get(racerId);
    }

    @Override
    public CompoundTag save(CompoundTag tag, Provider provider) {
        
        ListTag cartList = new ListTag();
        for(var cart : raceCarts)
        {
            var cartTag = new CompoundTag();
            cartTag.putString("cart_id", cart.getCartId());
            cartTag.putUUID("sublevel_id", cart.getSubLevel() == null? UUID.fromString(null) : cart.getSubLevel().getUniqueId());
            cartTag.putString("primary_frequency", BuiltInRegistries.ITEM.getKey(cart.getPrimaryFrequencyItem()).toString());

            cartList.add(cartTag);
        }
        
        tag.put("cart_roster", cartList);

        return tag;
    }

    // Load existing instance of saved data
    public static CartRoster load(CompoundTag tag, HolderLookup.Provider lookupProvider, ServerLevel level) {
        CartRoster data = new CartRoster();

        var cartListTag = tag.getList("cart_roster", Tag.TAG_COMPOUND);
        
        for(int idx = 0; idx < cartListTag.size(); idx++)
        {
            var cart = cartListTag.getCompound(idx);
            var cartId = cart.getString("cart_id");
            var subLevel = cart.getUUID("sublevel_id");

            if(subLevel == null)
            {
                continue;
            }

            ResourceLocation loc = ResourceLocation.parse(cart.getString("primary_frequency"));
            Item frequencyItem = BuiltInRegistries.ITEM.get(loc);

            var newCart = new RaceCart(cartId, level, subLevel, frequencyItem);

            data.addRaceCart(newCart);
        }
        
        // Load saved data
        return data;
    }

}
