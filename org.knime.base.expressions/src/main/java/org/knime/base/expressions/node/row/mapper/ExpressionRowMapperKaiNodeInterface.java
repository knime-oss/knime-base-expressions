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
 *   Mar 20, 2026 (Adrian Nembach, KNIME GmbH, Konstanz, Germany): created
 */
package org.knime.base.expressions.node.row.mapper;

import java.util.Map;
import java.util.Set;

import org.knime.base.expressions.InsertionMode;
import org.knime.base.expressions.node.ExpressionKaiNodeInterfaceUtils;
import org.knime.core.data.DataTableSpec;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NotConfigurableException;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.webui.node.dialog.NodeAndVariableSettingsRO;
import org.knime.core.webui.node.dialog.NodeAndVariableSettingsWO;
import org.knime.core.webui.node.dialog.SettingsType;
import org.knime.core.webui.node.dialog.kai.KaiNodeInterface;

/**
 * {@link KaiNodeInterface} implementation for the Expression Row Mapper node that allows K-AI to generate KNIME
 * expressions for computing new output columns.
 *
 * @author Adrian Nembach, KNIME GmbH, Konstanz, Germany
 */
@SuppressWarnings("restriction")
final class ExpressionRowMapperKaiNodeInterface implements KaiNodeInterface {

    private static final String SYSTEM_PROMPT_INTRO =
        """
                You are a coding assistant for a Python-like expression language that operates on tabular data.
                An expression consists of method calls, logical and arithmetic operators, as well as column and flow variable accesses.
                The expression will be executed for each row of the input table.

                """;

    private static final String OUTPUT_DESCRIPTION = """
            # Output data

            The expression computes the value for a new output column of the table.

            """;

    private static final String EXAMPLE =
        """
                # Example

                Data columns: score (FLOAT), amount (INTEGER), product (STRING)
                Flow variables: iterations (INTEGER)
                Query: If the product name starts with "AP-", multiply score by iterations, otherwise by amount.

                Response:
                {"expression": "if(contains($[\\"product\\"], \\"AP-\\"), $[\\"score\\"] * $$[\\"iterations\\"], $[\\"score\\"] * $[\\"amount\\"])", "column_name": "result", "create_new": true}

                """;

    private static final String OUTPUT_SCHEMA = """
            {
              "type": "object",
              "properties": {
                "expression": {
                  "type": "string",
                  "description": "The KNIME expression code"
                },
                "column_name": {
                  "type": "string",
                  "description": "Name of the output column"
                },
                "create_new": {
                  "type": "boolean",
                  "description": "true to append a new column, false to replace an existing column"
                }
              },
              "required": ["expression"],
              "additionalProperties": false
            }
            """;

    @Override
    public Set<SettingsType> getSettingsTypes() {
        return Set.of(SettingsType.MODEL);
    }

    @Override
    public ConfigurePrompt getConfigurePrompt(final Map<SettingsType, NodeAndVariableSettingsRO> settings,
        final PortObjectSpec[] specs) throws NotConfigurableException {
        var tableSpec = ExpressionKaiNodeInterfaceUtils.getTableSpec(specs);
        return new ConfigurePrompt(createSystemMessage(tableSpec), OUTPUT_SCHEMA);
    }

    @Override
    public void applyConfigureResponse(final String response,
        final Map<SettingsType, NodeAndVariableSettingsRO> previousSettings,
        final Map<SettingsType, NodeAndVariableSettingsWO> settings) throws InvalidSettingsException {
        var modelSettings = settings.get(SettingsType.MODEL);
        if (modelSettings == null) {
            throw new InvalidSettingsException(
                "Missing model settings target for Expression Row Mapper K-AI configuration.");
        }

        var root = ExpressionKaiNodeInterfaceUtils.parseJsonObject(response);
        var expression = ExpressionKaiNodeInterfaceUtils.requireString(root, "expression");
        var columnName = ExpressionKaiNodeInterfaceUtils.optionalString(root, "column_name", "result");
        var createNew = ExpressionKaiNodeInterfaceUtils.optionalBoolean(root, "create_new", true);

        InsertionMode insertionMode;
        String createdColumn;
        String replacedColumn;

        if (createNew) {
            insertionMode = InsertionMode.APPEND;
            createdColumn = columnName;
            replacedColumn = ExpressionRowMapperSettings.DEFAULT_REPLACEMENT_COLUMN;
        } else {
            insertionMode = InsertionMode.REPLACE_EXISTING;
            createdColumn = ExpressionRowMapperSettings.DEFAULT_CREATED_COLUMN;
            replacedColumn = columnName;
        }

        new ExpressionRowMapperSettings(expression, insertionMode, createdColumn, replacedColumn)
            .saveSettingsTo(modelSettings);
    }

    private static String createSystemMessage(final DataTableSpec tableSpec) {
        return ExpressionKaiNodeInterfaceUtils.buildTableNodeSystemMessage(SYSTEM_PROMPT_INTRO, OUTPUT_DESCRIPTION,
            EXAMPLE, tableSpec);
    }
}
