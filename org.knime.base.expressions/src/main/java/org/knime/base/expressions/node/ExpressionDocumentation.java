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
 *   Mar 19, 2026 (adrian): created
 */
package org.knime.base.expressions.node;

import java.util.Collection;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import org.knime.core.expressions.ExpressionConstants;
import org.knime.core.expressions.NamedExpressionOperator;
import org.knime.core.expressions.OperatorDescription.Argument;
import org.knime.core.expressions.aggregations.BuiltInAggregations;
import org.knime.core.expressions.functions.BuiltInFunctions;

/**
 * Generates AI-ready documentation strings from the expression function catalog at runtime. Each method lazily computes
 * and caches its result since the catalog is immutable.
 *
 * @author Adrian Nembach, KNIME GmbH, Konstanz, Germany
 */
public final class ExpressionDocumentation {

    private static final Pattern PARAGRAPH_BREAK = Pattern.compile("\n\n");

    private static final String FUNCTIONS_DOCUMENTATION = createFunctionsDocumentation();

    private static final String AGGREGATIONS_DOCUMENTATION = createAggregationsDocumentation();

    private static final String DATE_TIME_DOCUMENTATION = createDateTimeDocumentation();

    private static final String CONSTANTS_DOCUMENTATION = createConstantsDocumentation();

    private ExpressionDocumentation() {
        // utility class
    }

    /**
     * Generates documentation for non-temporal built-in functions.
     *
     * @return the functions documentation string
     */
    public static String generateFunctionsDocumentation() {
        return FUNCTIONS_DOCUMENTATION;
    }

    private static String createFunctionsDocumentation() {
        var functions = BuiltInFunctions.BUILT_IN_FUNCTIONS.stream() //
            .filter(op -> !op.description().category().startsWith("Temporal")) //
            .toList();

        var sb = new StringBuilder();
        sb.append("# Available functions\n\n");
        sb.append("You can ONLY use these functions listed here:\n\n");
        sb.append("# Functions\n");
        sb.append(generateSubdocumentation(functions, "Function"));
        return sb.toString();
    }

    /**
     * Generates documentation for aggregation functions.
     *
     * @return the aggregations documentation string
     */
    public static String generateAggregationsDocumentation() {
        return AGGREGATIONS_DOCUMENTATION;
    }

    private static String createAggregationsDocumentation() {
        var sb = new StringBuilder();
        sb.append("# Column aggregations\n\n");
        sb.append(
            "The column argument is always required" + " and must be a column name formatted as a string literal.\n");
        sb.append("All other arguments are optional and have default values, which can be passed positionally\n");
        sb.append("or by their name in the format `argname=value`. Optional arguments must be literals.\n\n");
        sb.append("You can ONLY use these aggregations listed here:\n\n");
        sb.append(generateSubdocumentation(BuiltInAggregations.BUILT_IN_AGGREGATIONS, "Aggregation"));
        return sb.toString();
    }

    /**
     * Generates documentation for temporal (date/time) functions.
     *
     * @return the date/time documentation string
     */
    public static String generateDateTimeDocumentation() {
        return DATE_TIME_DOCUMENTATION;
    }

    private static String createDateTimeDocumentation() {
        var dateTimeFunctions = BuiltInFunctions.BUILT_IN_FUNCTIONS.stream() //
            .filter(op -> op.description().category().startsWith("Temporal")) //
            .toList();

        var sb = new StringBuilder();
        sb.append("""
                # Date&Time and Durations

                *Types* `LOCAL_DATE`, `LOCAL_TIME`, `LOCAL_DATE_TIME`, \
                `ZONED_DATE_TIME`; durations `DATE_DURATION`, `TIME_DURATION`.
                *Operators* `+ / -` date-time \u00b1 duration, duration \u00b1 duration; \
                `-` date-time \u2013 date-time \u2192 duration; `*` duration \u00d7 integer; \
                comparisons `< > <= >= = !=` (no ordering for `DATE_DURATION`, \
                no equality for `ZONED_DATE_TIME`).

                You can ONLY use these functions listed here:
                """);
        sb.append(generateSubdocumentation(dateTimeFunctions, "Date/Time Function"));
        return sb.toString();
    }

