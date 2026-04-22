import { beforeEach, describe, expect, it, vi } from "vitest";
import { nextTick } from "vue";
import { flushPromises } from "@vue/test-utils";

import { KdsButton } from "@knime/kds-components";

import { FLOW_VARIABLE_INITIAL_DATA } from "@/__mocks__/mock-data";
import type { Diagnostic } from "@/generalDiagnostics";
import {
  describeCommonAppTests,
  mountApp,
} from "../../../test-setup/shared-stubs";
import ExpressionFlowVariableApp from "../ExpressionFlowVariableApp.vue";
import { DEFAULT_FLOW_VARIABLE_INITIAL_SETTINGS } from "../__mocks__/browser-mock-flow-variable-services";

vi.mock("@/languageSupport/registerKnimeExpressionLanguage", () => ({
  default: vi.fn(() => vi.fn()),
}));

const mockedScriptingService = vi.hoisted(() => ({
  sendToService: vi.fn(),
  getInitialData: vi.fn(() => Promise.resolve(FLOW_VARIABLE_INITIAL_DATA)),
  registerSettingsGetterForApply: vi.fn(),
  registerEventHandler: vi.fn(),
}));

vi.mock("@knime/scripting-editor", async () => ({
  ...(await vi.importActual("@knime/scripting-editor")),
  getScriptingService: vi.fn(() => mockedScriptingService),
}));

vi.mock("@/expressionInitialDataService", () => ({
  getFlowVariableInitialDataService: vi.fn(() => ({
    getInitialData: vi.fn(() => FLOW_VARIABLE_INITIAL_DATA),
  })),
}));

vi.mock("@/expressionSettingsService", () => ({
  getFlowVariableSettingsService: vi.fn(() => ({
    getSettings: vi.fn(() => DEFAULT_FLOW_VARIABLE_INITIAL_SETTINGS),
    registerSettingsGetterForApply: vi.fn(),
  })),
}));

vi.mock("@/flowVariableApp/expressionFlowVariableDiagnostics", () => ({
  runFlowVariableDiagnostics: vi.fn(() =>
    Promise.resolve([
      {
        errorState: { level: "OK" },
        returnType: { displayName: "BOOLEAN" },
      } satisfies Diagnostic,
    ]),
  ),
}));

describe("ExpressionFlowVariableApp.vue", () => {
  const doMount = () => mountApp(ExpressionFlowVariableApp);

  beforeEach(() => {
    vi.resetModules();
  });

  describeCommonAppTests(doMount, FLOW_VARIABLE_INITIAL_DATA);

  it("renders flow variable selector and check that it is updated when promises are resolved", async () => {
    const wrapper = doMount();

    await flushPromises();
    await nextTick();

    const flowVariableSelector = wrapper.findComponent({
      name: "OutputSelector",
    });

    expect(flowVariableSelector.exists()).toBeTruthy();

    await flushPromises();
    await nextTick();

    expect(flowVariableSelector.props("modelValue")).toEqual({
      create: DEFAULT_FLOW_VARIABLE_INITIAL_SETTINGS.createdFlowVariables[0],
      outputMode: "APPEND",
      replace: DEFAULT_FLOW_VARIABLE_INITIAL_SETTINGS.replacedFlowVariables[0],
    });
  });

  it("enables evaluate button when diagnostics have no errors", async () => {
    const wrapper = doMount();

    await flushPromises();
    await nextTick();

    const button = wrapper.findComponent(KdsButton);
    expect(button.exists()).toBeTruthy();
    expect(button.props("disabled")).toBe(false);
  });

  it("disables evaluate button when diagnostics return syntax errors", async () => {
    const { runFlowVariableDiagnostics } =
      await import("@/flowVariableApp/expressionFlowVariableDiagnostics");
    vi.mocked(runFlowVariableDiagnostics).mockResolvedValue([
      {
        errorState: { level: "ERROR", message: "syntax error" },
        returnType: { displayName: "BOOLEAN" },
      } satisfies Diagnostic,
    ]);

    const wrapper = doMount();

    await flushPromises();
    await nextTick();

    const button = wrapper.findComponent(KdsButton);
    expect(button.exists()).toBeTruthy();
    expect(button.props("disabled")).toBe(true);
  });
});
