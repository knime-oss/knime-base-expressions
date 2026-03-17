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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.stream.Stream;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/**
 *
 * @author Anina Späth, KNIME GmbH, Konstanz, Germany
 */
@SuppressWarnings("static-method")
final class MathMigratorTest {

    // -----------------------------------------------------------------------
    // Null / blank input
    // -----------------------------------------------------------------------

    @Test
    void nullInputReturnsEmpty() {
        assertTrue(MathToExpressionMigrator.migrateExpression(null).isError(),
            "Expected an error result for null input");
    }

    @Test
    void blankInputReturnsEmpty() {
        assertTrue(MathToExpressionMigrator.migrateExpression("   ").isError(),
            "Expected an error result for blank input");
    }

    @Test
    void emptyStringInputReturnsEmpty() {
        assertTrue(MathToExpressionMigrator.migrateExpression("").isError(),
            "Expected an error result for empty string input");
    }

    @Test
    void invalidMathExpressionReturnsFailure() {
        assertTrue(MathToExpressionMigrator.migrateExpression("(1 + 10").isError(),
            "Expected an error result for invalid math expression");
    }

    // -----------------------------------------------------------------------
    // Column references: $col$ → $["col"]
    // -----------------------------------------------------------------------

    static Stream<Arguments> columnReferencesProvider() {
        return Stream.of(Arguments.of("$column1$ + 10", "$[\"column1\"] + 10"), //
            Arguments.of("$a$ * 2", "$[\"a\"] * 2"), //
            Arguments.of("$column\"_with_double_quote$ + 1", "$[\"column\\\"_with_double_quote\"] + 1"), //
            Arguments.of("$a^b$ + 1", "$[\"a^b\"] + 1"), //
            Arguments.of("$x$", "$[\"x\"]"), //
            Arguments.of("$col1$ + $col2$", "$[\"col1\"] + $[\"col2\"]"), //
            Arguments.of("sin($rad$) + cos($rad$)", "sin($[\"rad\"]) + cos($[\"rad\"])"), //
            Arguments.of("exp($x$)", "exp($[\"x\"])"), //
            Arguments.of("sqrt($value$)", "sqrt($[\"value\"])"), //
            Arguments.of("abs($x$ - $y$)", "abs($[\"x\"] - $[\"y\"])"), //
            Arguments.of("$x$ * $x$", "$[\"x\"] * $[\"x\"]"), //
            Arguments.of("$col_1_a$ + 0", "$[\"col_1_a\"] + 0"), //
            Arguments.of("$my column$ + 1", "$[\"my column\"] + 1"), //
            Arguments.of("$log$ + $signum$", "$[\"log\"] + $[\"signum\"]"), //
            Arguments.of("$a$ + $b$ * $c$", "$[\"a\"] + $[\"b\"] * $[\"c\"]"), //
            Arguments.of("1 + 2 * 3", "1 + 2 * 3")); //
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("columnReferencesProvider")
    @DisplayName("Column references $col$ are replaced with $[\"col\"]")
    void columnReferences(final String input, final String expected) {
        assertEquals(expected, MathToExpressionMigrator.migrateExpression(input).orElseGet(Assertions::fail),
            "Migration result did not match expected expression");
    }

    // -----------------------------------------------------------------------
    // Flow variable references: $${var}$$ → $$["var"]
    // -----------------------------------------------------------------------

    static Stream<Arguments> flowVariableReferencesProvider() {
        return Stream.of(Arguments.of("$${myVar}$$", "$$[\"myVar\"]"), //
            Arguments.of("$${scaleFactor}$$", "$$[\"scaleFactor\"]"), //
            Arguments.of("$${var1}$$ + $${var2}$$", "$$[\"var1\"] + $$[\"var2\"]"), //
            Arguments.of("$${myVar}$$ + $column$", "$$[\"myVar\"] + $[\"column\"]"), //
            Arguments.of("$col$ * $${factor}$$", "$[\"col\"] * $$[\"factor\"]"), //
            Arguments.of("$${my_var_1}$$", "$$[\"my_var_1\"]"), //
            Arguments.of("$${threshold}$$", "$$[\"threshold\"]"), //
            Arguments.of("$${a}$$ + $${b}$$ * $${c}$$", "$$[\"a\"] + $$[\"b\"] * $$[\"c\"]")); //
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("flowVariableReferencesProvider")
    @DisplayName("Flow variable references $${var}$$ are replaced with $$[\"var\"]")
    void flowVariableReferences(final String input, final String expected) {
        assertEquals(expected, MathToExpressionMigrator.migrateExpression(input).orElseGet(Assertions::fail),
            "Migration result did not match expected expression");
    }

    // -----------------------------------------------------------------------
    // Row meta-variables: $$ROWINDEX$$ → $[ROW_INDEX]
    // -----------------------------------------------------------------------

    static Stream<Arguments> rowMetaVariablesProvider() {
        return Stream.of( //
            Arguments.of("$$ROWINDEX$$", "$[ROW_INDEX]"), //
            Arguments.of("$$ROWINDEX$$ + 1", "$[ROW_INDEX] + 1"), //
            Arguments.of("$$ROWINDEX$$ * $col$", "$[ROW_INDEX] * $[\"col\"]"), //
            Arguments.of("$$ROWINDEX$$ + $$ROWINDEX$$", "$[ROW_INDEX] + $[ROW_INDEX]"), //
            Arguments.of("$$ROWINDEX$$^2", "$[ROW_INDEX]**2"), //
            Arguments.of("$$ROWINDEX$$ + $${offset}$$ + $x$", "$[ROW_INDEX] + $$[\"offset\"] + $[\"x\"]"), //
            Arguments.of("signum($$ROWINDEX$$)", "sign($[ROW_INDEX])")); //
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("rowMetaVariablesProvider")
    @DisplayName("$$ROWINDEX$$ is replaced with $[ROW_INDEX]")
    void rowMetaVariables(final String input, final String expected) {
        assertEquals(expected, MathToExpressionMigrator.migrateExpression(input).orElseGet(Assertions::fail),
            "Migration result did not match expected expression");
    }

    // -----------------------------------------------------------------------
    // Power operator: ^ → **
    // -----------------------------------------------------------------------

    static Stream<Arguments> powerOperatorProvider() {
        return Stream.of(Arguments.of("$x$^$y$", "$[\"x\"]**$[\"y\"]"), //
            Arguments.of("$base$^2", "$[\"base\"]**2"), //
            Arguments.of("$a$^2 + $b$^2", "$[\"a\"]**2 + $[\"b\"]**2"), //
            Arguments.of("$x$^$${n}$$", "$[\"x\"]**$$[\"n\"]"), //
            Arguments.of("$a$^2 * $b$^3", "$[\"a\"]**2 * $[\"b\"]**3"), //
            Arguments.of("2^$x$", "2**$[\"x\"]"), //
            Arguments.of("$a$^2 + $b$^2 + $c$^2", "$[\"a\"]**2 + $[\"b\"]**2 + $[\"c\"]**2"), //
            Arguments.of("($x$^2)", "($[\"x\"]**2)")); //
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("powerOperatorProvider")
    @DisplayName("Power operator ^ is replaced with **")
    void powerOperator(final String input, final String expected) {
        assertEquals(expected, MathToExpressionMigrator.migrateExpression(input).orElseGet(Assertions::fail),
            "Migration result did not match expected expression");
    }

    // -----------------------------------------------------------------------
    // Function renames
    // -----------------------------------------------------------------------

    static Stream<Arguments> functionRenamesProvider() {
        return Stream.of( //
            Arguments.of("log($value$)", "log10($[\"value\"])"), //
            Arguments.of("signum($x$)", "sign($[\"x\"])"), //
            Arguments.of("roundHalfUp($x$)", "roundhalfup($[\"x\"])"), //
            Arguments.of("roundHalfDown($x$, 1)", "roundhalfdown($[\"x\"], 1)"), //
            Arguments.of("isNaN($x$)", "is_nan($[\"x\"])"), //
            Arguments.of("max_in_args($a$, $b$)",
                "max($[\"a\"], $[\"b\"]) # NOTE: max/min propagate NaN; the original max_in_args/min_in_args silently skipped NaN values"), //
            Arguments.of("min_in_args($a$, $b$)",
                "min($[\"a\"], $[\"b\"]) # NOTE: max/min propagate NaN; the original max_in_args/min_in_args silently skipped NaN values"), //
            Arguments.of("max_in_args($a$, $b$, $c$)",
                "max($[\"a\"], $[\"b\"], $[\"c\"]) # NOTE: max/min propagate NaN; the original max_in_args/min_in_args silently skipped NaN values"), //
            Arguments.of("signum($x$) + signum($y$)", "sign($[\"x\"]) + sign($[\"y\"])"), //
            Arguments.of("signum($x$) == 1", "sign($[\"x\"]) == 1"), //
            Arguments.of("isNaN(1)", "is_nan(1.0)"), //
            Arguments.of("isNaN($x$) == 1", "is_nan($[\"x\"]) == TRUE"), //
            Arguments.of("isNaN($x$) == 1.0", "is_nan($[\"x\"]) == TRUE"), //
            Arguments.of("isNaN(abs($x$)) == 1", "is_nan(abs($[\"x\"])) == TRUE"), //
            Arguments.of("binom($n$, $k$)", "binomial($[\"n\"], $[\"k\"])"), //
            Arguments.of("!isNaN($x$)", "not is_nan($[\"x\"])"), //
            Arguments.of("roundHalfDown($x$, 1) != 0", "roundhalfdown($[\"x\"], 1) != 0")); //
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("functionRenamesProvider")
    @DisplayName("JEP function names are mapped to their KNIME equivalents")
    void functionRenames(final String input, final String expected) {
        assertEquals(expected, MathToExpressionMigrator.migrateExpression(input).orElseGet(Assertions::fail),
            "Migration result did not match expected expression");
    }

    // -----------------------------------------------------------------------
    // Column aggregation functions: COL_MIN($col$) → COLUMN_MIN("col")
    // -----------------------------------------------------------------------

    static Stream<Arguments> columnAggregationsProvider() {
        return Stream.of(Arguments.of("COL_MIN($Universe_0_0$)", "COLUMN_MIN(\"Universe_0_0\")"), //
            Arguments.of("COL_MAX($my_col$)", "COLUMN_MAX(\"my_col\")"), //
            Arguments.of("COL_MEDIAN($data$)", "COLUMN_MEDIAN(\"data\")"), //
            Arguments.of("COL_SUM($values$) + $offset$", "COLUMN_SUM(\"values\") + $[\"offset\"]"), //
            Arguments.of("COL_VAR($x$)", "COLUMN_VARIANCE(\"x\")"), //
            Arguments.of("COL_MEAN($x$)", "COLUMN_AVERAGE(\"x\")"), //
            Arguments.of("COL_STDDEV($x$)", "COLUMN_STDDEV(\"x\")"), //
            Arguments.of("COL_MAX($a$) - COL_MIN($a$)", "COLUMN_MAX(\"a\") - COLUMN_MIN(\"a\")"), //
            Arguments.of("2 * COL_SUM($x$)", "2 * COLUMN_SUM(\"x\")"), //
            Arguments.of("COL_MIN($x$) == 0", "COLUMN_MIN(\"x\") == 0"), //
            Arguments.of("log(COL_SUM($x$))", "log10(COLUMN_SUM(\"x\"))"), //
            Arguments.of("COL_MIN($x$) + COL_MAX($x$) + COL_MEAN($x$)",
                "COLUMN_MIN(\"x\") + COLUMN_MAX(\"x\") + COLUMN_AVERAGE(\"x\")")); //
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("columnAggregationsProvider")
    @DisplayName("COL_* functions are renamed to COLUMN_* and the column argument loses its dollar signs")
    void columnAggregations(final String input, final String expected) {
        assertEquals(expected, MathToExpressionMigrator.migrateExpression(input).orElseGet(Assertions::fail),
            "Migration result did not match expected expression");
    }

    // -----------------------------------------------------------------------
    // isInfinite expansion: isInfinite($col$) → ($["col"] == INFINITY or $["col"] == -INFINITY)
    // -----------------------------------------------------------------------

    static Stream<Arguments> isInfiniteProvider() {
        return Stream.of(Arguments.of("isInfinite($value$)", "($[\"value\"] == INFINITY or $[\"value\"] == -INFINITY)"), //
            Arguments.of("isInfinite($x$) && $y$ > 0",
                "($[\"x\"] == INFINITY or $[\"x\"] == -INFINITY) and $[\"y\"] > 0"), //
            Arguments.of("isInfinite($a$) || isInfinite($b$)",
                "($[\"a\"] == INFINITY or $[\"a\"] == -INFINITY) or ($[\"b\"] == INFINITY or $[\"b\"] == -INFINITY)"), //
            Arguments.of("!isInfinite($x$)", "not ($[\"x\"] == INFINITY or $[\"x\"] == -INFINITY)"), //
            Arguments.of("isInfinite($a$) || isInfinite($b$) || isInfinite($c$)",
                "($[\"a\"] == INFINITY or $[\"a\"] == -INFINITY) or "
                    + "($[\"b\"] == INFINITY or $[\"b\"] == -INFINITY) or "
                    + "($[\"c\"] == INFINITY or $[\"c\"] == -INFINITY)"), //
            Arguments.of("isInfinite($x$) || isNaN($x$)",
                "($[\"x\"] == INFINITY or $[\"x\"] == -INFINITY) or is_nan($[\"x\"])"), //
            Arguments.of("!isInfinite($x$) && $x$ > 0",
                "not ($[\"x\"] == INFINITY or $[\"x\"] == -INFINITY) and $[\"x\"] > 0"), //
            Arguments.of("isInfinite(max($a$, $b$))",
                "(max($[\"a\"], $[\"b\"]) == INFINITY or max($[\"a\"], $[\"b\"]) == -INFINITY)")); //
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("isInfiniteProvider")
    @DisplayName("isInfinite($col$) is expanded to a double INFINITY comparison")
    void isInfiniteExpansion(final String input, final String expected) {
        assertEquals(expected, MathToExpressionMigrator.migrateExpression(input).orElseGet(Assertions::fail),
            "Migration result did not match expected expression");
    }

    // -----------------------------------------------------------------------
    // between: between(x,y,z) → if(is_nan(...), NaN, if(x < y and y < z, 1, 0))
    // -----------------------------------------------------------------------

    static Stream<Arguments> betweenProvider() {
        return Stream.of(Arguments.of("between($x$, $y$, $z$)",
            "if(is_nan($[\"x\"]) or is_nan($[\"y\"]) or is_nan($[\"z\"]), NaN, if($[\"x\"] < $[\"y\"] and $[\"y\"] < $[\"z\"], 1, 0))"), //
            Arguments.of("between($val$, 0, 100)",
                "if(is_nan($[\"val\"]) or is_nan(0.0) or is_nan(100.0), NaN, if($[\"val\"] < 0 and 0 < 100, 1, 0))"), //
            Arguments.of("between(abs($x$), $lo$, $hi$)",
                "if(is_nan(abs($[\"x\"])) or is_nan($[\"lo\"]) or is_nan($[\"hi\"]), NaN, if(abs($[\"x\"]) < $[\"lo\"] and $[\"lo\"] < $[\"hi\"], 1, 0))"), //
            Arguments.of("between($a$, $b$, $c$) && $flag$ == 1",
                "if(is_nan($[\"a\"]) or is_nan($[\"b\"]) or is_nan($[\"c\"]), NaN, if($[\"a\"] < $[\"b\"] and $[\"b\"] < $[\"c\"], 1, 0)) and $[\"flag\"] == 1"), //
            Arguments.of("between(mod($a$, $b$), 0, 100)",
                "if(is_nan(mod($[\"a\"], $[\"b\"])) or is_nan(0.0) or is_nan(100.0), NaN, if(mod($[\"a\"], $[\"b\"]) < 0 and 0 < 100, 1, 0))")); //
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("betweenProvider")
    @DisplayName("between(x,y,z) is expanded to a NaN-guarded range check")
    void between(final String input, final String expected) {
        assertEquals(expected, MathToExpressionMigrator.migrateExpression(input).orElseGet(Assertions::fail),
            "Migration result did not match expected expression");
    }

    // -----------------------------------------------------------------------
    // Logical operators: && → and, || → or, ! → not
    // -----------------------------------------------------------------------

    static Stream<Arguments> logicalOperatorsProvider() {
        return Stream.of(Arguments.of("$a$ > 0 && $b$ < 10", "$[\"a\"] > 0 and $[\"b\"] < 10"), //
            Arguments.of("$a$ < 0 || $b$ < 0", "$[\"a\"] < 0 or $[\"b\"] < 0"), //
            Arguments.of("$a$>0&&$b$<10", "$[\"a\"]>0 and $[\"b\"]<10"), //
            Arguments.of("$a$<0||$b$<0", "$[\"a\"]<0 or $[\"b\"]<0"), //
            Arguments.of("!($a$ > 0)", "not ($[\"a\"] > 0)"), //
            Arguments.of("$a$ != 0", "$[\"a\"] != 0"), //
            Arguments.of("!($a$ != 0)", "not ($[\"a\"] != 0)"), //
            Arguments.of("!(!($x$ > 0))", "not (not ($[\"x\"] > 0))"), //
            Arguments.of("$a$ > 0 && $b$ > 0 && $c$ > 0", "$[\"a\"] > 0 and $[\"b\"] > 0 and $[\"c\"] > 0"), //
            Arguments.of("$a$ < 0 || $b$ < 0 || $c$ < 0", "$[\"a\"] < 0 or $[\"b\"] < 0 or $[\"c\"] < 0"), //
            Arguments.of("$a$ > 0 && !($b$ > 0) || $c$ < 5", "$[\"a\"] > 0 and not ($[\"b\"] > 0) or $[\"c\"] < 5"), //
            Arguments.of("!($x$ == $y$)", "not ($[\"x\"] == $[\"y\"])"), //
            Arguments.of("!($a$ > 0 && $b$ > 0)", "not ($[\"a\"] > 0 and $[\"b\"] > 0)")); //
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("logicalOperatorsProvider")
    @DisplayName("Logical operators &&/||/! are replaced with and/or/not")
    void logicalOperators(final String input, final String expected) {
        assertEquals(expected, MathToExpressionMigrator.migrateExpression(input).orElseGet(Assertions::fail),
            "Migration result did not match expected expression");
    }

    // -----------------------------------------------------------------------
    // Boolean literals adjacent to logical operators: && → and, etc.
    // -----------------------------------------------------------------------

    static Stream<Arguments> booleanLiteralsAdjacentToLogicalOpsProvider() {
        return Stream.of(Arguments.of("1 && $col$", "1 and $[\"col\"]"), //
            Arguments.of("0 || $col$", "0 or $[\"col\"]"), //
            Arguments.of("$col$ || 0", "$[\"col\"] or 0"), //
            Arguments.of("$col$ && 1", "$[\"col\"] and 1"), //
            Arguments.of("!1", "not 1"), //
            Arguments.of("!0", "not 0"), //
            Arguments.of("1 && 0", "1 and 0"), //
            Arguments.of("0 || 1", "0 or 1"), //
            Arguments.of("1 && 0 || 1", "1 and 0 or 1"), //
            Arguments.of("1&&0", "1 and 0"), //
            Arguments.of("0||1", "0 or 1"), //
            Arguments.of("1&&0||1", "1 and 0 or 1"), //
            Arguments.of("$x$ + 1", "$[\"x\"] + 1"), //
            Arguments.of("10 && $col$", "10 and $[\"col\"]")); //
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("booleanLiteralsAdjacentToLogicalOpsProvider")
    @DisplayName("Literal 0/1 adjacent to logical operators are not converted to false/true")
    void booleanLiteralsAdjacentToLogicalOps(final String input, final String expected) {
        assertEquals(expected, MathToExpressionMigrator.migrateExpression(input).orElseGet(Assertions::fail),
            "Migration result did not match expected expression");
    }

    // -----------------------------------------------------------------------
    // Math constants: pi → PI, e → E (standalone only)
    // -----------------------------------------------------------------------

    static Stream<Arguments> mathConstantsProvider() {
        return Stream.of(Arguments.of("pi * $r$^2", "PI * $[\"r\"]**2"), //
            Arguments.of("e^$x$", "E**$[\"x\"]"), //
            Arguments.of("pi * e", "PI * E"), //
            Arguments.of("exp($x$)", "exp($[\"x\"])"), //
            Arguments.of("signum($x$)", "sign($[\"x\"])"), //
            Arguments.of("$pirate$ + pi", "$[\"pirate\"] + PI"), //
            Arguments.of("$x$ * e", "$[\"x\"] * E"), //
            Arguments.of("pi + e", "PI + E"), //
            Arguments.of("pi * $r$^2 * $${h}$$", "PI * $[\"r\"]**2 * $$[\"h\"]"), //
            Arguments.of("e^pi", "E**PI")); //
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("mathConstantsProvider")
    @DisplayName("Standalone math constants pi/e are uppercased to PI/E")
    void mathConstants(final String input, final String expected) {
        assertEquals(expected, MathToExpressionMigrator.migrateExpression(input).orElseGet(Assertions::fail),
            "Migration result did not match expected expression");
    }

    // -----------------------------------------------------------------------
    // Unary plus removal
    // -----------------------------------------------------------------------

    static Stream<Arguments> unaryPlusProvider() {
        return Stream.of(Arguments.of("+$x$", "$[\"x\"]"), //
            Arguments.of("abs(+$x$)", "abs($[\"x\"])"), //
            Arguments.of("max(+$a$, +$b$)", "max($[\"a\"],$[\"b\"])"), //
            Arguments.of("+42", "42"), //
            Arguments.of("abs(+(+$x$))", "abs(($[\"x\"]))"), //
            Arguments.of("-$x$", "-$[\"x\"]"), //
            Arguments.of("abs(-$x$)", "abs(-$[\"x\"])"), //
            Arguments.of("$a$ + $b$", "$[\"a\"] + $[\"b\"]"), //
            Arguments.of("$a$ + $b$ + $c$", "$[\"a\"] + $[\"b\"] + $[\"c\"]")); //
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("unaryPlusProvider")
    @DisplayName("Unary + is removed; unary - and binary + are preserved")
    void unaryPlus(final String input, final String expected) {
        assertEquals(expected, MathToExpressionMigrator.migrateExpression(input).orElseGet(Assertions::fail),
            "Migration result did not match expected expression");
    }

    // -----------------------------------------------------------------------
    // Nested and combined expressions
    // -----------------------------------------------------------------------

    static Stream<Arguments> nestedExpressionsProvider() {
        return Stream.of(Arguments.of("log(abs($x$))", "log10(abs($[\"x\"]))"), //
            Arguments.of("sqrt($a$^2 + $b$^2)", "sqrt($[\"a\"]**2 + $[\"b\"]**2)"), //
            Arguments.of("signum(log(abs($x$)) + $${offset}$$)", "sign(log10(abs($[\"x\"])) + $$[\"offset\"])"), //
            Arguments.of("roundHalfUp(signum(log(abs($x$))))", "roundhalfup(sign(log10(abs($[\"x\"]))))"), //
            Arguments.of("log($base$^$exp$ + 1)", "log10($[\"base\"]**$[\"exp\"] + 1)"), //
            Arguments.of("signum($a$) * sqrt(log(abs($b$^2)))", "sign($[\"a\"]) * sqrt(log10(abs($[\"b\"]**2)))"), //
            Arguments.of("roundHalfDown(signum(log(sqrt(abs($x$^$${n}$$)))))",
                "roundhalfdown(sign(log10(sqrt(abs($[\"x\"]**$$[\"n\"])))))"), //
            Arguments.of("signum(log(abs($a$^2))) + roundHalfUp(sqrt($b$^$${exp}$$))",
                "sign(log10(abs($[\"a\"]**2))) + roundhalfup(sqrt($[\"b\"]**$$[\"exp\"]))"), //
            Arguments.of("roundHalfUp(signum($col$) * $base$^$${exp}$$)",
                "roundhalfup(sign($[\"col\"]) * $[\"base\"]**$$[\"exp\"])"), //
            Arguments.of("sin($angle$) + log($value$) * $${scaleFactor}$$",
                "sin($[\"angle\"]) + log10($[\"value\"]) * $$[\"scaleFactor\"]"), //
            Arguments.of("signum(log(abs($x$^2))) == 1", "sign(log10(abs($[\"x\"]**2))) == 1"), //
            Arguments.of("log(abs($x$)) + $$ROWINDEX$$", "log10(abs($[\"x\"])) + $[ROW_INDEX]"), //
            Arguments.of("log(COL_SUM($values$))", "log10(COLUMN_SUM(\"values\"))"), //
            Arguments.of("!isInfinite($x$) && signum(log(abs($x$))) == 1",
                "not ($[\"x\"] == INFINITY or $[\"x\"] == -INFINITY) and sign(log10(abs($[\"x\"]))) == 1"), //
            Arguments.of("log(pi^$x$ + e^$y$)", "log10(PI**$[\"x\"] + E**$[\"y\"])")); //
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("nestedExpressionsProvider")
    @DisplayName("All transformations compose correctly in nested and combined expressions")
    void nestedExpressions(final String input, final String expected) {
        assertEquals(expected, MathToExpressionMigrator.migrateExpression(input).orElseGet(Assertions::fail),
            "Migration result did not match expected expression");
    }

    // -----------------------------------------------------------------------
    // Cross-transformation interactions (edge cases where two rules almost collide)
    // -----------------------------------------------------------------------

    static Stream<Arguments> crossTransformationEdgeCasesProvider() {
        return Stream.of(Arguments.of("log($x$) + log($y$)", "log10($[\"x\"]) + log10($[\"y\"])"), //
            Arguments.of("$pi$ + pi", "$[\"pi\"] + PI"), //
            Arguments.of("$e$ * e", "$[\"e\"] * E"), //
            Arguments.of("$log$ * log($x$)", "$[\"log\"] * log10($[\"x\"])"), //
            Arguments.of("!($x$ != 0) && $y$ != 1", "not ($[\"x\"] != 0) and $[\"y\"] != 1"), //
            Arguments.of("+$${n}$$", "$$[\"n\"]"), //
            Arguments.of("$col1$ == 1", "$[\"col1\"] == 1"), //
            Arguments.of("$$ROWINDEX$$ == 0", "$[ROW_INDEX] == 0"), //
            Arguments.of("e^2", "E**2"), //
            Arguments.of("roundHalfUp(signum(log($x$))) != 0 && isNaN($y$) == 1",
                "roundhalfup(sign(log10($[\"x\"]))) != 0 and is_nan($[\"y\"]) == TRUE")); //
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("crossTransformationEdgeCasesProvider")
    @DisplayName("Rules do not interfere with each other at transformation boundaries")
    void crossTransformationEdgeCases(final String input, final String expected) {
        assertEquals(expected, MathToExpressionMigrator.migrateExpression(input).orElseGet(Assertions::fail),
            "Migration result did not match expected expression");
    }

    // -----------------------------------------------------------------------
    // Unsupported JEP features
    // -----------------------------------------------------------------------

    @Test
    @DisplayName("ROWCOUNT gives a clear error message")
    void rowCountGivesClearError() {
        var result = MathToExpressionMigrator.migrateExpression("ROWCOUNT + 1");
        assertTrue(result.isError(), "ROWCOUNT migration should fail");
        assertTrue(result.getErrorMessage().contains("ROWCOUNT"),
            "error should mention ROWCOUNT, got: " + result.getErrorMessage());
    }

    @Test
    @DisplayName("$$ROWCOUNT$$ gives a clear error message")
    void rowCountFlowVarGivesClearError() {
        var result = MathToExpressionMigrator.migrateExpression("$$ROWCOUNT$$");
        assertTrue(result.isError(), "$$ROWCOUNT$$ migration should fail");
        assertTrue(result.getErrorMessage().contains("ROWCOUNT"),
            "error should mention ROWCOUNT, got: " + result.getErrorMessage());
    }

    @Test
    @DisplayName("rand() gives a clear error message")
    void randGivesClearError() {
        var result = MathToExpressionMigrator.migrateExpression("rand()");
        assertTrue(result.isError(), "rand() migration should fail");
        assertTrue(result.getErrorMessage().contains("rand"),
            "error should mention rand, got: " + result.getErrorMessage());
    }

    @Test
    @DisplayName("colMin() gives a clear error message")
    void colMinGivesClearError() {
        var result = MathToExpressionMigrator.migrateExpression("colMin($a$, $b$, $c$)");
        assertTrue(result.isError(), "colMin() migration should fail");
        assertTrue(result.getErrorMessage().contains("colMin"),
            "error should mention colMin, got: " + result.getErrorMessage());
    }

    @Test
    @DisplayName("colMax() gives a clear error message")
    void colMaxGivesClearError() {
        var result = MathToExpressionMigrator.migrateExpression("colMax($a$, $b$, $c$)");
        assertTrue(result.isError(), "colMax() migration should fail");
        assertTrue(result.getErrorMessage().contains("colMax"),
            "error should mention colMax, got: " + result.getErrorMessage());
    }

}
