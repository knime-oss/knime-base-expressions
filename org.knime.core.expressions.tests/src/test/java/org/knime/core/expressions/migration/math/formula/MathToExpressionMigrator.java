/*
 * ------------------------------------------------------------------------
 *
 *  Copyright by KNIME AG, Zurich, Switzerland
 *  Website: http://www.knime.com; Email: contact@knime.com
 *
 *  This program is free software; you can redistribute it and/or modify
 *  it under the terms of the GNU General Public License, Version 3, as
 *  published by the Free Software Foundation.
 *
 *  This program is distributed in the hope that it will be useful, but
 *  WITHOUT ANY WARRANTY; without even the implied warranty of
 *  MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 *  GNU General Public License for more details.
 *
 *  You should have received a copy of the GNU General Public License
 *  along with this program; if not, see <http://www.gnu.org/licenses>.
 *
 *  Additional permission under GNU GPL version 3 section 7:
 *
 *  KNIME interoperates with ECLIPSE solely via ECLIPSE's plug-in APIs.
 *  Hence, KNIME and ECLIPSE are both independent programs and are not
 *  derived from each other. Should, however, the interpretation of the
 *  GNU GPL Version 3 ("License") under any applicable laws result in
 *  KNIME and ECLIPSE being a combined program, KNIME AG herewith grants
 *  you the additional permission to use and propagate KNIME together with
 *  ECLIPSE with only the license terms in place for ECLIPSE applying to
 *  ECLIPSE and the GNU GPL Version 3 applying for KNIME, provided the
 *  license terms of ECLIPSE themselves allow for the respective use and
 *  propagation of ECLIPSE together with KNIME.
 *
 *  Additional permission relating to nodes for KNIME that extend the Node
 *  Extension (and in particular that are based on subclasses of NodeModel,
 *  NodeDialog, and NodeView) and that only interoperate with KNIME through
 *  standard APIs ("Nodes"):
 *  Nodes are deemed to be separate and independent programs and to not be
 *  covered works.  Notwithstanding anything to the contrary in the
 *  License, the License does not apply to Nodes, you are not required to
 *  license Nodes under the License, and you are granted a license to
 *  prepare and propagate Nodes, in each case even if such Nodes are
 *  propagated with or for interoperation with KNIME.  The owner of a Node
 *  may freely choose the license terms applicable to such Node, including
 *  when such Node is propagated with or for interoperation with KNIME.
 * ---------------------------------------------------------------------
 *
 * History
 *   9 Apr 2026 (anina.spaeth): created
 */
package org.knime.core.expressions.migration.math.formula;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.knime.core.expressions.ExpressionCompileException;
import org.knime.core.expressions.Expressions;
import org.knime.core.expressions.ReturnResult;

/**
 *
 * @author Anina Späth, KNIME GmbH, Konstanz, Germany
 */
public final class MathToExpressionMigrator {
    private static final Pattern FLOW_VAR_PATTERN = Pattern.compile("\\$\\$\\{([^}]+)\\}\\$\\$");

    private static final Pattern COLUMN_PATTERN = Pattern.compile("(?<!\\$)\\$([^\\[$]+)\\$");

    private static final Pattern ROW_INDEX_PATTERN = Pattern.compile("\\$\\$ROWINDEX\\$\\$");

    private static final Map<String, String> JEP_TO_KNIME_COL_AGGREGATIONS =
        Map.of("COL_MIN", "COLUMN_MIN", "COL_MAX", "COLUMN_MAX", "COL_MEAN", "COLUMN_AVERAGE", "COL_MEDIAN",
            "COLUMN_MEDIAN", "COL_SUM", "COLUMN_SUM", "COL_STDDEV", "COLUMN_STDDEV", "COL_VAR", "COLUMN_VARIANCE");

    private static final Pattern COL_AGG_PATTERN = Pattern.compile("\\b(COL_[A-Z_]+)\\(\\$([^$]+)\\$\\)");

    private static final Pattern IS_INFINITE_PATTERN =
        Pattern.compile("\\bisInfinite\\(([^()]*(?:\\([^()]*(?:\\([^()]*\\)[^()]*)*\\)[^()]*)*)\\)");

