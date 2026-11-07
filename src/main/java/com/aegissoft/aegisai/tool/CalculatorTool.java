package com.aegissoft.aegisai.tool;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.util.concurrent.CompletableFuture;

public final class CalculatorTool implements Tool {
    private static final ToolDefinition DEFINITION = new ToolDefinition(
        "calculator",
        "Hassas matematiksel hesaplamaları tam doğrulukla çözen yerel hesaplayıcı.",
        "Built-in",
        "calculator 45345 * 9239"
    );

    @Override
    public ToolDefinition getDefinition() {
        return DEFINITION;
    }

    @Override
    public CompletableFuture<ToolResult> execute(String argument) {
        long start = System.currentTimeMillis();
        return CompletableFuture.supplyAsync(() -> {
            if (argument == null || argument.isBlank()) {
                return ToolResult.error("calculator", "İfade boş olamaz.", System.currentTimeMillis() - start);
            }
            try {
                String sanitized = argument.replace("x", "*").replace("X", "*").replace("×", "*").replace("÷", "/");
                BigDecimal res = evaluateExpression(sanitized);
                String formatted = res.stripTrailingZeros().toPlainString();
                return ToolResult.ok("calculator", argument.trim() + " = " + formatted, System.currentTimeMillis() - start);
            } catch (Exception e) {
                return ToolResult.error("calculator", "Hesaplama hatası: " + e.getMessage(), System.currentTimeMillis() - start);
            }
        });
    }

    public static BigDecimal evaluateExpression(String expr) {
        return new Parser(expr).parse();
    }

    private static class Parser {
        private final String str;
        private int pos = -1;
        private int ch;

        Parser(String str) {
            this.str = str;
            nextChar();
        }

        private void nextChar() {
            ch = (++pos < str.length()) ? str.charAt(pos) : -1;
        }

        private boolean eat(int charToEat) {
            while (ch == ' ') {
                nextChar();
            }
            if (ch == charToEat) {
                nextChar();
                return true;
            }
            return false;
        }

        BigDecimal parse() {
            BigDecimal x = parseExpression();
            if (pos < str.length()) {
                throw new IllegalArgumentException("Beklenmeyen karakter: " + (char) ch);
            }
            return x;
        }

        private BigDecimal parseExpression() {
            BigDecimal x = parseTerm();
            for (;;) {
                if (eat('+')) {
                    x = x.add(parseTerm(), MathContext.DECIMAL128);
                } else if (eat('-')) {
                    x = x.subtract(parseTerm(), MathContext.DECIMAL128);
                } else {
                    return x;
                }
            }
        }

        private BigDecimal parseTerm() {
            BigDecimal x = parseFactor();
            for (;;) {
                if (eat('*')) {
                    x = x.multiply(parseFactor(), MathContext.DECIMAL128);
                } else if (eat('/')) {
                    BigDecimal divisor = parseFactor();
                    if (divisor.compareTo(BigDecimal.ZERO) == 0) {
                        throw new ArithmeticException("Sıfıra bölme hatası.");
                    }
                    x = x.divide(divisor, 16, RoundingMode.HALF_UP);
                } else if (eat('%')) {
                    x = x.remainder(parseFactor(), MathContext.DECIMAL128);
                } else {
                    return x;
                }
            }
        }

        private BigDecimal parseFactor() {
            if (eat('+')) {
                return parseFactor();
            }
            if (eat('-')) {
                return parseFactor().negate();
            }

            BigDecimal x;
            int startPos = this.pos;
            if (eat('(')) {
                x = parseExpression();
                if (!eat(')')) {
                    throw new IllegalArgumentException("Eksik parantez kapama.");
                }
            } else if ((ch >= '0' && ch <= '9') || ch == '.') {
                while ((ch >= '0' && ch <= '9') || ch == '.') {
                    nextChar();
                }
                x = new BigDecimal(str.substring(startPos, this.pos));
            } else {
                throw new IllegalArgumentException("Beklenmeyen girdi: " + (char) ch);
            }

            if (eat('^')) {
                int exp = parseFactor().intValueExact();
                x = x.pow(exp, MathContext.DECIMAL128);
            }

            return x;
        }
    }
}
