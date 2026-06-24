import { computed, watch, Ref, render, h, onMounted, VNode } from 'vue';
import { ElButton, ElInput } from 'element-plus';
import { Icons } from './Icons';
import { debounce, cloneDeep } from 'lodash-es';

/**
 * 根据下拉文字长度动态修改下拉宽宽度
 * popper-options的custom-style计算宽度后需自己调整下拉位置（尤其placement）故先使用动态样式
 */
const easySelectV2StyleId = 'easy-select-v2-dropdown-width';
const padding = '52px';
const createDropdownSelector = (className: string) => {
  return `.${className} .el-select-dropdown__list`;
};
const addDropdownWidthStyle = (
  className: string,
  value: string | number,
  customWidth?: boolean
) => {
  let style: HTMLStyleElement | null = document.getElementById(
    easySelectV2StyleId
  ) as HTMLStyleElement;
  if (!style) {
    style = document.createElement('style');
    style.id = easySelectV2StyleId;
    document.head.appendChild(style);
  }
  const sheet = style.sheet!;
  const rules = sheet.cssRules;
  const selector = createDropdownSelector(className);
  for (let i = 0; i < rules.length; i++) {
    const rule = rules[i] as any;
    if (rule.selectorText == selector) {
      return;
    }
  }
  if (!customWidth) {
    sheet.insertRule(
      `${selector}{ width: calc(${value}em + ${padding}) !important; min-width: 300px; max-width: 660px }`,
      rules.length
    );
  } else {
    sheet.insertRule(
      `${selector}{ width: ${value} !important; }`,
      rules.length
    );
  }
};

const calcLengthByCharacter = (str: string) => {
  str = str || '';
  const asciiReg = /\w+/g;
  const asciiLength = [...str.matchAll(asciiReg)].flat().join('').length;
  const characterLength = str.length - asciiLength;
  return Math.ceil(characterLength + asciiLength / 2);
};

// 隐藏下拉选项
// 文档中提供的blur方法并未生效
const bubblesCapture = {
  bubbles: false
};
const mouseDownEvent = new CustomEvent('mousedown', bubblesCapture);
const mouseUpEvent = new CustomEvent('mouseup', bubblesCapture);
const triggerElementPlusClickOutsideEvent = () => {
  document.dispatchEvent(mouseDownEvent);
  document.dispatchEvent(mouseUpEvent);
};

type Ops = {
  filterList?: boolean; // filter过滤时，是否支持使用逗号分隔查询多个匹配字段
  editor?: boolean; // 是否为可编辑的下拉项
  clearFilter: (isShow: boolean) => void; // 清空过滤条件函数
  elSelect: Ref<any>; // el-select组件实例
  config?: 'default' | 'popper'; // 筛选条件展示配置项
  filter: (value: string) => void; // 下拉项过滤函数
  multiple?: boolean; // 是否可多选
  retainFilterWhenSelectChange?: boolean; // 选择项发生变化时是否保留上次筛选结果
  setSelectedValue: (value: number[]) => void; // 设置选中值函数
  getSelectedValue: () => number[]; // 获取已选值函数
  footerMiddleSlot?: () => VNode;
  footerLineSlot?: () => VNode;
  optionsList: Ref<any>;
  popperWidth?: string;
  disabledOptionIds?: Ref<(number | string)[] | undefined>;
};
/**
 * 添加el-select-v2过滤条件及全选按钮
 */
