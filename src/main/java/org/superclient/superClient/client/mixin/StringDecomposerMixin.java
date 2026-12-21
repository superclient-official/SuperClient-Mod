package org.superclient.superClient.client.mixin;

import net.minecraft.util.StringDecomposer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.superclient.superClient.client.managers.ModuleManager;
import org.superclient.superClient.client.modules.Module;
import org.superclient.superClient.client.modules.utility.NameProtect;

@Mixin(StringDecomposer.class)
public abstract class StringDecomposerMixin {
    @ModifyArg(at = @At(value = "INVOKE",
            target = "Lnet/minecraft/util/StringDecomposer;iterateFormatted(Ljava/lang/String;ILnet/minecraft/network/chat/Style;Lnet/minecraft/network/chat/Style;Lnet/minecraft/util/FormattedCharSink;)Z",
            ordinal = 0),
            method = "iterateFormatted(Ljava/lang/String;ILnet/minecraft/network/chat/Style;Lnet/minecraft/util/FormattedCharSink;)Z",
            index = 0)
    private static String superclient$adjustText(String text) {
        Module module = ModuleManager.get("NameProtect");
        if (module instanceof NameProtect nameProtect && nameProtect.isEnabled()) {
            return nameProtect.replaceName(text);
        }
        return text;
    }
}
