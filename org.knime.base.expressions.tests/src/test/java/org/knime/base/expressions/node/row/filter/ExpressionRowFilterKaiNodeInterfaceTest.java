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
package org.knime.base.expressions.node.row.filter;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;

import java.util.Map;

import org.junit.jupiter.api.Test;
import org.knime.core.data.DataTableSpec;
import org.knime.core.data.DataType;
import org.knime.core.data.def.StringCell;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettings;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.webui.node.dialog.NodeAndVariableSettingsRO;
import org.knime.core.webui.node.dialog.NodeAndVariableSettingsWO;
import org.knime.core.webui.node.dialog.SettingsType;
import org.mockito.AdditionalAnswers;

class ExpressionRowFilterKaiNodeInterfaceTest {

    private static final DataTableSpec TABLE_SPEC =
        new DataTableSpec(new String[]{"product"}, new DataType[]{StringCell.TYPE});

    private static final PortObjectSpec[] PORT_SPECS = new PortObjectSpec[]{TABLE_SPEC};

    private static Map<SettingsType, NodeAndVariableSettingsWO> writableSettings() {
        return Map.of(SettingsType.MODEL,
            mock(NodeAndVariableSettingsWO.class, AdditionalAnswers.delegatesTo(new NodeSettings("model"))));
    }

    private static Map<SettingsType, NodeAndVariableSettingsRO> previousSettings() {
        return Map.of(SettingsType.MODEL, mock(NodeAndVariableSettingsRO.class));
    }

    @Test
    void testApplyConfigureResponseSetsExpression() throws InvalidSettingsException {
        var out = new NodeSettings("model");
        new ExpressionRowFilterKaiNodeInterface().applyConfigureResponse(
            "{\"expression\": \"$[\\\"product\\\"] = \\\"A\\\"\"}",
            previousSettings(),
            Map.of(SettingsType.MODEL, mock(NodeAndVariableSettingsWO.class, AdditionalAnswers.delegatesTo(out))),
            PORT_SPECS);
        assertThat(out.getString("script")).as("script should be set from expression field").isEqualTo("$[\"product\"] = \"A\"");
    }

    @Test
    void testApplyConfigureResponseInvalidJson() {
        assertThrows(InvalidSettingsException.class,
            () -> new ExpressionRowFilterKaiNodeInterface().applyConfigureResponse(
                "not json", previousSettings(), writableSettings(), PORT_SPECS),
            "invalid JSON should throw InvalidSettingsException");
    }

    @Test
    void testApplyConfigureResponseMissingExpression() {
        assertThrows(InvalidSettingsException.class,
            () -> new ExpressionRowFilterKaiNodeInterface().applyConfigureResponse(
                "{\"other\": \"value\"}", previousSettings(), writableSettings(), PORT_SPECS),
            "missing expression field should throw InvalidSettingsException");
    }

    @Test
    void testApplyConfigureResponseMissingModelSettings() {
        assertThrows(InvalidSettingsException.class,
            () -> new ExpressionRowFilterKaiNodeInterface().applyConfigureResponse(
                "{\"expression\": \"true\"}", previousSettings(), Map.of(), PORT_SPECS),
            "missing model settings should throw InvalidSettingsException");
    }
}
