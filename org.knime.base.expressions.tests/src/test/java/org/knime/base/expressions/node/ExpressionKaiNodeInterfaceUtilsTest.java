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
 * ---------------------------------------------------------------------
 *
 * History
 *   Mar 26, 2026 (Adrian Nembach, KNIME GmbH, Konstanz, Germany): created
 */
package org.knime.base.expressions.node;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;

import org.junit.jupiter.api.Test;
import org.knime.core.data.DataColumnSpecCreator;
import org.knime.core.data.DataTableSpec;
import org.knime.core.data.def.DoubleCell;
import org.knime.core.data.def.IntCell;
import org.knime.core.data.def.StringCell;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NotConfigurableException;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.node.workflow.FlowObjectStack;
import org.knime.core.node.workflow.FlowVariable;
import org.knime.core.node.workflow.NativeNodeContainer;
import org.knime.core.node.workflow.NodeContext;
import org.knime.core.node.workflow.VariableType;
import org.knime.core.node.workflow.WorkflowManager;

import com.fasterxml.jackson.databind.ObjectMapper;

class ExpressionKaiNodeInterfaceUtilsTest {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private static final String NO_FLOW_VARIABLES_AVAILABLE = "No flow variables available.";

    // --- stringifyTableSpec ---

    @Test
    void testStringifyTableSpec() {
        var spec = new DataTableSpec(
            new DataColumnSpecCreator("score", DoubleCell.TYPE).createSpec(),
            new DataColumnSpecCreator("count", IntCell.TYPE).createSpec(),
            new DataColumnSpecCreator("name", StringCell.TYPE).createSpec()
        );
        var result = ExpressionKaiNodeInterfaceUtils.stringifyTableSpec(spec);
        assertEquals("score (Number (Float)), count (Number (Integer)), name (String)", result,
            "columns should be formatted as 'name (type)'");
    }

    @Test
    void testStringifyEmptyTableSpec() {
        var result = ExpressionKaiNodeInterfaceUtils.stringifyTableSpec(new DataTableSpec());
        assertEquals("", result, "empty spec should produce empty string");
    }

    // --- stringifyFlowVariables ---

    @Test
    void testStringifyFlowVariablesWithoutStack() {
        var result =
            withNodeContext(createNodeContainer(null), ExpressionKaiNodeInterfaceUtils::stringifyFlowVariables);

        assertEquals(NO_FLOW_VARIABLES_AVAILABLE, result, "missing flow object stack should use fallback text");
    }

    @Test
    void testStringifyFlowVariablesWithoutVariables() {
        var result = withNodeContext(createNodeContainer(createFlowObjectStack(Map.of())),
            ExpressionKaiNodeInterfaceUtils::stringifyFlowVariables);

        assertEquals(NO_FLOW_VARIABLES_AVAILABLE, result, "empty flow variable list should use fallback text");
    }

    @Test
    void testStringifyFlowVariables() {
        var result = withNodeContext(
            createNodeContainer(createFlowObjectStack(Map.of("iterations", "INTEGER", "threshold", "DOUBLE"))),
            ExpressionKaiNodeInterfaceUtils::stringifyFlowVariables);

        assertThat(result)
            .as("flow variables should be formatted as 'name (TYPE)' entries")
            .contains("iterations (INTEGER)", "threshold (DOUBLE)");
    }

    // --- language reference builders ---

    @Test
    void testBuildTableNodeLanguageReference() {
        var result = ExpressionKaiNodeInterfaceUtils.buildTableNodeLanguageReference();

        assertThat(result)
            .as("table-node language reference should include all required documentation sections")
            .contains(ExpressionDocumentation.DATA_ACCESS_DOCUMENTATION)
            .contains(ExpressionDocumentation.LANGUAGE_DOCUMENTATION)
            .contains("# Available constants:")
            .contains("# Available functions")
            .contains("# Column aggregations")
            .contains("# Date&Time and Durations");
    }

    @Test
    void testBuildFlowVariableNodeLanguageReference() {
        var result = ExpressionKaiNodeInterfaceUtils.buildFlowVariableNodeLanguageReference();

        assertThat(result)
            .as("flow-variable language reference should include only flow-variable relevant documentation")
            .contains("# Accessing flow variables")
            .contains("Flow variables can be accessed via $$[\"flow variable name\"].")
            .contains(ExpressionDocumentation.LANGUAGE_DOCUMENTATION)
            .contains("# Available constants:")
            .contains("# Available functions")
            .contains("# Date&Time and Durations")
            .doesNotContain(ExpressionDocumentation.DATA_ACCESS_DOCUMENTATION)
            .doesNotContain("# Column aggregations");
    }

    @Test
    void testBuildTableNodeSystemMessage() {
        var tableSpec = new DataTableSpec(new DataColumnSpecCreator("score", DoubleCell.TYPE).createSpec());
        var nodeContainer = createNodeContainer(createFlowObjectStack(Map.of("iterations", "INTEGER")));

        var result = withNodeContext(nodeContainer,
            () -> ExpressionKaiNodeInterfaceUtils.buildTableNodeSystemMessage(
                "Intro\n\n", "Output\n\n", "Example\n\n", tableSpec));

        assertThat(result)
            .as("table-node system message should combine intro, docs, example, input columns, and flow variables")
            .contains("Intro")
            .contains("Output")
            .contains("Example")
            .contains("# Input Data")
            .contains("These columns are available: score (Number (Float))")
            .contains("These flow variables are available: iterations (INTEGER)");
    }


