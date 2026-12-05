package icu.tatyrealms.tatykefei.network;

import icu.tatyrealms.tatykefei.TSF;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.ItemStack;

/** 展示架食物槽的放入、取出与状态同步。 */
public record BodyDisplayFoodPayload(BlockPos pos, int operation, int amount, ItemStack stack)
        implements CustomPacketPayload {
    public static final int INSERT = 0;
    public static final int EXTRACT = 1;
    public static final int SYNC = 2;
    public static final Type<BodyDisplayFoodPayload> TYPE = new Type<>(TSF.id("body_display_food"));
    public static final StreamCodec<RegistryFriendlyByteBuf, BodyDisplayFoodPayload> CODEC = CustomPacketPayload.codec(
            (payload, buffer) -> {
                buffer.writeBlockPos(payload.pos());
                buffer.writeByte(payload.operation());
                buffer.writeVarInt(payload.amount());
                ItemStack.OPTIONAL_STREAM_CODEC.encode(buffer, payload.stack());
            }, buffer -> new BodyDisplayFoodPayload(buffer.readBlockPos(), buffer.readUnsignedByte(),
                    buffer.readVarInt(), ItemStack.OPTIONAL_STREAM_CODEC.decode(buffer)));

    public static BodyDisplayFoodPayload insert(BlockPos pos, int amount) {
        return new BodyDisplayFoodPayload(pos, INSERT, amount, ItemStack.EMPTY);
    }

    public static BodyDisplayFoodPayload extract(BlockPos pos, int amount) {
        return new BodyDisplayFoodPayload(pos, EXTRACT, amount, ItemStack.EMPTY);
    }

    public static BodyDisplayFoodPayload sync(BlockPos pos, ItemStack stack) {
        return new BodyDisplayFoodPayload(pos, SYNC, 0, stack);
    }

    @Override
    public Type<BodyDisplayFoodPayload> type() {
        return TYPE;
    }
}
