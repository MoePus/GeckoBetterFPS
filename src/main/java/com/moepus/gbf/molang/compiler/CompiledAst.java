package com.moepus.gbf.molang.compiler;

import software.bernie.geckolib.loading.math.MathValue;

import java.util.List;

record CompiledAst(AstNode root, List<MathValue> references) {
}
