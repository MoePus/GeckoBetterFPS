package com.moepus.gbf.molang.compiler;

import com.moepus.gbf.molang.compiler.node.ConstantAstNode;
import software.bernie.geckolib.loading.math.MathValue;
import software.bernie.geckolib.loading.math.value.Constant;

/**
 * Converts GeckoLib's interpreted value tree to an optimized AST and emits JVM bytecode for it.
 */
public final class MolangCompiler {
    private MolangCompiler() {
    }

    public static MathValue compile(MathValue value) {
        try {
            CompiledAst converted = MathValueToAst.convert(value);
            AstNode optimized = AstOptimizer.optimize(converted.root());

            if (optimized instanceof ConstantAstNode constant) {
                return new Constant(constant.value());
            }

            return BytecodeGen.compile(new CompiledAst(optimized, converted.references()));
        } catch (Exception | LinkageError ignored) {
            return value;
        }
    }
}