    // --- parseJsonObject ---

    @Test
    void testParseJsonObjectInvalidJson() {
        assertThrows(InvalidSettingsException.class,
            () -> ExpressionKaiNodeInterfaceUtils.parseJsonObject("not json"),
            "invalid JSON should throw");
    }

    @Test
    void testParseJsonObjectNonObject() {
        assertThrows(InvalidSettingsException.class,
            () -> ExpressionKaiNodeInterfaceUtils.parseJsonObject("[1, 2, 3]"),
            "JSON array should throw since an object is required");
    }

    @Test
    void testParseJsonObjectValid() throws InvalidSettingsException {
        var node = ExpressionKaiNodeInterfaceUtils.parseJsonObject("{\"key\": \"value\"}");
        assertThat(node.get("key").textValue())
            .as("parsed JSON should contain the key field")
            .isEqualTo("value");
    }

    // --- requireString ---

    @Test
    void testRequireStringPresent() throws Exception {
        var root = MAPPER.readTree("{\"field\": \"hello\"}");
        assertEquals("hello", ExpressionKaiNodeInterfaceUtils.requireString(root, "field"),
            "present string field should be returned");
    }

    @Test
    void testRequireStringMissing() throws Exception {
        var root = MAPPER.readTree("{\"other\": \"hello\"}");
        assertThrows(InvalidSettingsException.class,
            () -> ExpressionKaiNodeInterfaceUtils.requireString(root, "field"),
            "missing field should throw");
    }

    @Test
    void testRequireStringWrongType() throws Exception {
        var root = MAPPER.readTree("{\"field\": 42}");
        assertThrows(InvalidSettingsException.class,
            () -> ExpressionKaiNodeInterfaceUtils.requireString(root, "field"),
            "non-string field should throw");
    }

    // --- optionalString ---

    @Test
    void testOptionalStringPresent() throws Exception {
        var root = MAPPER.readTree("{\"field\": \"hello\"}");
        assertEquals("hello", ExpressionKaiNodeInterfaceUtils.optionalString(root, "field", "default"),
            "present string field should be returned");
    }

    @Test
    void testOptionalStringMissing() throws Exception {
        var root = MAPPER.readTree("{\"other\": \"hello\"}");
        assertEquals("default", ExpressionKaiNodeInterfaceUtils.optionalString(root, "field", "default"),
            "missing field should return the default value");
    }

    // --- optionalBoolean ---

    @Test
    void testOptionalBooleanPresent() throws Exception {
        var root = MAPPER.readTree("{\"flag\": true}");
        assertThat(ExpressionKaiNodeInterfaceUtils.optionalBoolean(root, "flag", false))
            .as("present boolean field should be returned")
            .isTrue();
    }

    @Test
    void testOptionalBooleanMissing() throws Exception {
        var root = MAPPER.readTree("{\"other\": true}");
        assertThat(ExpressionKaiNodeInterfaceUtils.optionalBoolean(root, "flag", true))
            .as("missing field should return the default value")
            .isTrue();
    }

    // --- getTableSpec ---

    @Test
    void testGetTableSpecPresent() throws NotConfigurableException {
        var tableSpec = new DataTableSpec();
        var specs = new PortObjectSpec[]{tableSpec};
        assertThat(ExpressionKaiNodeInterfaceUtils.getTableSpec(specs))
            .as("table spec should be returned from specs")
            .isSameAs(tableSpec);
    }

    @Test
    void testGetTableSpecMissing() {
        assertThrows(NotConfigurableException.class,
            () -> ExpressionKaiNodeInterfaceUtils.getTableSpec(new PortObjectSpec[0]),
            "empty specs should throw");
    }

    @Test
    void testGetTableSpecWrongType() {
        assertThrows(NotConfigurableException.class,
            () -> ExpressionKaiNodeInterfaceUtils.getTableSpec(new PortObjectSpec[]{null}),
            "non-table spec should throw");
    }

    private static NativeNodeContainer createNodeContainer(final FlowObjectStack flowObjectStack) {
        var nodeContainer = mock(NativeNodeContainer.class);
        when(nodeContainer.getFlowObjectStack()).thenReturn(flowObjectStack);
        when(nodeContainer.getParent()).thenReturn(mock(WorkflowManager.class));
        return nodeContainer;
    }

    private static FlowObjectStack createFlowObjectStack(final Map<String, String> flowVariables) {
        var flowObjectStack = mock(FlowObjectStack.class);
        var availableFlowVariables = new LinkedHashMap<String, FlowVariable>();
        flowVariables.forEach(
            (name, typeName) -> availableFlowVariables.put(name, createFlowVariable(name, typeName)));
        when(flowObjectStack.getAllAvailableFlowVariables()).thenReturn(availableFlowVariables);
        return flowObjectStack;
    }

    private static FlowVariable createFlowVariable(final String name, final String typeName) {
        var flowVariable = mock(FlowVariable.class);
        var variableType = mock(VariableType.class);
        when(flowVariable.getName()).thenReturn(name);
        when(flowVariable.getVariableType()).thenReturn(variableType);
        when(variableType.toString()).thenReturn(typeName);
        return flowVariable;
    }

    private static <T> T withNodeContext(final NativeNodeContainer nodeContainer, final Supplier<T> action) {
        NodeContext.pushContext(nodeContainer);
        try {
            return action.get();
        } finally {
            NodeContext.removeLastContext();
        }
    }
}
