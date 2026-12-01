package cn.ussshenzhou.notenoughbandwidth.mixin;

import cn.ussshenzhou.notenoughbandwidth.stat.ChunkPacketBreakdown;
//#if MC>=12005
import net.minecraft.network.RegistryFriendlyByteBuf;
//#else
//$$ import net.minecraft.network.FriendlyByteBuf;
//#endif
import net.minecraft.network.protocol.game.ClientboundLevelChunkPacketData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//#if MC>=260300
import net.minecraft.network.codec.StreamCodec;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
//#endif

@Mixin(ClientboundLevelChunkPacketData.class)
public abstract class ChunkDataWriteMixin {

    //#if MC>=260300
    // 26.3 replaced write(FriendlyByteBuf) with a StreamCodec. Wrap the codec
    // right after the static field is initialised so the byte accounting below
    // still sees every encoded chunk-data payload (packet send + cache writes).
    @Shadow
    @Final
    @Mutable
    public static StreamCodec<RegistryFriendlyByteBuf, ClientboundLevelChunkPacketData> STREAM_CODEC;


    @Inject(method = "<clinit>", at = @At(
            value = "FIELD",
            target = "Lnet/minecraft/network/protocol/game/ClientboundLevelChunkPacketData;STREAM_CODEC:Lnet/minecraft/network/codec/StreamCodec;",
            shift = At.Shift.AFTER))
    private static void nebWrapCodec(CallbackInfo ci) {
        StreamCodec<RegistryFriendlyByteBuf, ClientboundLevelChunkPacketData> original = STREAM_CODEC;
        STREAM_CODEC = StreamCodec.of((buf, value) -> {
            int start = buf.writerIndex();
            original.encode(buf, value);
            ChunkPacketBreakdown.recordChunkData(buf.writerIndex() - start);
        }, original);
    }
    //#elseif MC>=12005
    //$$ @Unique
    //$$ private static final ThreadLocal<Integer> NEB_WRITE_START_IDX = new ThreadLocal<>();
    //$$
    //$$ @Inject(method = "write", at = @At("HEAD"))
    //$$ private void nebCaptureStart(RegistryFriendlyByteBuf buf, CallbackInfo ci) {
    //$$     NEB_WRITE_START_IDX.set(buf.writerIndex());
    //$$ }
    //$$
    //$$ @Inject(method = "write", at = @At("TAIL"))
    //$$ private void nebRecordSize(RegistryFriendlyByteBuf buf, CallbackInfo ci) {
    //$$     Integer start = NEB_WRITE_START_IDX.get();
    //$$     if (start != null) {
    //$$         ChunkPacketBreakdown.recordChunkData(buf.writerIndex() - start);
    //$$     }
    //$$ }
    //#else
    //$$ @Unique
    //$$ private static final ThreadLocal<Integer> NEB_WRITE_START_IDX = new ThreadLocal<>();
    //$$
    //$$ @Inject(method = "write", at = @At("HEAD"))
    //$$ private void nebCaptureStart(FriendlyByteBuf buf, CallbackInfo ci) {
    //$$     NEB_WRITE_START_IDX.set(buf.writerIndex());
    //$$ }
    //$$
    //$$ @Inject(method = "write", at = @At("TAIL"))
    //$$ private void nebRecordSize(FriendlyByteBuf buf, CallbackInfo ci) {
    //$$     Integer start = NEB_WRITE_START_IDX.get();
    //$$     if (start != null) {
    //$$         ChunkPacketBreakdown.recordChunkData(buf.writerIndex() - start);
    //$$     }
    //$$ }
    //#endif
}
