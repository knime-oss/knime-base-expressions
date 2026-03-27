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
package org.knime.base.expressions.node;

import java.io.IOException;

import org.knime.core.data.DataTableSpec;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NotConfigurableException;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.node.workflow.NodeContext;
import org.knime.core.webui.node.dialog.kai.KaiNodeInterface;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * Shared utilities for the expression node {@link KaiNodeInterface} implementations.
 *
 * @author Adrian Nembach, KNIME GmbH, Konstanz, Germany
 */
@SuppressWarnings("restriction")
public final class ExpressionKaiNodeInterfaceUtils {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private ExpressionKaiNodeInterfaceUtils() {
        // utility class
    }

    /**
     * Builds the system message for table-based expression nodes (row mapper, row filter).
     *
     * @param intro the node-specific introductory paragraph
     * @param outputDescription the node-specific output description section
     * @param example the node-specific example section
     * @param tableSpec the input table spec
     * @return the full system message string
     */
    public static String buildTableNodeSystemMessage(final String intro, final String outputDescription,
        final String example, final DataTableSpec tableSpec) {
        var sb = new StringBuilder();
        sb.append(intro);
        sb.append(buildTableNodeLanguageReference());
        sb.append("\n\n");
        sb.append(outputDescription);
        sb.append(example);
        sb.append("# Input Data\n\n");
        sb.append("These columns are available: ");
        sb.append(stringifyTableSpec(tableSpec));
        sb.append("\n\nThese flow variables are available: ");
        sb.append(stringifyFlowVariables());
        return sb.toString();
    }

    /**
     * Builds the expression language reference for table nodes (row mapper, row filter).
     *
     * @return the language reference string including column access and aggregations
     */
    public static String buildTableNodeLanguageReference() {
        var sb = new StringBuilder();
        sb.append(ExpressionDocumentation.DATA_ACCESS_DOCUMENTATION).append("\n\n");
        sb.append(ExpressionDocumentation.LANGUAGE_DOCUMENTATION).append("\n\n");
        sb.append(ExpressionDocumentation.generateConstantsDocumentation()).append("\n\n");
        sb.append(ExpressionDocumentation.generateFunctionsDocumentation()).append("\n\n");
        sb.append(ExpressionDocumentation.generateAggregationsDocumentation()).append("\n\n");
        sb.append(ExpressionDocumentation.generateDateTimeDocumentation());
        return sb.toString();
    }

    /**
     * Builds the expression language reference for the flow variable node.
     *
     * @return the language reference string without column access or aggregations
     */
    public static String buildFlowVariableNodeLanguageReference() {
        var sb = new StringBuilder();
        sb.append("# Accessing flow variables\n\n");
        sb.append("Flow variables can be accessed via $$[\"flow variable name\"].\n\n");
        sb.append(ExpressionDocumentation.LANGUAGE_DOCUMENTATION).append("\n\n");
        sb.append(ExpressionDocumentation.generateConstantsDocumentation()).append("\n\n");
        sb.append(ExpressionDocumentation.generateFunctionsDocumentation()).append("\n\n");
        sb.append(ExpressionDocumentation.generateDateTimeDocumentation());
        return sb.toString();
    }

    /**
     * Formats a table spec as "col1 (TYPE1), col2 (TYPE2)".
     *
     * @param spec the table spec
     * @return the formatted string
     */
    public static String stringifyTableSpec(final DataTableSpec spec) {
        var sb = new StringBuilder();
        var first = true;
        for (var col : spec) {
            if (!first) {
                sb.append(", ");
            }
            sb.append(col.getName()).append(" (").append(col.getType().getName()).append(")");
            first = false;
        }
        return sb.toString();
    }

    /**
     * Formats the available flow variables as "name (TYPE), name2 (TYPE2)". Accesses flow variables via
     * {@link NodeContext}.
     *
     * @return the formatted flow variables string
     */
    public static String stringifyFlowVariables() {
        var nc = NodeContext.getContext().getNodeContainer();
        var stack = nc.getFlowObjectStack();
        if (stack == null) {
            return "No flow variables available.";
        }
        var vars = stack.getAllAvailableFlowVariables();
        if (vars.isEmpty()) {
            return "No flow variables available.";
        }
        var sb = new StringBuilder();
        var first = true;
        for (var fv : vars.values()) {
            if (!first) {
                sb.append(", ");
            }
            sb.append(fv.getName()).append(" (").append(fv.getVariableType().toString()).append(")");
            first = false;
        }
        return sb.toString();
    }

    /**
     * Parses the JSON response into a JsonNode.
     *
     * @param response the JSON response string
     * @return the root JSON node
     * @throws InvalidSettingsException if the response is not valid JSON
     */
    public static JsonNode parseJsonObject(final String response) throws InvalidSettingsException {
        try {
            var root = MAPPER.readTree(response);
            if (root == null || !root.isObject()) {
                throw new InvalidSettingsException("The K-AI response must be a JSON object.");
            }
            return root;
        } catch (IOException ex) {
            throw new InvalidSettingsException("The K-AI response is not valid JSON.", ex);
        }
    }

    /**
     * Extracts a required string field from a JSON node.
     *
     * @param root the JSON node
     * @param field the field name
     * @return the string value
     * @throws InvalidSettingsException if the field is missing or not a string
     */
    public static String requireString(final JsonNode root, final String field) throws InvalidSettingsException {
        var node = root.get(field);
        if (node == null || !node.isTextual()) {
            throw new InvalidSettingsException("The K-AI response must contain a '%s' string field.".formatted(field));
        }
        return node.textValue();
    }

    /**
     * Extracts an optional string field from a JSON node.
     *
     * @param root the JSON node
     * @param field the field name
     * @param defaultValue the default value if the field is missing
     * @return the string value or the default
     */
    public static String optionalString(final JsonNode root, final String field, final String defaultValue) {
        var node = root.get(field);
        if (node == null || !node.isTextual()) {
            return defaultValue;
        }
        return node.textValue();
    }

    /**
     * Extracts an optional boolean field from a JSON node.
     *
     * @param root the JSON node
     * @param field the field name
     * @param defaultValue the default value if the field is missing
     * @return the boolean value or the default
     */
    public static boolean optionalBoolean(final JsonNode root, final String field, final boolean defaultValue) {
        var node = root.get(field);
        if (node == null || !node.isBoolean()) {
            return defaultValue;
        }
        return node.booleanValue();
    }

    /**
     * Extracts a DataTableSpec from the input specs.
     *
     * @param specs the port object specs
     * @return the table spec
     * @throws NotConfigurableException if no table spec is available
     */
    public static DataTableSpec getTableSpec(final PortObjectSpec[] specs) throws NotConfigurableException {
        if (specs.length == 0 || !(specs[0] instanceof DataTableSpec tableSpec)) {
            throw new NotConfigurableException("Can't configure expression node without the input table spec.");
        }
        return tableSpec;
    }
}
