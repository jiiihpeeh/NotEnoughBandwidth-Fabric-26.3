package cn.ussshenzhou.notenoughbandwidth.mixin;

import cn.ussshenzhou.notenoughbandwidth.stat.ChunkPacketBreakdown;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.game.ClientboundLightUpdatePacketData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//#if MC>=260300
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
//#endif

@Mixin(ClientboundLightUpdatePacketData.class)
public abstract class LightDataWriteMixin {

    //#if MC>=260300
    // 26.3 replaced write(FriendlyByteBuf) with a StreamCodec. Wrap it after
    // the static field is initialised to keep the light-data byte accounting.
    @Shadow
    @Final
    @Mutable
    public static StreamCodec<ByteBuf, ClientboundLightUpdatePacketData> STREAM_CODEC;


    @Inject(method = "<clinit>", at = @At(
            value = "FIELD",
            target = "Lnet/minecraft/network/protocol/game/ClientboundLightUpdatePacketData;STREAM_CODEC:Lnet/minecraft/network/codec/StreamCodec;",
            shift = At.Shift.AFTER))
    private static void nebWrapCodec(CallbackInfo ci) {
        StreamCodec<ByteBuf, ClientboundLightUpdatePacketData> original = STREAM_CODEC;
        STREAM_CODEC = StreamCodec.of((buf, value) -> {
            int start = buf.writerIndex();
            original.encode(buf, value);
            ChunkPacketBreakdown.recordLightData(buf.writerIndex() - start);
        }, original);
    }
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
    //$$         ChunkPacketBreakdown.recordLightData(buf.writerIndex() - start);
    //$$     }
    //$$ }
    //#endif
}
