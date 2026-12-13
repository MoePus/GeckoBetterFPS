package com.moepus.gbf.molang.compiler;

import com.moepus.gbf.molang.compiler.node.BinaryAstNode;
import com.moepus.gbf.molang.compiler.node.ConstantAstNode;
import com.moepus.gbf.molang.compiler.node.DelegateAstNode;
import com.moepus.gbf.molang.compiler.node.ReferenceAstNode;
import com.moepus.gbf.molang.compiler.node.TernaryAstNode;
import com.moepus.gbf.molang.compiler.node.UnaryAstNode;
import software.bernie.geckolib.loading.math.MathValue;
import software.bernie.geckolib.loading.math.Operator;
import software.bernie.geckolib.loading.math.function.MathFunction;
import software.bernie.geckolib.loading.math.value.BooleanNegate;
import software.bernie.geckolib.loading.math.value.Calculation;
import software.bernie.geckolib.loading.math.value.Constant;
import software.bernie.geckolib.loading.math.value.Group;
import software.bernie.geckolib.loading.math.value.Negative;
import software.bernie.geckolib.loading.math.value.Ternary;
import software.bernie.geckolib.loading.math.value.Variable;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

final class MathValueToAst {
    private static final Map<String, BinaryAstNode.BinaryOp> BINARY_OPERATIONS = Map.ofEntries(
            Map.entry("+", BinaryAstNode.BinaryOp.ADD),
            Map.entry("-", BinaryAstNode.BinaryOp.SUB),
            Map.entry("*", BinaryAstNode.BinaryOp.MUL),
            Map.entry("/", BinaryAstNode.BinaryOp.DIV),
            Map.entry("%", BinaryAstNode.BinaryOp.MOD),
            Map.entry("^", BinaryAstNode.BinaryOp.POW),
            Map.entry("<", BinaryAstNode.BinaryOp.LT),
            Map.entry("<=", BinaryAstNode.BinaryOp.LTE),
            Map.entry(">", BinaryAstNode.BinaryOp.GT),
            Map.entry(">=", BinaryAstNode.BinaryOp.GTE),
            Map.entry("==", BinaryAstNode.BinaryOp.EQ),
            Map.entry("!=", BinaryAstNode.BinaryOp.NE));

    private final Map<MathValue, AstNode> nodes = new IdentityHashMap<>();
    private final Map<MathValue, Integer> referenceIndexes = new IdentityHashMap<>();
    private final List<MathValue> references = new ArrayList<>();

    static CompiledAst convert(MathValue value) {
        MathValueToAst converter = new MathValueToAst();
        return new CompiledAst(converter.nodeFor(value), List.copyOf(converter.references));
    }

    private AstNode nodeFor(MathValue value) {
        return this.nodes.computeIfAbsent(value, this::createNode);
    }

    private AstNode createNode(MathValue value) {
        if (value instanceof Constant constant)
            return new ConstantAstNode(constant.value());
        if (value instanceof Variable)
            return new ReferenceAstNode(reference(value));
        if (value instanceof Calculation calculation)
            return calculationNode(calculation);
        if (value instanceof Negative negative)
            return new UnaryAstNode(UnaryAstNode.UnaryOp.NEGATE, nodeFor(negative.value()));
        if (value instanceof BooleanNegate negate)
            return new UnaryAstNode(UnaryAstNode.UnaryOp.BOOLEAN_NEGATE, nodeFor(negate.value()));
        if (value instanceof Ternary ternary)
            return new TernaryAstNode(nodeFor(ternary.condition()), nodeFor(ternary.trueValue()),
                    nodeFor(ternary.falseValue()));
        if (value instanceof Group group)
            return nodeFor(group.contents());
        if (value instanceof MathFunction function && !function.isMutable())
            return new ConstantAstNode(function.get());
        if (value instanceof MathFunction function)
            return functionNode(value, function);

        return new ReferenceAstNode(reference(value));
    }

    private AstNode calculationNode(Calculation calculation) {
        // GeckoLib short-circuits logical operators and normalizes their result to 0 or 1.
        if (calculation.operator() == Operator.AND || calculation.operator() == Operator.OR) {
            AstNode left = nodeFor(calculation.argA());
            AstNode zero = new ConstantAstNode(0);
            AstNode one = new ConstantAstNode(1);
            AstNode right = new TernaryAstNode(nodeFor(calculation.argB()), one, zero);
            return calculation.operator() == Operator.AND
                    ? new TernaryAstNode(left, right, zero)
                    : new TernaryAstNode(left, one, right);
        }

        BinaryAstNode.BinaryOp operation = BINARY_OPERATIONS.get(calculation.operator().symbol());
        if (operation == null)
            return new ReferenceAstNode(reference(calculation));

        return new BinaryAstNode(operation, nodeFor(calculation.argA()), nodeFor(calculation.argB()));
    }

    private AstNode functionNode(MathValue value, MathFunction function) {
        DelegateAstNode.DelegateOp operation = DelegateAstNode.DelegateOp.byName(function.getName());
        MathValue[] arguments = function.getArgs();
        if (operation == null || arguments.length < operation.minArgs())
            return new ReferenceAstNode(reference(value));

        AstNode[] compiledArguments = new AstNode[operation.minArgs()];
        for (int i = 0; i < compiledArguments.length; i++) {
            compiledArguments[i] = nodeFor(arguments[i]);
        }

        if (operation == DelegateAstNode.DelegateOp.SIN || operation == DelegateAstNode.DelegateOp.COS)
            compiledArguments[0] = radiansNode(compiledArguments[0]);

        return new DelegateAstNode(operation, compiledArguments);
    }

    private static AstNode radiansNode(AstNode degrees) {
        return new BinaryAstNode(BinaryAstNode.BinaryOp.MUL, degrees,
                new ConstantAstNode((double)((float)Math.PI / 180F)));
    }

    private int reference(MathValue value) {
        return this.referenceIndexes.computeIfAbsent(value, ignored -> {
            this.references.add(value);
            return this.references.size() - 1;
        });
    }
}
