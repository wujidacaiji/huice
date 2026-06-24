import { watch, nextTick, Ref, h, render, onBeforeUnmount, ref } from 'vue';
import { ElButton, ElInput } from 'element-plus';
import { CascaderOption, CascaderProps } from 'element-plus';

type Ops<T = any> = {
  cascaderRef: Ref<any>;
  cascaderProps?: CascaderProps;
  getOptionData: () => CascaderOption[];
  getSelectedList: () => T[];
  setSelected: (data: T[]) => void;
  showSelectButton?: boolean;
  showFilterInput?: boolean;
  filterHandle: (v: string, enterNum?: number) => void;
  isShownPanel: Ref<boolean>;
  filterAllItems: boolean;
  filteredTotalNum: Ref<number>;
};

function getHideClass(isShow = false) {
  return isShow ? '' : ' hide';
}

function isEmitPath(cascaderProps: Ops['cascaderProps']) {
  return cascaderProps?.emitPath !== false;
}

function getLeafInEmitPath<T = any>(item: T) {
  const _ = item as T[];
  return _[_.length - 1];
}
function getLeafValue<T = any>(data: T[], cascaderProps: Ops['cascaderProps']) {
  if (!isEmitPath(cascaderProps)) {
    return data;
  }
  return data.map((item) => {
    return getLeafInEmitPath(item);
  });
}

function iteratorCascaderData(
  data: CascaderOption[],
  cascaderProps: Ops['cascaderProps'],
  callback: (data: CascaderOption, parentValue: any[]) => void,
  parentValue: any[] = []
) {
  const childKey = cascaderProps?.children || 'children';
  const valueKey = cascaderProps?.value || 'value';
  for (const item of data) {
    callback(item, parentValue);
    const child = item[childKey] as CascaderOption[];
    if (child && child.length) {
      iteratorCascaderData(child, cascaderProps, callback, [
        ...parentValue,
        item[valueKey]
      ]);
    }
  }
}

function getValueList<T = any>(
  data: CascaderOption[],
  cascaderProps: Ops['cascaderProps']
) {
  const valueKey = cascaderProps?.value || 'value';
  const childKey = cascaderProps?.children || 'children';
  const result: T[] = [];
  if (!isEmitPath(cascaderProps)) {
    iteratorCascaderData(data, cascaderProps, (item: CascaderOption) => {
      const child = item[childKey] as CascaderOption[];
      if (!child?.length) {
        result.push(item[valueKey] as T);
      }
    });
  } else {
    iteratorCascaderData(
      data,
      cascaderProps,
      (item: CascaderOption, parent: any[]) => {
        const child = item[childKey] as CascaderOption[];
        if (!child?.length) {
          const _ = [...parent, item[valueKey]] as T[];
          result.push(_);
        }
      }
    );
  }
  return result;
}

function getCascaderPanelContainer(
  cascaderRef: Ops['cascaderRef']
): HTMLElement | null {
  return cascaderRef.value?.cascaderPanelRef;
}

function appendButtonsContainer(
  cascaderRef: Ops['cascaderRef'],
  buttonsContainer: HTMLElement
) {
  const cascaderPanel = getCascaderPanelContainer(cascaderRef);
  if (!cascaderPanel) {
    return;
  }
  cascaderPanel.appendChild(buttonsContainer);
}

