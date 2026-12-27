package nl.requios.effortlessbuilding.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderBuffers;
import net.minecraft.client.renderer.state.LevelRenderState;
import nl.requios.effortlessbuilding.render.RenderHandler;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Draws previews right after the entities. Fabric API has no event for this on 1.21.9, only from 1.21.10 on. */
@Mixin(LevelRenderer.class)
public class MixinLevelRenderer {
    @Shadow @Final private RenderBuffers renderBuffers;
    @Shadow @Final private LevelRenderState levelRenderState;

    // The body of the main pass, a lambda in addMainPass
    @Inject(method = "method_62214", at = @At(value = "INVOKE_STRING",
            target = "Lnet/minecraft/util/profiling/ProfilerFiller;popPush(Ljava/lang/String;)V", args = "ldc=debug"))
    private void effortlessbuilding$afterEntities(CallbackInfo ci) {
        var camPos = levelRenderState.cameraRenderState.pos;
        RenderHandler.onRenderLevel(new PoseStack(), renderBuffers.bufferSource(), camPos.x, camPos.y, camPos.z);
    }
}
