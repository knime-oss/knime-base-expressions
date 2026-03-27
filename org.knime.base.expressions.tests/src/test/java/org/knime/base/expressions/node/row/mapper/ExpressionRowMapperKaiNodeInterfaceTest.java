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
package org.knime.base.expressions.node.row.mapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;

import java.util.Map;

import org.junit.jupiter.api.Test;
import org.knime.core.data.DataTableSpec;
import org.knime.core.data.DataType;
import org.knime.core.data.def.DoubleCell;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettings;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.webui.node.dialog.NodeAndVariableSettingsRO;
import org.knime.core.webui.node.dialog.NodeAndVariableSettingsWO;
import org.knime.core.webui.node.dialog.SettingsType;
import org.mockito.AdditionalAnswers;

class ExpressionRowMapperKaiNodeInterfaceTest {

    private static final DataTableSpec TABLE_SPEC =
        new DataTableSpec(new String[]{"score"}, new DataType[]{DoubleCell.TYPE});

    private static final PortObjectSpec[] PORT_SPECS = new PortObjectSpec[]{TABLE_SPEC};

    private static Map<SettingsType, NodeAndVariableSettingsRO> previousSettings() {
        return Map.of(SettingsType.MODEL, mock(NodeAndVariableSettingsRO.class));
    }

    private static NodeSettings applyKai(final String response) throws InvalidSettingsException {
        var out = new NodeSettings("model");
        new ExpressionRowMapperKaiNodeInterface().applyConfigureResponse(
            response, previousSettings(),
            Map.of(SettingsType.MODEL, mock(NodeAndVariableSettingsWO.class, AdditionalAnswers.delegatesTo(out))),
            PORT_SPECS);
        return out;
    }

    @Test
    void testApplyConfigureResponseAppendsColumn() throws InvalidSettingsException {
        var out = applyKai("{\"expression\": \"1\", \"column_name\": \"out\", \"create_new\": true}");
        assertThat(out.getString("script")).as("script should be set from expression field").isEqualTo("1");
        assertThat(out.getString("columnOutputMode")).as("new column should use APPEND mode").isEqualTo("APPEND");
        assertThat(out.getString("createdColumn")).as("created column name should be set").isEqualTo("out");
    }

    @Test
    void testApplyConfigureResponseReplacesColumn() throws InvalidSettingsException {
        var out = applyKai("{\"expression\": \"1\", \"column_name\": \"score\", \"create_new\": false}");
        assertThat(out.getString("columnOutputMode")).as("existing column should use REPLACE_EXISTING mode").isEqualTo("REPLACE_EXISTING");
        assertThat(out.getString("replacedColumn")).as("replaced column name should be set").isEqualTo("score");
    }

    @Test
    void testApplyConfigureResponseDefaultColumnName() throws InvalidSettingsException {
        var out = applyKai("{\"expression\": \"1\"}");
        assertThat(out.getString("createdColumn")).as("column name should default to 'result'").isEqualTo("result");
    }

    @Test
    void testApplyConfigureResponseDefaultsToAppend() throws InvalidSettingsException {
        var out = applyKai("{\"expression\": \"1\"}");
        assertThat(out.getString("columnOutputMode")).as("output mode should default to APPEND").isEqualTo("APPEND");
    }

    @Test
    void testApplyConfigureResponseInvalidJson() {
        assertThrows(InvalidSettingsException.class, () -> applyKai("not json"),
            "invalid JSON should throw InvalidSettingsException");
    }

    @Test
    void testApplyConfigureResponseMissingExpression() {
        assertThrows(InvalidSettingsException.class, () -> applyKai("{\"column_name\": \"out\"}"),
            "missing expression field should throw InvalidSettingsException");
    }

    @Test
    void testApplyConfigureResponseMissingModelSettings() {
        assertThrows(InvalidSettingsException.class,
            () -> new ExpressionRowMapperKaiNodeInterface().applyConfigureResponse(
                "{\"expression\": \"1\"}", previousSettings(), Map.of(), PORT_SPECS),
            "missing model settings should throw InvalidSettingsException");
    }
}