function useCascaderSelectContainer<V = any>(ops: Ops<V>) {
  if (!ops.cascaderProps?.multiple) {
    return;
  }

  const buttonsContainer = document.createElement('div');
  buttonsContainer.className = 'buttons-container';

  let mutationObserver: MutationObserver | null = null;
  function watchPanelShownStatus(cascaderRef: Ops['cascaderRef']) {
    const cascaderPanel = getCascaderPanelContainer(cascaderRef);
    if (!cascaderPanel) {
      return;
    }
    const suggestionPanel = cascaderPanel.querySelector(
      '.el-cascader__suggestion-panel'
    ) as HTMLElement;
    if (!suggestionPanel) {
      return;
    }
    mutationObserver = new MutationObserver((entries) => {
      for (const entry of entries) {
        if (entry.type == 'attributes' && entry.target == suggestionPanel) {
          if (suggestionPanel.style.display == 'none') {
            renderButtons(buttonsContainer);
          } else {
            renderButtons(buttonsContainer, true);
          }
        }
      }
    });
    mutationObserver.observe(suggestionPanel, {
      attributes: true,
      childList: false,
      subtree: false
    });
  }

  function selectAll() {
    const list = getValueList<V>(ops.getOptionData(), ops.cascaderProps);
    ops.setSelected(list);
  }

  function resetSelect() {
    ops.setSelected([]);
  }

  function reverseSelect() {
    const list = getValueList<V>(ops.getOptionData(), ops.cascaderProps);
    const selectedLeafValue = getLeafValue<V>(
      ops.getSelectedList(),
      ops.cascaderProps
    );
    const selectMap = selectedLeafValue.reduce((result, id) => {
      result[id] = true;
      return result;
    }, {} as Record<V, boolean>);

    const result: V[] = [];
    for (const item of list) {
      let value: V;
      if (!isEmitPath(ops.cascaderProps)) {
        value = item;
      } else {
        value = getLeafInEmitPath(item);
      }
      if (!selectMap[value]) {
        result.push(item);
      }
    }
    ops.setSelected(result);
  }

  function closeDropdown() {
    // 隐藏下拉选项
    // 文档中提供的blur方法并未生效
    const bubblesCapture = {
      bubbles: false
    };
    const mouseDownEvent = new CustomEvent('mousedown', bubblesCapture);
    const mouseUpEvent = new CustomEvent('mouseup', bubblesCapture);
    document.dispatchEvent(mouseDownEvent);
    document.dispatchEvent(mouseUpEvent);
  }

  const filterWord = ref('');
  const enterNum = ref(0);

  const setFilterNum = () => {
    if (!ops.filterAllItems) {
      return;
    }

    const numDom = buttonsContainer?.querySelector('.filter-result-num');
    if (numDom) {
      if (!filterWord.value) {
        numDom.innerHTML = ``;
        return;
      }
      if (!ops.filteredTotalNum.value) {
        numDom.innerHTML = `0 / 0`;
        return;
      }
      numDom.innerHTML = `${
        (enterNum.value % ops.filteredTotalNum.value) + 1
      } / ${ops.filteredTotalNum.value}`;
    }
  };

  watch([enterNum, ops.filteredTotalNum, filterWord], setFilterNum);

  function buttonsVNode() {
    const { showFilterInput, showSelectButton, filterAllItems } = ops;
    return h('div', [
      h(
        ElButton,
        {
          size: 'small',
          onClick: (event) => {
            if (!showSelectButton) {
              return;
            }
            event.stopPropagation();
            selectAll();
          },
          class: `plain${getHideClass(showSelectButton)}`
        },
        () => '全选'
      ),
      h(
        ElButton,
        {
          size: 'small',
          onClick: (event) => {
            if (!showSelectButton) {
              return;
            }
            event.stopPropagation();
            reverseSelect();
          },
          class: `plain${getHideClass(showSelectButton)}`
        },
        () => '反选'
      ),
      h(ElInput, {
        placeholder: '搜索',
        clearable: true,
        modelValue: filterWord.value,
        'onUpdate:modelValue': (value) => {
          filterWord.value = value;
        },
        onInput: (v) => {
          enterNum.value = 0;
          ops.filterHandle(filterWord.value);
        },
        onKeydown: (e: any) => {
          if (e.key === 'Enter' && ops.filterAllItems) {
            enterNum.value = enterNum.value + 1;
            ops.filterHandle(filterWord.value, enterNum.value);
          }
        },
        class: `filter-input${getHideClass(showFilterInput)}`
      }),
      h('div', {
        class: `filter-result-num${getHideClass(
          showFilterInput && filterAllItems
        )}`
      }),
      h(
        ElButton,
        {
          size: 'small',
          onClick: (event) => {
            if (!showSelectButton) {
              return;
            }
            event.stopPropagation();
            resetSelect();
          },
          class: `reset plain${getHideClass(showSelectButton)}`
        },
        () => '重置'
      ),
      h(
        ElButton,
        {
          type: 'primary',
          size: 'small',
          onClick: (event) => {
            if (!showSelectButton) {
              return;
            }
            event.stopPropagation();
            closeDropdown();
          },
          class: `primary${getHideClass(showSelectButton)}`
        },
        () => '确定'
      )
    ]);
  }

  watch(filterWord, () => {
    renderButtons(buttonsContainer);
  });

  function renderButtons(buttonsContainer: HTMLElement, remove?: boolean) {
    if (!remove) {
      render(buttonsVNode(), buttonsContainer);
    } else {
      render(null, buttonsContainer);
    }
  }

  function startRenderButtons() {
    appendButtonsContainer(ops.cascaderRef, buttonsContainer);
    renderButtons(buttonsContainer);
    watchPanelShownStatus(ops.cascaderRef);
  }

  function removeRenderedButtons() {
    if (mutationObserver) {
      mutationObserver.disconnect();
      mutationObserver = null;
    }
  }

  onBeforeUnmount(() => {
    removeRenderedButtons();
  });

  watch(ops.cascaderRef, () => {
    if (ops.cascaderRef.value) {
      nextTick(() => {
        startRenderButtons();
      });
    } else {
      removeRenderedButtons();
    }
  });

  watch(ops.isShownPanel, (val) => {
    if (val) {
      nextTick(() => {
        const panel = getCascaderPanelContainer(ops.cascaderRef);
        const input = panel?.querySelector(
          '.filter-input input'
        ) as HTMLInputElement;
        input?.focus();
      });
    } else {
      filterWord.value = '';
      ops.filterHandle('');
    }
  });
}

export default useCascaderSelectContainer;
