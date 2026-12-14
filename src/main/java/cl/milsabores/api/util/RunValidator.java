package cl.milsabores.api.util;

public final class RunValidator {

    private RunValidator() {}

    public static boolean isValid(String run) {
        if (run == null) return false;

        run = run.toUpperCase(java.util.Locale.ROOT);

        if (!run.matches("[0-9]{6,8}[0-9K]")) return false;

        String body = run.substring(0, run.length() - 1);
        if (Long.parseLong(body) == 0) return false;

        char verifier = run.charAt(run.length() - 1);

        int sum = 0;
        int factor = 2;

        for (int i = body.length() - 1; i >= 0; i--) {
            sum += Character.getNumericValue(body.charAt(i)) * factor;
            factor = factor == 7 ? 2 : factor + 1;
        }

        int result = 11 - sum % 11;

        char expected = result == 11 ? '0'
                : result == 10 ? 'K'
                : Character.forDigit(result, 10);

        return verifier == expected;
    }
}