import { beforeEach, describe, vi } from "vitest";

import { ROW_FILTER_INITIAL_DATA } from "@/__mocks__/mock-data";
import type { EditorErrorState } from "@/generalDiagnostics";
import {
  describeCommonAppTests,
  mountApp,
} from "../../../test-setup/shared-stubs";
import ExpressionRowFilterApp from "../ExpressionRowFilterApp.vue";
import { DEFAULT_ROW_FILTER_INITIAL_SETTINGS } from "../__mocks__/browser-mock-row-filter-services";

vi.mock("@/languageSupport/registerKnimeExpressionLanguage", () => ({
  default: vi.fn(() => vi.fn()),
}));

const mockedScriptingService = vi.hoisted(() => ({
  sendToService: vi.fn(),
  getInitialData: vi.fn(() => Promise.resolve(ROW_FILTER_INITIAL_DATA)),
  registerSettingsGetterForApply: vi.fn(),
  registerEventHandler: vi.fn(),
}));

vi.mock("@knime/scripting-editor", async () => ({
  ...(await vi.importActual("@knime/scripting-editor")),
  getScriptingService: vi.fn(() => mockedScriptingService),
}));

vi.mock("@/expressionInitialDataService", () => ({
  getRowFilterInitialDataService: vi.fn(() => ({
    getInitialData: vi.fn(() => ROW_FILTER_INITIAL_DATA),
  })),
}));

vi.mock("@/expressionSettingsService", () => ({
  getRowFilterSettingsService: vi.fn(() => ({
    getSettings: vi.fn(() => DEFAULT_ROW_FILTER_INITIAL_SETTINGS),
    registerSettingsGetterForApply: vi.fn(),
  })),
}));

vi.mock("@/rowFilterApp/expressionRowFilterDiagnostics", () => ({
  runRowFilterDiagnostics: vi.fn(() =>
    Promise.resolve({ level: "OK" } satisfies EditorErrorState),
  ),
}));

describe("ExpressionsRowFilterApp.vue", () => {
  const doMount = () => mountApp(ExpressionRowFilterApp);

  beforeEach(() => {
    vi.resetModules();
  });

  describeCommonAppTests(doMount, ROW_FILTER_INITIAL_DATA);
});
