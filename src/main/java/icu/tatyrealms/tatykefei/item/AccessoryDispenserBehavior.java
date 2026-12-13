package icu.tatyrealms.tatykefei.item;

import com.mojang.serialization.MapCodec;
import icu.tatyrealms.tatykefei.TSF;
import icu.tatyrealms.tatykefei.body.BodyManager;
import java.util.List;
import net.minecraft.core.Registry;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DispenseBehavior;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.phys.AABB;

public final class AccessoryDispenserBehavior implements DispenseBehavior {
    public static final ResourceKey<List<DispenseBehavior>> ACCESSORY = ResourceKey.create(
            Registries.DISPENSE_BEHAVIOR, TSF.id("accessory"));
    private static final MapCodec<AccessoryDispenserBehavior> MAP_CODEC = MapCodec.unit(new AccessoryDispenserBehavior());

    public static void initialize() {
        Registry.register(BuiltInRegistries.DISPENSE_BEHAVIOR_TYPE, ACCESSORY.identifier(), MAP_CODEC);
    }

    @Override
    public MapCodec<AccessoryDispenserBehavior> codec() {
        return MAP_CODEC;
    }

    @Override
    public DispenseResult execute(BlockSource source, ItemStack stack) {
        if (!stack.is(TSFItems.SKIN_SUIT) && !stack.is(TSFItems.ZIPPER)) {
            return DispenseResult.failure();
        }
        var destination = source.pos().relative(source.state().getValue(DispenserBlock.FACING));
        for (ServerPlayer player : source.level().getEntitiesOfClass(ServerPlayer.class, new AABB(destination),
                candidate -> candidate.isAlive() && !candidate.isSpectator())) {
            boolean equipped = stack.is(TSFItems.SKIN_SUIT) ? BodyManager.get().wearSkin(player, stack)
                    : BodyManager.get().equipZipper(player, stack);
            if (equipped) {
                return DispenseResult.success(stack);
            }
        }
        if (stack.is(TSFItems.ZIPPER)) {
            for (var entity : source.level().getEntitiesOfClass(Entity.class, new AABB(destination), BodyManager::emptyBody)) {
                if (BodyManager.get().equipBodyZipper(entity, stack)) {
                    return DispenseResult.success(stack);
                }
            }
        }
        return DispenseResult.failure();
    }
}
