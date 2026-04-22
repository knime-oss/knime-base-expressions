import { beforeEach, describe, expect, it, vi } from "vitest";
import { nextTick } from "vue";
import { flushPromises } from "@vue/test-utils";

import { ROW_MAPPER_INITIAL_DATA } from "@/__mocks__/mock-data";
import type { Diagnostic } from "@/generalDiagnostics";
import {
  describeCommonAppTests,
  mountApp,
} from "../../../test-setup/shared-stubs";
import ExpressionRowMapperApp from "../ExpressionRowMapperApp.vue";
import { DEFAULT_ROW_MAPPER_INITIAL_SETTINGS } from "../__mocks__/browser-mock-row-mapper-services";

vi.mock("@/languageSupport/registerKnimeExpressionLanguage", () => ({
  default: vi.fn(() => vi.fn()),
}));

const mockedScriptingService = vi.hoisted(() => ({
  sendToService: vi.fn(),
  getInitialData: vi.fn(() => Promise.resolve(ROW_MAPPER_INITIAL_DATA)),
  registerSettingsGetterForApply: vi.fn(),
  registerEventHandler: vi.fn(),
}));

vi.mock("@knime/scripting-editor", async () => ({
  ...(await vi.importActual("@knime/scripting-editor")),
  getScriptingService: vi.fn(() => mockedScriptingService),
}));

vi.mock("@/expressionInitialDataService", () => ({
  getRowMapperInitialDataService: vi.fn(() => ({
    getInitialData: vi.fn(() => ROW_MAPPER_INITIAL_DATA),
  })),
}));

vi.mock("@/expressionSettingsService", () => ({
  getRowMapperSettingsService: vi.fn(() => ({
    getSettings: vi.fn(() => DEFAULT_ROW_MAPPER_INITIAL_SETTINGS),
    registerSettingsGetterForApply: vi.fn(),
  })),
}));

vi.mock("@/rowMapperApp/expressionRowMapperDiagnostics", () => ({
  runRowMapperDiagnostics: vi.fn(() =>
    Promise.resolve([
      {
        errorState: { level: "OK" },
        returnType: { displayName: "BOOLEAN" },
      } satisfies Diagnostic,
    ]),
  ),
  runColumnOutputDiagnostics: vi.fn(() => Promise.resolve([])),
}));

describe("ExpressionRowMapperApp.vue", () => {
  const doMount = () => mountApp(ExpressionRowMapperApp);

  beforeEach(() => {
    vi.resetModules();
  });

  describeCommonAppTests(doMount, ROW_MAPPER_INITIAL_DATA);

  it("renders column selector and check that it is updated when promises are resolved", async () => {
    const wrapper = doMount();

    await flushPromises();
    await nextTick();

    const columnSelector = wrapper.findComponent({
      name: "OutputSelector",
    });

    expect(columnSelector.exists()).toBeTruthy();

    await flushPromises();
    await nextTick();

    expect(columnSelector.props("modelValue")).toEqual({
      create: DEFAULT_ROW_MAPPER_INITIAL_SETTINGS.createdColumns[0],
      outputMode: "APPEND",
      replace: DEFAULT_ROW_MAPPER_INITIAL_SETTINGS.replacedColumns[0],
    });
  });
});
