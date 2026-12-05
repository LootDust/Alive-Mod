package com.lootdust.alive.expression;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * Numeric expression tree.
 *
 * <p>Phase 0 walks the tree directly. Phase 1 will compile it into a flat
 * instruction array to avoid per-tick virtual dispatch.</p>
 */
public interface ValueExpr {
    Codec<ValueExpr> CODEC = Codec.lazyInitialized(() ->
            Codec.STRING.dispatch("type", ValueExpr::type, ValueExpr::codecFor));

    String type();

    double eval(ExprContext ctx);

    static MapCodec<? extends ValueExpr> codecFor(String type) {
        return switch (type) {
            case Constant.TYPE -> Constant.CODEC;
            case Var.TYPE -> Var.CODEC;
            case Add.TYPE -> Add.CODEC;
            case Sub.TYPE -> Sub.CODEC;
            case Mul.TYPE -> Mul.CODEC;
            case Div.TYPE -> Div.CODEC;
            case Clamp.TYPE -> Clamp.CODEC;
            case Gt.TYPE -> Gt.CODEC;
            case Lt.TYPE -> Lt.CODEC;
            case Select.TYPE -> Select.CODEC;
            default -> throw new IllegalArgumentException("Unknown value expression type: " + type);
        };
    }

    record Constant(double value) implements ValueExpr {
        public static final String TYPE = "alive:constant";
        public static final MapCodec<Constant> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                Codec.DOUBLE.fieldOf("value").forGetter(Constant::value)
        ).apply(instance, Constant::new));

        @Override
        public String type() {
            return TYPE;
        }

        @Override
        public double eval(ExprContext ctx) {
            return value;
        }
    }

    record Var(String name) implements ValueExpr {
        public static final String TYPE = "alive:var";
        public static final MapCodec<Var> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                Codec.STRING.fieldOf("name").forGetter(Var::name)
        ).apply(instance, Var::new));

        @Override
        public String type() {
            return TYPE;
        }

        @Override
        public double eval(ExprContext ctx) {
            return ctx.get(name);
        }
    }

    record Add(ValueExpr a, ValueExpr b) implements ValueExpr {
        public static final String TYPE = "alive:add";
        public static final MapCodec<Add> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                ValueExpr.CODEC.fieldOf("a").forGetter(Add::a),
                ValueExpr.CODEC.fieldOf("b").forGetter(Add::b)
        ).apply(instance, Add::new));

        @Override
        public String type() {
            return TYPE;
        }

        @Override
        public double eval(ExprContext ctx) {
            return a.eval(ctx) + b.eval(ctx);
        }
    }

    record Sub(ValueExpr a, ValueExpr b) implements ValueExpr {
        public static final String TYPE = "alive:sub";
        public static final MapCodec<Sub> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                ValueExpr.CODEC.fieldOf("a").forGetter(Sub::a),
                ValueExpr.CODEC.fieldOf("b").forGetter(Sub::b)
        ).apply(instance, Sub::new));

        @Override
        public String type() {
            return TYPE;
        }

        @Override
        public double eval(ExprContext ctx) {
            return a.eval(ctx) - b.eval(ctx);
        }
    }

    record Mul(ValueExpr a, ValueExpr b) implements ValueExpr {
        public static final String TYPE = "alive:mul";
        public static final MapCodec<Mul> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                ValueExpr.CODEC.fieldOf("a").forGetter(Mul::a),
                ValueExpr.CODEC.fieldOf("b").forGetter(Mul::b)
        ).apply(instance, Mul::new));

        @Override
        public String type() {
            return TYPE;
        }

        @Override
        public double eval(ExprContext ctx) {
            return a.eval(ctx) * b.eval(ctx);
        }
    }

    record Div(ValueExpr a, ValueExpr b) implements ValueExpr {
        public static final String TYPE = "alive:div";
        public static final MapCodec<Div> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                ValueExpr.CODEC.fieldOf("a").forGetter(Div::a),
                ValueExpr.CODEC.fieldOf("b").forGetter(Div::b)
        ).apply(instance, Div::new));

        @Override
        public String type() {
            return TYPE;
        }

        @Override
        public double eval(ExprContext ctx) {
            double divisor = b.eval(ctx);
            return divisor == 0.0D ? 0.0D : a.eval(ctx) / divisor;
        }
    }

    record Clamp(ValueExpr input, ValueExpr min, ValueExpr max) implements ValueExpr {
        public static final String TYPE = "alive:clamp";
        public static final MapCodec<Clamp> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                ValueExpr.CODEC.fieldOf("input").forGetter(Clamp::input),
                ValueExpr.CODEC.fieldOf("min").forGetter(Clamp::min),
                ValueExpr.CODEC.fieldOf("max").forGetter(Clamp::max)
        ).apply(instance, Clamp::new));

        @Override
        public String type() {
            return TYPE;
        }

        @Override
        public double eval(ExprContext ctx) {
            double low = min.eval(ctx);
            double high = max.eval(ctx);
            return Math.max(low, Math.min(high, input.eval(ctx)));
        }
    }

    record Gt(ValueExpr a, ValueExpr b) implements ValueExpr {
        public static final String TYPE = "alive:gt";
        public static final MapCodec<Gt> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                ValueExpr.CODEC.fieldOf("a").forGetter(Gt::a),
                ValueExpr.CODEC.fieldOf("b").forGetter(Gt::b)
        ).apply(instance, Gt::new));

        @Override
        public String type() {
            return TYPE;
        }

        @Override
        public double eval(ExprContext ctx) {
            return a.eval(ctx) > b.eval(ctx) ? 1.0D : 0.0D;
        }
    }

    record Lt(ValueExpr a, ValueExpr b) implements ValueExpr {
        public static final String TYPE = "alive:lt";
        public static final MapCodec<Lt> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                ValueExpr.CODEC.fieldOf("a").forGetter(Lt::a),
                ValueExpr.CODEC.fieldOf("b").forGetter(Lt::b)
        ).apply(instance, Lt::new));

        @Override
        public String type() {
            return TYPE;
        }

        @Override
        public double eval(ExprContext ctx) {
            return a.eval(ctx) < b.eval(ctx) ? 1.0D : 0.0D;
        }
    }

    record Select(ValueExpr condition, ValueExpr ifTrue, ValueExpr ifFalse) implements ValueExpr {
        public static final String TYPE = "alive:select";
        public static final MapCodec<Select> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                ValueExpr.CODEC.fieldOf("condition").forGetter(Select::condition),
                ValueExpr.CODEC.fieldOf("if_true").forGetter(Select::ifTrue),
                ValueExpr.CODEC.fieldOf("if_false").forGetter(Select::ifFalse)
        ).apply(instance, Select::new));

        @Override
        public String type() {
            return TYPE;
        }

        @Override
        public double eval(ExprContext ctx) {
            return condition.eval(ctx) != 0.0D ? ifTrue.eval(ctx) : ifFalse.eval(ctx);
        }
    }
}
