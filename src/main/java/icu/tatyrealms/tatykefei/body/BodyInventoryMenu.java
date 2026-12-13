package icu.tatyrealms.tatykefei.body;

import icu.tatyrealms.tatykefei.TSF;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ArmorSlot;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public final class BodyInventoryMenu extends AbstractContainerMenu {
    public static final MenuType<BodyInventoryMenu> TYPE = Registry.register(BuiltInRegistries.MENU,
            TSF.id("body_inventory"), new MenuType<>(BodyInventoryMenu::new, FeatureFlags.VANILLA_SET));
    private static final EquipmentSlot[] ARMOR = {
        EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };
    private static final Identifier[] ARMOR_ICONS = {
        InventoryMenu.EMPTY_ARMOR_SLOT_HELMET, InventoryMenu.EMPTY_ARMOR_SLOT_CHESTPLATE,
        InventoryMenu.EMPTY_ARMOR_SLOT_LEGGINGS, InventoryMenu.EMPTY_ARMOR_SLOT_BOOTS
    };
    private final Container container;

    public BodyInventoryMenu(int containerId, Inventory inventory) {
        this(containerId, inventory, new SimpleContainer(BodyInventory.SIZE));
    }

    public BodyInventoryMenu(int containerId, Inventory inventory, Container container) {
        super(TYPE, containerId);
        checkContainerSize(container, BodyInventory.SIZE);
        this.container = container;
        for (int index = 0; index < ARMOR.length; index++) {
            addSlot(new ArmorSlot(container, inventory.player, ARMOR[index], 39 - index,
                    8 + index * 18, 18, ARMOR_ICONS[index]) {
                @Override
                public void setByPlayer(ItemStack stack, ItemStack previous) {
                    set(stack);
                }
            });
        }
        addSlot(new Slot(container, Inventory.SLOT_OFFHAND, 80, 18, Slot.Section.EQUIPMENT) {
            @Override
            public Identifier getNoItemIcon() {
                return InventoryMenu.EMPTY_ARMOR_SLOT_SHIELD;
            }
        });
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(container, 9 + row * 9 + column, 8 + column * 18, 36 + row * 18, Slot.Section.CONTAINER));
            }
        }
        for (int column = 0; column < 9; column++) {
            addSlot(new Slot(container, column, 8 + column * 18, 90, Slot.Section.CONTAINER));
        }
        addStandardInventorySlots(inventory, 8, 121);
    }

    public static void initialize() {
    }

    @Override
    public boolean stillValid(Player player) {
        return container.stillValid(player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int slotIndex) {
        Slot slot = slots.get(slotIndex);
        if (!slot.hasItem() || !slot.mayPickup(player)) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        boolean moved = slotIndex < BodyInventory.SIZE
                ? moveItemStackTo(stack, BodyInventory.SIZE, slots.size(), true)
                : moveItemStackTo(stack, 5, BodyInventory.SIZE, false);
        if (!moved) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        slot.onTake(player, stack);
        return original;
    }
}
