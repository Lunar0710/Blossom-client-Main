package dev.crystal.client.util;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Sums as typed into the chat: + - * / ^ %, brackets, and s (64), k, m after a number. NaN when it is no sum. */
public final class Calculator {

    private final String text;
    private int at;

    private Calculator(String text) { this.text = text; }

    public static double solve(String sum) {
        if (sum.length() > 256) return Double.NaN;
        Calculator c = new Calculator(sum.replace(" ", "").replace(',', '.').replace('×', '*').replace('x', '*').replace(':', '/').toLowerCase(java.util.Locale.ROOT));
        if (c.text.isEmpty()) return Double.NaN;
        double value = c.sum();
        return c.at == c.text.length() ? value : Double.NaN;
    }

    /** At most four decimals, none that are not needed. */
    public static String format(double value) {
        return BigDecimal.valueOf(value).setScale(4, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();
    }

    private boolean eat(char c) {
        if (at >= text.length() || text.charAt(at) != c) return false;
        at++;
        return true;
    }

    private double sum() {
        double value = product();
        while (true) {
            if (eat('+')) value += product();
            else if (eat('-')) value -= product();
            else return value;
        }
    }

    private double product() {
        double value = signed();
        while (true) {
            if (eat('*')) value *= signed();
            else if (eat('/')) value /= signed();
            else if (eat('%')) value %= signed();
            else return value;
        }
    }

    private double signed() {
        if (eat('-')) return -signed();
        if (eat('+')) return signed();
        double base = value();
        return eat('^') ? Math.pow(base, signed()) : base;
    }

    private double value() {
        double value;
        if (eat('(')) {
            value = sum();
            if (!eat(')')) return Double.NaN;
        } else {
            int from = at;
            while (at < text.length() && (Character.isDigit(text.charAt(at)) || text.charAt(at) == '.')) at++;
            try {
                value = Double.parseDouble(text.substring(from, at));
            } catch (NumberFormatException none) {
                return Double.NaN;
            }
        }
        if (eat('s')) value *= 64;
        else if (eat('k')) value *= 1000;
        else if (eat('m')) value *= 1_000_000;
        return value;
    }
}
