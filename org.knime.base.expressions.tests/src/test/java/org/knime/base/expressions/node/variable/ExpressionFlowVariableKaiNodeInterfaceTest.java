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
package org.knime.base.expressions.node.variable;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;

import java.util.Map;

import org.junit.jupiter.api.Test;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettings;
import org.knime.core.webui.node.dialog.NodeAndVariableSettingsRO;
import org.knime.core.webui.node.dialog.NodeAndVariableSettingsWO;
import org.knime.core.webui.node.dialog.SettingsType;
import org.mockito.AdditionalAnswers;

class ExpressionFlowVariableKaiNodeInterfaceTest {

    private static Map<SettingsType, NodeAndVariableSettingsRO> previousSettings() {
        return Map.of(SettingsType.MODEL, mock(NodeAndVariableSettingsRO.class));
    }

    private static NodeSettings applyKai(final String response) throws InvalidSettingsException {
        var out = new NodeSettings("model");
        new ExpressionFlowVariableKaiNodeInterface().applyConfigureResponse(
            response, previousSettings(),
            Map.of(SettingsType.MODEL, mock(NodeAndVariableSettingsWO.class, AdditionalAnswers.delegatesTo(out))));
        return out;
    }

    @Test
    void testApplyConfigureResponseSetsExpression() throws InvalidSettingsException {
        var out = applyKai("{\"expression\": \"$$[\\\"x\\\"] * 2\", \"variable_name\": \"doubled\"}");
        var expr0 = out.getNodeSettings("additionalExpressions").getNodeSettings("0");
        assertThat(expr0.getString("script")).as("script should be set from expression field").isEqualTo("$$[\"x\"] * 2");
        assertThat(expr0.getString("createdFlowVariable")).as("variable name should be set").isEqualTo("doubled");
    }

    @Test
    void testApplyConfigureResponseDefaultVariableName() throws InvalidSettingsException {
        var out = applyKai("{\"expression\": \"1\"}");
        var expr0 = out.getNodeSettings("additionalExpressions").getNodeSettings("0");
        assertThat(expr0.getString("createdFlowVariable")).as("variable name should default to 'result'").isEqualTo("result");
    }

    @Test
    void testApplyConfigureResponseSetsAppendMode() throws InvalidSettingsException {
        var out = applyKai("{\"expression\": \"1\", \"variable_name\": \"v\"}");
        var expr0 = out.getNodeSettings("additionalExpressions").getNodeSettings("0");
        assertThat(expr0.getString("outputMode")).as("output mode should be APPEND").isEqualTo("APPEND");
    }

    @Test
    void testApplyConfigureResponseInvalidJson() {
        assertThrows(InvalidSettingsException.class, () -> applyKai("not json"),
            "invalid JSON should throw InvalidSettingsException");
    }

    @Test
    void testApplyConfigureResponseMissingExpression() {
        assertThrows(InvalidSettingsException.class, () -> applyKai("{\"variable_name\": \"v\"}"),
            "missing expression field should throw InvalidSettingsException");
    }

    @Test
    void testApplyConfigureResponseMissingModelSettings() {
        assertThrows(InvalidSettingsException.class,
            () -> new ExpressionFlowVariableKaiNodeInterface().applyConfigureResponse(
                "{\"expression\": \"1\"}", previousSettings(), Map.of()),
            "missing model settings should throw InvalidSettingsException");
    }
}