    /**
     * Generates documentation for expression constants.
     *
     * @return the constants documentation string
     */
    public static String generateConstantsDocumentation() {
        return CONSTANTS_DOCUMENTATION;
    }

    private static String createConstantsDocumentation() {
        var sb = new StringBuilder();
        sb.append("# Available constants:\n\n");
        for (var constant : ExpressionConstants.values()) {
            var description = llmDescriptionOfConstant(constant);
            description = description.isEmpty() ? "" : (" (" + description + ")");
            sb.append("* ").append(constant.name()).append(description).append("\n");
        }
        return sb.toString();
    }

    /** Data access reference documentation. */
    public static final String DATA_ACCESS_DOCUMENTATION = """
            # Accessing input data

            You are given a table of data where individual columns can be accessed \
            by `$["column name"]`. The previous row in a column
            can be accessed by `$["column name", -1]`, the row before that by \
            `$["column name", -2]`, and so on. The next row can be accessed
            by `$["column name", 1]`, the row after that by `$["column name", 2]`, and so on.

            Special information about rows is also available:
            * `$[ROW_NUMBER]` to get the current row number, starting at 1.
            * `$[ROW_INDEX]` to get the current row index, starting at 0.
            * `$[ROW_ID]` to get the RowID, which is a string such as "Row99". \
            Usually the first row has RowID "Row0",
              the second row "Row1" and so on.

            Additional configuration in terms of flow variables can be \
            accessed via $$["flow variable name"].""";

    /** Expression language reference documentation. */
    public static final String LANGUAGE_DOCUMENTATION = """
            There should not be any assignments, lambdas or control structures in an expression. \
            You cannot use ternary or inline if statements.

            # Available operators

            You can use the logical operators "and", "or" and "not", as well as \
            arithmetic operators +, -, *, /, // (integer division), %, ** (exponentiation), \
            and comparison operators = (or ==), !=, <, >, <=, >=.
            Strings can be concatenated via the + operator and other types automatically \
            convert to string if they are added to a string with +.\s

            The ?? operator is known as the MISSING fallback operator. It compares two \
            operands and returns the first one that is not `MISSING`.""";

    private static String llmDescriptionOfConstant(final ExpressionConstants constant) {
        return switch (constant) {
            case NaN -> "Not a number, e.g. as a result of division by zero";
            case MIN_INTEGER -> "Smallest integer representable by this computer";
            case MAX_INTEGER -> "Largest integer";
            case MIN_FLOAT -> "Smallest float";
            case MAX_FLOAT -> "Largest float";
            case TINY_FLOAT -> "Smallest positive float";
            default -> "";
        };
    }

    private static String generateSubdocumentation(final Collection<? extends NamedExpressionOperator> operators,
        final String typeName) {
        StringBuilder sb = new StringBuilder();

        for (var operator : operators) {
            sb.append("").append("\n");
            sb.append("## " + typeName + " `" + operator.name() + "("
                + operator.description().arguments().stream().map(Argument::name).collect(Collectors.joining(", "))
                + ")`\n");
            sb.append("### Arguments\n");
            for (var arg : operator.description().arguments()) {
                sb.append("- " + arg.name() + " [" + arg.type() + "]: " + arg.description().replace("\n", " ") + "\n");
            }
            sb.append("### Returns\n");
            sb.append(
                "[" + operator.description().returnType() + "] " + operator.description().returnDescription() + "\n");
            sb.append("### Description\n");
            sb.append(getShortDescription(operator.description().description()) + "\n");
        }

        return sb.toString();
    }

    private static String getShortDescription(final String description) {
        return PARAGRAPH_BREAK.split(description)[0].replace("\n", " ").trim();
    }
}
