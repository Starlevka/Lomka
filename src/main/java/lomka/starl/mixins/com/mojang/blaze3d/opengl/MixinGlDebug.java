package lomka.starl.mixins.com.mojang.blaze3d.opengl;

import java.util.HexFormat;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Unique;

import com.mojang.blaze3d.opengl.GlDebug;

@Mixin(GlDebug.class)
public abstract class MixinGlDebug {

    @Unique
    private static final HexFormat UPPER_HEX_FORMAT = HexFormat.of().withUpperCase();

    /**
     * @author Lomka
     * @reason Use static HexFormat instance to avoid repeated allocations
     */
    @Overwrite
    private static String printUnknownToken(final int token) {
        return "Unknown (0x" + UPPER_HEX_FORMAT.toHexDigits(token) + ")";
    }
}
