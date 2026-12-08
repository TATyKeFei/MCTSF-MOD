package icu.tatyrealms.tatykefei.body;

import com.google.gson.JsonElement;
import java.util.function.Predicate;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public final class BodyInventory extends SimpleContainer {
    public static final int SIZE = 41;
    private final BodyManager manager;
    private final Body body;
    private final Predicate<Player> valid;
    private final JsonElement[] stored = new JsonElement[SIZE];

    public BodyInventory(BodyManager manager, Body body, Predicate<Player> valid) {
        super(SIZE);
        this.manager = manager;
        this.body = body;
        this.valid = valid;
    }

    @Override
    public ItemStack getItem(int slot) {
        if (slot < 0 || slot >= SIZE) {
            return ItemStack.EMPTY;
        }
        JsonElement current = slot < body.inventory.size() ? body.inventory.get(slot) : null;
        if (stored[slot] != current) {
            items.set(slot, current == null ? ItemStack.EMPTY : manager.decodeItem(current));
            stored[slot] = current;
        }
        return super.getItem(slot);
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        getItem(slot);
        super.setItem(slot, stack);
    }

    @Override
    public ItemStack removeItem(int slot, int count) {
        getItem(slot);
        return super.removeItem(slot, count);
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        getItem(slot);
        return super.removeItemNoUpdate(slot);
    }

    @Override
    public void setChanged() {
        for (int slot = 0; slot < SIZE; slot++) {
            JsonElement encoded = manager.encodeItem(getItem(slot));
            if (slot >= body.inventory.size()) {
                body.inventory.add(encoded);
                stored[slot] = encoded;
            } else if (!encoded.equals(stored[slot])) {
                body.inventory.set(slot, encoded);
                stored[slot] = encoded;
            }
        }
        manager.bodyInventoryChanged(body);
    }

    @Override
    public boolean stillValid(Player player) {
        return valid.test(player);
    }
}
