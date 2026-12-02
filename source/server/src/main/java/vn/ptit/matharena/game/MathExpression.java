package vn.ptit.matharena.game;

/**
 * Small deterministic integer parser; never executes JavaScript or arbitrary
 * code.
 */
public final class MathExpression {
    private final String text;
    private int position, depth;

    private MathExpression(String expression) {
        text = expression.replace('×', '*').replace('÷', '/').replace('−', '-').replaceAll("\\s*=\\s*\\?\\s*$", "")
                .replaceAll("\\s+", "");
    }

    public static int evaluate(String expression) {
        if (expression == null || expression.length() > 2000)
            throw new IllegalArgumentException("Invalid expression length");
        MathExpression parser = new MathExpression(expression);
        long result = parser.expression();
        if (parser.position != parser.text.length() || result < Integer.MIN_VALUE || result > Integer.MAX_VALUE)
            throw new IllegalArgumentException("Invalid integer expression");
        return (int) result;
    }

    private long expression() {
        long value = term();
        while (has('+') || has('-')) {
            char op = text.charAt(position++);
            long right = term();
            value = op == '+' ? Math.addExact(value, right) : Math.subtractExact(value, right);
        }
        return value;
    }

    private long term() {
        long value = factor();
        while (has('*') || has('/')) {
            char op = text.charAt(position++);
            long right = factor();
            if (op == '*')
                value = Math.multiplyExact(value, right);
            else {
                if (right == 0 || value % right != 0 || (value == Long.MIN_VALUE && right == -1))
                    throw new IllegalArgumentException("Division must produce an integer");
                value /= right;
            }
        }
        return value;
    }

    private long factor() {
        if (++depth > 32)
            throw new IllegalArgumentException("Expression is too deeply nested");
        long value;
        if (has('+')) {
            position++;
            value = factor();
        } else if (has('-')) {
            position++;
            value = Math.negateExact(factor());
        } else if (has('(')) {
            position++;
            value = expression();
            if (!has(')'))
                throw new IllegalArgumentException("Missing parenthesis");
            position++;
        } else {
            int start = position;
            value = 0;
            while (position < text.length() && Character.isDigit(text.charAt(position))) {
                char digit = text.charAt(position++);
                if (digit < '0' || digit > '9')
                    throw new IllegalArgumentException("Invalid digit");
                value = Math.addExact(Math.multiplyExact(value, 10), digit - '0');
            }
            if (position == start)
                throw new IllegalArgumentException("Expected number");
        }
        depth--;
        return value;
    }

    private boolean has(char ch) {
        return position < text.length() && text.charAt(position) == ch;
    }
}
