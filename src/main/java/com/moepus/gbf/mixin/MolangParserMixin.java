package com.moepus.gbf.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.moepus.gbf.molang.compiler.MolangCompiler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import software.bernie.geckolib.loading.math.MathParser;
import software.bernie.geckolib.loading.math.MathValue;

@Mixin(value = MathParser.class, remap = false)
public abstract class MolangParserMixin {
    @ModifyReturnValue(method = "parseJson", at = @At("RETURN"), remap = false)
    private static MathValue gbf$compileParsedValue(MathValue original) {
        return MolangCompiler.compile(original);
    }
}