    private static final Pattern LOGICAL_NOT_PATTERN = Pattern.compile("!(?!=)");

    private static final Pattern UNARY_PLUS_PATTERN = Pattern.compile("(^|[(,+*\\-\\/><=!^])\\s*\\+(?=[\\w$\\(\"])");

    private static final Pattern ISNAN_PATTERN = Pattern
        .compile("\\bis_nan\\(([^()]*(?:\\([^()]*(?:\\([^()]*\\)[^()]*)*\\)[^()]*)*)\\)(?:\\s*(==|!=)\\s*([01])\\b)?");

    private static final Pattern QUOTED_STRING_PATTERN = Pattern.compile("\"[^\"\\\\]*(?:\\\\.[^\"\\\\]*)*\"");

    private static final Pattern MATH_PI_PATTERN = Pattern.compile("\\bpi\\b");

    private static final Pattern MATH_E_PATTERN = Pattern.compile("\\be\\b");

    private static final Pattern LOGICAL_BINARY_OP_PATTERN = Pattern.compile("\\s*(&&|\\|\\|)\\s*");

    private static final Pattern BETWEEN_START_PATTERN = Pattern.compile("\\bbetween\\(");

    private static final Map<String, String> JEP_TO_KNIME_PREFIX_FUNCTIONS =
        Map.of("log", "log10", "signum", "sign", "roundHalfUp", "roundhalfup", "roundHalfDown", "roundhalfdown",
            "max_in_args", "max", "min_in_args", "min", "isNaN", "is_nan", "binom", "binomial");

    //TODO: add colMin(), colMax(), ROWCOUNT, and random() once implemented in Expressions

    private MathToExpressionMigrator() {
    }

    /**
     * the main method to migrate a mathFunction node to an Expression node. It applies the necessary pattern
     * replacements and mappings to convert the syntax and functions from mathFunction to Expression syntax.
     *
     * @param mathExpression the input expression in mathFunction syntax that needs to be migrated to Expression syntax
     * @return the migrated expression in Expression syntax, or a failure if the input is null or blank
     */
    public static ReturnResult<String> migrateExpression(final String mathExpression) {
        if (mathExpression == null || mathExpression.isBlank()) {
            return ReturnResult.failure("Expression is null or blank");
        }

        if (mathExpression.matches(".*\\bcolMin\\s*\\(.*") || mathExpression.matches(".*\\bcolMax\\s*\\(.*")) {
            return ReturnResult.failure("colMin() and colMax() are not available in the Expression node.");
        }
        if (mathExpression.contains("$$ROWCOUNT$$")) {
            return ReturnResult.failure("$$ROWCOUNT$$ is not available in the Expression node.");
        }
        if (mathExpression.matches(".*(?<!\\$)\\bROWCOUNT\\b(?!\\$).*")) {
            return ReturnResult.failure(
                "ROWCOUNT is not available in the Expression node. Use the Row Filter or a dedicated node instead.");
        }
        if (mathExpression.matches(".*\\brand\\s*\\(.*")) {
            return ReturnResult
                .failure("rand() is not available in the Expression node. Use column-level random functions instead.");
        }

        String result = mathExpression;

        if (result.contains("$$ROWINDEX$$")) {
            result = ROW_INDEX_PATTERN.matcher(result).replaceAll("\\$[ROW_INDEX]");
        }

        if (result.contains("COL_")) {
            result = COL_AGG_PATTERN.matcher(result)
                .replaceAll(m -> JEP_TO_KNIME_COL_AGGREGATIONS.get(m.group(1)) + "(\"" + m.group(2) + "\")");
        }

        if (result.contains("$${")) {
            result = applyPatternReplacement(result, FLOW_VAR_PATTERN, "$$[\"%s\"]");
        }

        if (result.contains("$")) {
            result = applyPatternReplacement(result, COLUMN_PATTERN, "$[\"%s\"]");
        }

        if (result.contains("isInfinite(")) {
            result = IS_INFINITE_PATTERN.matcher(result).replaceAll(
                m -> Matcher.quoteReplacement("(" + m.group(1) + " == INFINITY or " + m.group(1) + " == -INFINITY)"));
        }

        boolean hasMinMaxArgs =
            mathExpression.matches(".*\\bmax_in_args\\s*\\(.*") || mathExpression.matches(".*\\bmin_in_args\\s*\\(.*");

        if (result.contains("between")) {
            result = replaceBetween(result);
        }

        result = applyMappings(result);

        if (hasMinMaxArgs) {
            result +=
                " # NOTE: max/min propagate NaN; the original max_in_args/min_in_args silently skipped NaN values";
        }

        try {
            Expressions.parse(result);
        } catch (ExpressionCompileException e) {
            return ReturnResult.failure("Cannot migrate expression: " + e.getMessage());
        }

        return ReturnResult.success(result);
    }

