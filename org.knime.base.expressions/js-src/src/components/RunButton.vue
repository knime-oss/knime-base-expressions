<script setup lang="ts">
import { computed } from "vue";

import { KdsSplitButton } from "@knime/kds-components";

import { DEFAULT_NUMBER_OF_ROWS_TO_RUN } from "@/common/constants";

interface PropType {
  disabled: boolean;
  showButtonText: boolean;
}

const emit = defineEmits<(event: "run-expressions", rows: number) => void>();

const handleRunExpressions = (rows: number) => {
  emit("run-expressions", rows);
};

const props = defineProps<PropType>();

const buttonLabel = computed(() =>
  props.showButtonText
    ? `Evaluate (${DEFAULT_NUMBER_OF_ROWS_TO_RUN} Rows)`
    : "",
);

const ROW_OPTIONS = [
  { id: "eval-100", text: "Evaluate (100 Rows)", rows: 100 },
  { id: "eval-1000", text: "Evaluate (1000 Rows)", rows: 1000 },
] as const;

const menuItems = ROW_OPTIONS.map(({ id, text }) => ({ id, text }));
</script>

<template>
  <KdsSplitButton
    :disabled="disabled"
    :items="menuItems"
    :label="buttonLabel"
    :aria-label="showButtonText ? undefined : 'Evaluate expressions'"
    leading-icon="execute"
    size="medium"
    variant="filled"
    @click="handleRunExpressions(DEFAULT_NUMBER_OF_ROWS_TO_RUN)"
    @item-click="
      (id: string) =>
        handleRunExpressions(
          ROW_OPTIONS.find((o) => o.id === id)?.rows ??
            DEFAULT_NUMBER_OF_ROWS_TO_RUN,
        )
    "
  />
</template>
