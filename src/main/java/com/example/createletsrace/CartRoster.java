package com.example.createletsrace;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.world.item.Items;

public class CartRoster {
    
    private List<RaceCart> raceCarts;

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

    public void addRaceCart(RaceCart cart) {
        raceCarts.add(cart);
    }
}
