import { afterEach, describe, expect, it } from "vitest";
import { enableAutoUnmount, shallowMount } from "@vue/test-utils";

import { KdsSplitButton } from "@knime/kds-components";

import { DEFAULT_NUMBER_OF_ROWS_TO_RUN } from "@/common/constants";
import RunButton from "../RunButton.vue";

describe("RunButton", () => {
  enableAutoUnmount(afterEach);

  const doMount = (props?: Partial<InstanceType<typeof RunButton>["$props"]>) =>
    shallowMount(RunButton, {
      props: {
        disabled: false,
        showButtonText: true,
        ...props,
      },
    });

  it("emits run-expressions with default row count on primary click", () => {
    const wrapper = doMount();
    wrapper.findComponent(KdsSplitButton).vm.$emit("click");
    expect(wrapper.emitted("run-expressions")).toEqual([
      [DEFAULT_NUMBER_OF_ROWS_TO_RUN],
    ]);
  });

  it("emits run-expressions with 100 rows on item-click eval-100", () => {
    const wrapper = doMount();
    wrapper.findComponent(KdsSplitButton).vm.$emit("item-click", "eval-100");
    expect(wrapper.emitted("run-expressions")).toEqual([[100]]);
  });

  it("emits run-expressions with 1000 rows on item-click eval-1000", () => {
    const wrapper = doMount();
    wrapper.findComponent(KdsSplitButton).vm.$emit("item-click", "eval-1000");
    expect(wrapper.emitted("run-expressions")).toEqual([[1000]]);
  });

  it("falls back to default row count for unknown item-click id", () => {
    const wrapper = doMount();
    wrapper.findComponent(KdsSplitButton).vm.$emit("item-click", "unknown-id");
    expect(wrapper.emitted("run-expressions")).toEqual([
      [DEFAULT_NUMBER_OF_ROWS_TO_RUN],
    ]);
  });

  it("disables the button when disabled is true", () => {
    const wrapper = doMount({ disabled: true });
    expect(wrapper.findComponent(KdsSplitButton).props("disabled")).toBe(true);
  });

  it("enables the button when disabled is false", () => {
    const wrapper = doMount({ disabled: false });
    expect(wrapper.findComponent(KdsSplitButton).props("disabled")).toBe(false);
  });

  it("shows button text when showButtonText is true", () => {
    const wrapper = doMount({ showButtonText: true });
    expect(wrapper.findComponent(KdsSplitButton).props("label")).toBe(
      `Evaluate (${DEFAULT_NUMBER_OF_ROWS_TO_RUN} Rows)`,
    );
  });

  it("hides button text when showButtonText is false", () => {
    const wrapper = doMount({ showButtonText: false });
    expect(wrapper.findComponent(KdsSplitButton).props("label")).toBe("");
  });
});
