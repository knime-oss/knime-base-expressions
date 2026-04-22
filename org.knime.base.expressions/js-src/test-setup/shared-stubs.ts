import { expect, it } from "vitest";
import { type Component, nextTick } from "vue";
import { flushPromises, mount } from "@vue/test-utils";

import registerKnimeExpressionLanguage from "@/languageSupport/registerKnimeExpressionLanguage";

/**
 * Shared component stubs used across app-level test files.
 */
export const SCRIPTING_EDITOR_STUB = {
  name: "ScriptingEditor",
  template:
    "<div><slot /><slot name='editor' /><slot name='right-pane' /><slot name='code-editor-controls' :showButtonText='true' /></div>",
  props: [
    "language",
    "showControlBar",
    "initialPaneSizes",
    "additionalBottomPaneTabContent",
    "maxPaneSizes",
  ],
} as const;

export const COMMON_APP_STUBS = {
  OutputConsole: true,
  RunButton: true,
  ScriptingEditor: SCRIPTING_EDITOR_STUB,
} as const;

/** Mount an app component with the common stubs. */
export const mountApp = (component: Component) =>
  mount(component, { global: { stubs: COMMON_APP_STUBS } });

/**
 * Shared test cases common to all three expression app test suites.
 * Call inside the `describe` block after defining `doMount`.
 */
export const describeCommonAppTests = (
  doMount: () => ReturnType<typeof mount>,
  initialData: { functionCatalog: unknown },
) => {
  it("renders the ScriptingEditor component with the correct language", async () => {
    const wrapper = doMount();

    await flushPromises();
    await nextTick();

    const scriptingComponent = wrapper.findComponent({
      name: "ScriptingEditor",
    });
    expect(scriptingComponent.exists()).toBeTruthy();
    expect(scriptingComponent.props("language")).toBe("knime-expression");
  });

  it("registers the knime expression language", async () => {
    doMount();

    await flushPromises();

    expect(registerKnimeExpressionLanguage).toHaveBeenCalled();
  });

  it("renders function catalog with data from service", async () => {
    const wrapper = doMount();

    await flushPromises();

    const functionCatalog = wrapper.findComponent({ name: "FunctionCatalog" });
    expect(functionCatalog.exists()).toBeTruthy();
    expect(functionCatalog.props("functionCatalogData")).toEqual(
      initialData.functionCatalog,
    );
  });
};