    private static String replaceBetween(final String expr) {
        Matcher m = BETWEEN_START_PATTERN.matcher(expr);
        StringBuilder sb = new StringBuilder();
        int lastEnd = 0;
        while (m.find(lastEnd)) {
            sb.append(expr, lastEnd, m.start());
            List<String> args = new ArrayList<>();
            int depth = 1, argStart = m.end(), i = m.end();
            for (; i < expr.length() && depth > 0; i++) {
                char c = expr.charAt(i);
                if (c == '(') {
                    depth++;
                } else if (c == ')') {
                    if (--depth == 0) {
                        args.add(expr.substring(argStart, i).strip());
                    }
                } else if (c == ',' && depth == 1) {
                    args.add(expr.substring(argStart, i).strip());
                    argStart = i + 1;
                }
            }
            lastEnd = i;
            sb.append(args.size() == 3
                ? String.format("if(is_nan(%s) or is_nan(%s) or is_nan(%s), NaN, if(%s < %s and %s < %s, 1, 0))",
                    args.get(0), args.get(1), args.get(2), args.get(0), args.get(1), args.get(1), args.get(2))
                : expr.substring(m.start(), lastEnd));
        }
        return sb.append(expr, lastEnd, expr.length()).toString();
    }

    //Method for flow- and column pattern
    private static String applyPatternReplacement(final String expr, final Pattern pattern,
        final String replacementTemplate) {
        Matcher matcher = pattern.matcher(expr);
        StringBuffer sb = new StringBuffer();

        while (matcher.find()) {
            String captured = matcher.group(1).replace("\"", "\\\"");
            String replacement = String.format(replacementTemplate, captured);
            matcher.appendReplacement(sb, Matcher.quoteReplacement(replacement));
        }
        matcher.appendTail(sb);

        return sb.toString();
    }

    private static String applyMappings(final String expr) {
        List<String> quotedParts = new ArrayList<>();
        String result = QUOTED_STRING_PATTERN.matcher(expr).replaceAll(m -> {
            quotedParts.add(m.group());
            return "\u0000" + (quotedParts.size() - 1) + "\u0000";
        });

        result = UNARY_PLUS_PATTERN.matcher(result).replaceAll("$1");
        result = result.replace("^", "**");
        result = LOGICAL_BINARY_OP_PATTERN.matcher(result).replaceAll(m -> "&&".equals(m.group(1)) ? " and " : " or ");
        for (Map.Entry<String, String> mapping : JEP_TO_KNIME_PREFIX_FUNCTIONS.entrySet()) {
            result = result.replaceAll("\\b" + Pattern.quote(mapping.getKey()) + "(?=\\s*\\()",
                Matcher.quoteReplacement(mapping.getValue()));
        }
        result = MATH_PI_PATTERN.matcher(result).replaceAll("PI");
        result = MATH_E_PATTERN.matcher(result).replaceAll("E");
        result = LOGICAL_NOT_PATTERN.matcher(result).replaceAll("not ");
        result = ISNAN_PATTERN.matcher(result)
            .replaceAll(m -> Matcher.quoteReplacement("is_nan("
                + (m.group(1).matches("-?\\d+") ? m.group(1) + ".0" : m.group(1)) + ")"
                + (m.group(2) != null ? " " + m.group(2) + " " + ("1".equals(m.group(3)) ? "TRUE" : "FALSE") : "")));
        result = result.replaceAll("(TRUE|FALSE)\\.0\\b", "$1");

        for (int i = 0; i < quotedParts.size(); i++) {
            result = result.replace("\u0000" + i + "\u0000", quotedParts.get(i));
        }
        return result;
    }

}