function useSelectV2Filter(optionsData: Ref<any[]>, props: Ops) {
  const dropListWidth = computed(() => {
    if (props.popperWidth) {
      const popperWidth = props.popperWidth;
      const selector = `easy-select-v2-dropdown-list-cwidth-${popperWidth}`;
      addDropdownWidthStyle(selector, popperWidth, true);
      return selector;
    }
    let maxLength = 0;
    for (const item of optionsData.value) {
      if (item.hidden) {
        continue;
      }
      const label = item.label;
      maxLength = Math.max(maxLength, calcLengthByCharacter(label));
    }
    const selector = `easy-select-v2-dropdown-list-width-${maxLength}`;
    addDropdownWidthStyle(selector, maxLength);
    return selector;
  });

  type OptionItem = {
    label: string;
    value: any;
    id: number | string;
    disabled?: boolean;
    [key: string]: any;
  };

  const appendSelectionOption = ref<OptionItem[]>([]);

  const isNoData = ref(false);
  const emptyOption = {
    label: '无数据',
    id: Number.MIN_SAFE_INTEGER,
    value: Number.MIN_SAFE_INTEGER,
    disabled: true,
    isEmptyOption: true
  };
  const editorOption = {
    label: '',
    id: Number.MIN_SAFE_INTEGER + 1,
    value: Number.MIN_SAFE_INTEGER + 1,
    disabled: true,
    isCreateOption: true
  };
  const appendOperation = () => {
    const _editorOption = props.editor ? [editorOption] : [];
    if (!optionsData.value.length) {
      isNoData.value = true;
      appendSelectionOption.value = [..._editorOption, emptyOption];
    } else {
      isNoData.value = false;
      if (!props.disabledOptionIds?.value?.length) {
        appendSelectionOption.value = [..._editorOption, ...optionsData.value];
      } else {
        const disabledOptionIds = props.disabledOptionIds.value;
        const cloneData = cloneDeep(optionsData.value);
        cloneData.map((item) => {
          if (disabledOptionIds.includes(item.id)) {
            item.disabled = true;
          }
        });
        appendSelectionOption.value = [..._editorOption, ...cloneData];
      }
    }
  };
  appendOperation();

  watch(
    [optionsData, props.disabledOptionIds],
    () => {
      appendOperation();
    },
    {
      deep: true
    }
  );

  const filterInputText = ref('');

  const visibleChangeHandle = (isShow: boolean) => {
    props.clearFilter(isShow);
    filterInputText.value = '';
    if (isShow) {
      nextTick(() => {
        focusFilterInput();
      });
    }
  };

  const selectChange = () => {
    // props?.filterList 时，当前筛选结果全选才清空，选择一个时不清空
    const _selectedValue = props.getSelectedValue();
    const v = Array.isArray(_selectedValue) ? _selectedValue : [_selectedValue];
    const selectSet = new Set<number>(v);
    const _appendSelectionOption = Object.values(appendSelectionOption.value);
    const _allAppendSelectionOption = _appendSelectionOption
      .filter((item) => !item.disabled)
      .map((item) => item.id);
    const hasAll = _allAppendSelectionOption.every((item) =>
      selectSet.has(item)
    );
    let selectAllClear = true;
    if (!!props?.filterList) {
      if (selectSet.size > 0 && _allAppendSelectionOption.length > 0) {
        selectAllClear = hasAll;
      } else {
        selectAllClear = false;
      }
    }

    if (!props.retainFilterWhenSelectChange && selectAllClear) {
      props.clearFilter(false);
      filterInputText.value = '';
      const input = props.elSelect.value!.input;
      if (input) {
        nextTick(() => {
          // 清空输入框
          input.value = '';
          input.dispatchEvent(new Event('input'));
        });
      }
    }
  };

  const closeDropdown = () => {
    triggerElementPlusClickOutsideEvent();
  };

  const getPopoverDOM = (): HTMLElement => {
    return (props.elSelect.value as any)?.popperRef;
  };

  /**
   * el-select-v2存在个问题
   * 过滤筛选项智能通过修改options来实现 filter-method亦是如此
   * 这样导致的问题为已选中的项如果在过滤时被过滤出去 就会将已选择的项回显为空
   * 故这里通过修改dom结构来回显第一个选中的项
   */
  const _setSelectedShowWhenFilter = (filterWord?: string) => {
    // if (!filterWord) {
    //   return;
    // }
    const container = props.elSelect.value.selectRef;
    if (!container) {
      return;
    }
    const selectedValue = props.getSelectedValue();
    if (!selectedValue) {
      return;
    }
    let firstSelectedValue: number | string | null = null;
    let showSelectedTextContainer: HTMLElement | null = null;
    if (!Array.isArray(selectedValue)) {
      firstSelectedValue = selectedValue;
      showSelectedTextContainer = container.querySelector(
        '.el-select-v2__placeholder'
      );
    }
    if (Array.isArray(selectedValue) && selectedValue.length) {
      firstSelectedValue = selectedValue[0];
      showSelectedTextContainer = container.querySelector(
        '.el-select-v2__selected-item .el-tag .el-select-v2__tags-text'
      );
    }

    if (!firstSelectedValue || !showSelectedTextContainer) {
      return;
    }

    const result = props.optionsList.value?.find(
      (item: any) => item.id == firstSelectedValue
    );
    if (!result) {
      return;
    }
    showSelectedTextContainer.innerText = result.label;
  };

  const setSelectedShowWhenFilter = debounce(_setSelectedShowWhenFilter, 10);

  /**
   * 当前版本element-plus的虚拟下拉不支持header/footer插槽(2.5.2支持)
   * 这里先通过插入dom渲染出过滤条件和全选/反选按钮
   */
  let filterContainer: HTMLDivElement = null!;
  let buttonsContainer: HTMLDivElement = null!;
  const filterVNode = () => {
    if (props.config === 'popper') {
      return h('div', { class: 'select-v2-filter-input' }, [
        h(ElInput, {
          modelValue: filterInputText.value,
          'onUpdate:modelValue': (value) => {
            filterInputText.value = value;
          },
          onInput: (v) => {
            props.filter(v);
          },
          clearable: true,
          placeholder: props?.filterList ? '输入多个以逗号分隔' : '搜索目标',
          prefixIcon: Icons.easySearchSearch
        })
      ]);
    }
    return null;
  };

  const renderFilterNode = () => {
    render(filterVNode(), filterContainer);
  };
  const focusFilterInput = () => {
    const input = filterContainer?.querySelector(
      '.el-input__inner'
    ) as HTMLInputElement;
    if (input) {
      input.focus();
    }
  };

  watch(filterInputText, () => {
    renderFilterNode();
    setSelectedShowWhenFilter(filterInputText.value);
  });

  const buttonsVNode = () => {
    if (props.config === 'popper' && props.multiple) {
      return h('div', { class: 'select-v2-bottom-buttons-container' }, [
        h('div', { class: 'footer-line' }, [props.footerLineSlot?.()]),
        h('div', { class: 'select-v2-bottom-buttons' }, [
          h(
            ElButton,
            {
              size: 'small',
              onClick: (event) => {
                event.stopPropagation();
                selectAll();
              },
              class: 'plain'
            },
            () => '全选'
          ),
          h(
            ElButton,
            {
              size: 'small',
              onClick: (event) => {
                event.stopPropagation();
                reverseSelect();
              },
              class: 'plain'
            },
            () => '反选'
          ),
          h('div', { class: 'footer-middle' }, [props.footerMiddleSlot?.()]),
          h(
            ElButton,
            {
              size: 'small',
              onClick: (event) => {
                event.stopPropagation();
                resetSelect();
              },
              class: 'reset plain'
            },
            () => '重置'
          ),
          h(
            ElButton,
            {
              type: 'primary',
              size: 'small',
              onClick: (event) => {
                event.stopPropagation();
                closeDropdown();
              },
              class: 'primary'
            },
            () => '确定'
          )
        ])
      ]);
    }
    return null;
  };

  const renderButtonNode = () => {
    render(buttonsVNode(), buttonsContainer);
  };

  watch(
    () => props.footerMiddleSlot?.(),
    () => {
      renderButtonNode();
    }
  );

  watch(
    () => props.footerLineSlot?.(),
    () => {
      renderButtonNode();
    }
  );

  // 全选所有dropdown项
  const selectAll = () => {
    const selectSet = new Set<number>(props.getSelectedValue());
    for (let item of Object.values(appendSelectionOption.value)) {
      if (item.disabled) {
        continue;
      }
      selectSet.add(item.id as number);
    }
    props.setSelectedValue([...selectSet]);
  };

  // 反选dropdown
  const reverseSelect = () => {
    const selectedValue = props.getSelectedValue();
    const result: number[] = [];
    for (let item of Object.values(appendSelectionOption.value)) {
      if (!selectedValue?.includes(item.id as number) && !item.disabled) {
        result.push(item.id as number);
      }
    }
    props.setSelectedValue(result);
  };

  const resetSelect = () => {
    props.setSelectedValue([]);
  };

  onMounted(() => {
    const dom = getPopoverDOM();
    filterContainer = document.createElement('div');
    filterContainer.classList.add('filter-container');
    dom?.insertAdjacentElement('afterbegin', filterContainer);
    renderFilterNode();
    buttonsContainer = document.createElement('div');
    buttonsContainer.classList.add('buttons-container');
    dom?.insertAdjacentElement('beforeend', buttonsContainer);
    renderButtonNode();
  });

  return {
    visibleChangeHandle,
    dropListWidth,
    isNoData,
    appendSelectionOption,
    filterInputText,
    selectChange,
    selectAll,
    reverseSelect,
    resetSelect
  };
}

export default useSelectV2Filter;
