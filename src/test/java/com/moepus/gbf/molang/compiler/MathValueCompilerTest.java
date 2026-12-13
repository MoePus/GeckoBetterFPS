package com.moepus.gbf.molang.compiler;

import com.moepus.gbf.molang.compiler.node.BinaryAstNode;
import com.moepus.gbf.molang.compiler.node.ConstantAstNode;
import com.moepus.gbf.molang.compiler.node.ReferenceAstNode;
import org.junit.jupiter.api.Test;
import software.bernie.geckolib.loading.math.MathParser;
import software.bernie.geckolib.loading.math.MathValue;
import software.bernie.geckolib.loading.math.Operator;
import software.bernie.geckolib.loading.math.value.Calculation;
import software.bernie.geckolib.loading.math.value.Constant;
import software.bernie.geckolib.loading.math.value.Ternary;
import software.bernie.geckolib.loading.math.value.Variable;
import software.bernie.geckolib.loading.math.value.VariableAssignment;

import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MathValueCompilerTest {
    @Test
    void sharesGeneratedClassesWithoutSharingReferences() {
        Variable first = new Variable("first", 2);
        Variable second = new Variable("second", 5);
        MathValue firstCompiled = MolangCompiler.compile(addOne(first));
        MathValue secondCompiled = MolangCompiler.compile(addOne(second));

        assertSame(firstCompiled.getClass(), secondCompiled.getClass());
        assertEquals(3, firstCompiled.get());
        assertEquals(6, secondCompiled.get());
        first.set(10);
        second.set(20);
        assertEquals(11, firstCompiled.get());
        assertEquals(21, secondCompiled.get());
    }

    @Test
    void parserTreesMatchTheInterpreter() {
        String[] expressions = {
                "(1 + 2) * 3", "!1", "math.min(3, 2)", "math.clamp(5, 0, 10)",
                "math.lerp(2, 6, 0.25)", "math.sin(90)", "5 / 0", "5 % 0", "1 == 1.000001"
        };

        for (String expression : expressions) {
            assertEquivalent(MathParser.compileMolang(expression));
        }
    }

    @Test
    void immutableExpressionsFoldToConstants() {
        MathValue interpreted = MathParser.compileMolang("math.pi + 1.5 * 2 + 0.25");
        MathValue compiled = MolangCompiler.compile(interpreted);

        assertInstanceOf(Constant.class, compiled);
        assertSameDouble(interpreted.get(), compiled.get());
    }

    @Test
    void combinesAdjacentConstantMultipliers() {
        AstNode radians = new BinaryAstNode(BinaryAstNode.BinaryOp.MUL,
                new ConstantAstNode(1.0 / 180.0), new ConstantAstNode((float)Math.PI));
        AstNode degrees = new BinaryAstNode(BinaryAstNode.BinaryOp.MUL,
                new ReferenceAstNode(0), new ConstantAstNode(180.0));

        assertEquals(new BinaryAstNode(BinaryAstNode.BinaryOp.MUL,
                        new ReferenceAstNode(0), new ConstantAstNode((double)(float)Math.PI)),
                AstOptimizer.optimize(new BinaryAstNode(BinaryAstNode.BinaryOp.MUL, degrees, radians)));
    }

    @Test
    void allOperatorsMatchGeckoLibSemantics() {
        Operator[] operators = {
                Operator.ADD, Operator.SUB, Operator.MUL, Operator.DIV, Operator.MOD, Operator.POW,
                Operator.AND, Operator.OR, Operator.LT, Operator.LTE, Operator.GT, Operator.GTE,
                Operator.EQUAL, Operator.NOT_EQUAL
        };

        for (Operator operator : operators) {
            assertEquivalent(calculation(operator, 5, 2));
        }
        assertEquivalent(calculation(Operator.DIV, 5, 0));
        assertEquivalent(calculation(Operator.MOD, 5, 0));
    }

    @Test
    void repeatedReferencesAreEvaluatedRepeatedly() {
        AtomicInteger calls = new AtomicInteger();
        Variable variable = new Variable("query.dynamic", calls::incrementAndGet);
        MathValue compiled = MolangCompiler.compile(new Calculation(Operator.ADD, variable, variable));

        calls.set(0);
        assertEquals(3, compiled.get());
        assertEquals(2, calls.get());
    }

    @Test
    void logicalOperatorsShortCircuitAndNormalizeTheRightOperand() {
        Variable left = new Variable("left", 0);
        CountingValue right = new CountingValue(-3);
        Calculation andExpression = new Calculation(Operator.AND, left, right);
        Calculation orExpression = new Calculation(Operator.OR, left, right);
        MathValue and = MolangCompiler.compile(andExpression);
        MathValue or = MolangCompiler.compile(orExpression);
        assertNotSame(andExpression, and);
        assertNotSame(orExpression, or);

        assertEquals(0, and.get());
        assertEquals(0, right.calls);
        assertEquals(1, or.get());
        assertEquals(1, right.calls);

        left.set(2);
        assertEquals(1, or.get());
        assertEquals(1, right.calls);
        assertEquals(1, and.get());
        assertEquals(2, right.calls);
    }

    @Test
    void ternaryEvaluatesOnlyTheSelectedBranch() {
        Variable condition = new Variable("condition", 1);
        CountingValue ifTrue = new CountingValue(4);
        CountingValue ifFalse = new CountingValue(8);
        MathValue compiled = MolangCompiler.compile(new Ternary(condition, ifTrue, ifFalse));

        assertEquals(4, compiled.get());
        assertEquals(1, ifTrue.calls);
        assertEquals(0, ifFalse.calls);
        condition.set(0);
        assertEquals(8, compiled.get());
        assertEquals(1, ifFalse.calls);
    }

    @Test
    void sideEffectNodesDelegateToTheInterpreter() {
        Variable variable = new Variable("assigned", 1);
        MathValue compiled = MolangCompiler.compile(new VariableAssignment(variable, new Constant(7)));

        assertEquals(0, compiled.get());
        assertEquals(7, variable.get());
    }

    private static Calculation addOne(Variable variable) {
        return new Calculation(Operator.ADD, variable, new Constant(1));
    }

    private static Calculation calculation(Operator operator, double left, double right) {
        return new Calculation(operator, new Variable("left", left), new Variable("right", right));
    }

    private static void assertEquivalent(MathValue interpreted) {
        MathValue compiled = MolangCompiler.compile(interpreted);
        assertNotSame(interpreted, compiled);
        assertSameDouble(interpreted.get(), compiled.get());
    }

    private static void assertSameDouble(double expected, double actual) {
        if (Double.isNaN(expected)) {
            assertTrue(Double.isNaN(actual));
        } else {
            assertFalse(Double.isNaN(actual));
            assertEquals(Double.doubleToRawLongBits(expected), Double.doubleToRawLongBits(actual));
        }
    }

    private static final class CountingValue implements MathValue {
        private final double value;
        private int calls;

        private CountingValue(double value) {
            this.value = value;
        }

        @Override
        public double get() {
            this.calls++;
            return this.value;
        }
    }
}
