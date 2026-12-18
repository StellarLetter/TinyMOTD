package me.stellarletter.tinymotd.mixin;

import me.stellarletter.tinymotd.TinyMOTD;
import net.minecraft.network.protocol.status.ServerStatus;
import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 在 {@code MinecraftServer#getStatus()} 返回前替换 status.description。
 *
 * <p>26.4 的服务端在每次列表 Ping 时调用 {@code getStatus()}，把结果传给
 * {@code ServerStatusPacketListenerImpl}；因此在这里改 description 可以保留
 * 原版生成的人数/版本/favicon/安全聊天/contact 字段，同时每次 Ping 都能重新
 * 随机选择一套 MOTD。</p>
 */
@Mixin(MinecraftServer.class)
public abstract class MinecraftServerMixin {

    @Inject(method = "getStatus()Lnet/minecraft/network/protocol/status/ServerStatus;",
            at = @At("RETURN"), cancellable = true)
    private void tinymotd$applyStatus(CallbackInfoReturnable<ServerStatus> cir) {
        ServerStatus original = cir.getReturnValue();
        ServerStatus modified = TinyMOTD.applyStatus(original);
        if (modified != original) {
            cir.setReturnValue(modified);
        }
    }
}
