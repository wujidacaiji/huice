<template>
  <transition name="fade-in-linear" @after-leave="$emit('vanish')">
    <el-overlay
      v-show="visible"
      :z-index="zIndex"
      :overlay-class="[ns.is('message-box'), modalClass]"
      :mask="modal"
    >
      <div
        role="dialog"
        aria-modal="true"
        :class="`${ns.namespace.value}-overlay-message-box`"
        @click="overlayEvent.onClick"
        @mousedown="overlayEvent.onMousedown"
        @mouseup="overlayEvent.onMouseup"
        style="overflow-x: hidden"
      >
        <xel-focus-trap
          loop
          :trapped="visible"
          :focus-trap-el="rootRef"
          :focus-start-el="focusStartRef"
          @release-requested="onCloseRequested"
        >
          <div
            ref="rootRef"
            :class="[ns.b(), customClass, ns.is('draggable', draggable)]"
            :style="{
              ...customStyle,
              position: positionType,
              left: `${left}px`,
              top: `${top}px`
            }"
            tabindex="-1"
            @click.stop=""
          >
            <div ref="headerRef" :class="ns.e('header')">
              <div :class="ns.e('title')">
                <component :is="header" v-if="header" />
                <span v-else>{{ title }}</span>
              </div>
              <button
                v-if="showClose"
                type="button"
                :class="ns.e('headerbtn')"
                :aria-label="t('el.messagebox.close')"
                @click="
                  handleAction(distinguishCancelAndClose ? 'close' : 'cancel')
                "
                @keydown.prevent.enter="
                  handleAction(distinguishCancelAndClose ? 'close' : 'cancel')
                "
              >
                <el-icon :class="ns.e('close')">
                  <Close />
                </el-icon>
              </button>
            </div>
            <div
              :id="contentId"
              :class="ns.e('content')"
              :footer="!noFooter || footer ? '' : undefined"
            >
              <div :class="ns.e('container')">
                <div :class="ns.e('message')">
                  <slot />
                </div>
              </div>
            </div>
            <div v-if="!noFooter || footer" :class="ns.e('btns')">
              <component :is="footer" v-if="footer" />

              <template v-else>
                <el-button
                  v-if="showCancelButton"
                  :loading="cancelButtonLoading"
                  :class="[cancelButtonClass]"
                  :round="roundButton"
                  :size="btnSize"
                  @click="handleAction('cancel')"
                  @keydown.prevent.enter="handleAction('cancel')"
                >
                  {{ cancelButtonText || t('el.messagebox.cancel') }}
                </el-button>
                <el-button
                  v-show="showConfirmButton"
                  ref="confirmRef"
                  type="primary"
                  :loading="confirmButtonLoading"
                  :class="[confirmButtonClasses]"
                  :round="roundButton"
                  :disabled="confirmButtonDisabled"
                  :size="btnSize"
                  @click="handleAction('confirm')"
                  @keydown.prevent.enter="handleAction('confirm')"
                >
                  {{ confirmButtonText || t('el.messagebox.confirm') }}
                </el-button>
              </template>
            </div>
          </div>
        </xel-focus-trap>
      </div>
    </el-overlay>
  </transition>
</template>

<script lang="ts">
import {
  computed,
  defineComponent,
  nextTick,
  onBeforeUnmount,
  onMounted,
  reactive,
  ref,
  toRefs,
  watch,
  ComponentPublicInstance,
  PropType,
  provide
} from 'vue';

import {
  TrapFocus,
  useId,
  useLockscreen,
  useSameTarget,
  useGlobalComponentSettings,
  ComponentSize,
  ElButton,
  ElOverlay,
  ElIcon
  //useRestoreActive
} from 'element-plus';

import { Close } from '@element-plus/icons-vue';
import { useDraggable } from '@vueuse/core';
import useCenterPosition from './useCenterPosition';

import type { Action, MessageBoxState } from './message-box.type';

export default defineComponent({
  name: 'EyMessageBox',
  directives: {
    TrapFocus
  },
  components: { Close, ElOverlay },
  inheritAttrs: false,
  props: {
    buttonSize: {
      type: String as PropType<ComponentSize>,
      default: 'default'
    },
    modal: {
      type: Boolean,
      default: true
    },
    lockScroll: {
      type: Boolean,
      default: true
    },
    showClose: {
      type: Boolean,
      default: true
    },
    closeOnClickModal: {
      type: Boolean,
      default: true
    },
    closeOnPressEscape: {
      type: Boolean,
      default: true
    },
    closeOnHashChange: {
      type: Boolean,
      default: true
    },
    draggable: Boolean,
    roundButton: {
      default: false,
      type: Boolean
    },
    container: {
      type: String, // default append to body
      default: 'body'
    }
  },
  emits: ['vanish', 'action'],
  setup(props, { emit }) {
    // const popup = usePopup(props, doClose)
    const {
      locale,
      zIndex,
      ns,
      size: btnSize
    } = useGlobalComponentSettings(
      'message-box',
      computed(() => props.buttonSize)
    );

    const { t } = locale;
    const { nextZIndex } = zIndex;

    // s represents state
    const state = reactive<MessageBoxState>({
      // autofocus element when open message-box
      autofocus: true,
      beforeClose: null,
      callback: null,
      cancelButtonText: '',
      cancelButtonClass: '',
      confirmButtonText: '',
      confirmButtonClass: '',
      customClass: '',
      customStyle: {},
      distinguishCancelAndClose: false,

      modalFade: true,
      modalClass: '',
      showCancelButton: false,
      showConfirmButton: true,
      title: '',
      header: undefined,
      footer: undefined,
      noFooter: false,
      action: '' as Action,
      confirmButtonLoading: false,
      cancelButtonLoading: false,
      confirmButtonDisabled: false,

      // refer to: https://github.com/ElemeFE/element/commit/2999279ae34ef10c373ca795c87b020ed6753eed
      // seemed ok for now without this state.
      // isOnComposition: false, // temporary remove
      zIndex: nextZIndex()
    });

    const contentId = useId();
    const inputId = useId();

    const rootRef = ref<HTMLElement>();
    const headerRef = ref<HTMLElement>();
    const focusStartRef = ref<HTMLElement>();
    const inputRef = ref<ComponentPublicInstance>();
    const confirmRef = ref<ComponentPublicInstance>();

    const confirmButtonClasses = computed(() => state.confirmButtonClass);

    const visible = ref(false);

    watch(
      () => visible.value,
      (val) => {
        if (val) {
          if (state.autofocus) {
            focusStartRef.value = confirmRef.value?.$el ?? rootRef.value;
          } else {
            focusStartRef.value = rootRef.value;
          }

          state.zIndex = nextZIndex();
        }
      }
    );

    const draggable = computed(() => props.draggable);
    let hasDraged = false;
    type Position = 'static' | 'relative' | 'absolute' | 'sticky' | 'fixed';
    const positionType = ref<Position | undefined>('static');
    const left = ref(0);
    const top = ref(0);
    let dragWatcher: ReturnType<typeof watch> | null = null;

    onMounted(async () => {
      if (!draggable.value) {
        return;
      }
      await nextTick();
      const headerDom = headerRef.value;
      const { leftPositon, topPosition } = useCenterPosition(rootRef.value);
      const { x, y } = useDraggable(headerDom);
      positionType.value = 'absolute';
      left.value = leftPositon.value;
      top.value = topPosition.value;

      watch([leftPositon, topPosition], ([newX, newY]) => {
        if (hasDraged) {
          return;
        }
        left.value = newX;
        top.value = newY;
      });

      dragWatcher = watch([x, y], ([newX, newY]) => {
        left.value = newX;
        if (newY < 0) {
          newY = 0;
          y.value = 0;
        }
        top.value = newY;
        hasDraged = true;
      });
    });

    onBeforeUnmount(() => {
      if (dragWatcher) {
        dragWatcher();
      }
    });

    onMounted(async () => {
      await nextTick();
      if (props.closeOnHashChange) {
        window.addEventListener('hashchange', doClose);
      }
    });

    onBeforeUnmount(() => {
      if (props.closeOnHashChange) {
        window.removeEventListener('hashchange', doClose);
      }
    });

    function doClose() {
      if (!visible.value) return;
      visible.value = false;

      nextTick(() => {
        if (state.action) emit('action', state.action);
      });
    }

    const handleWrapperClick = async () => {
      if (props.closeOnClickModal) {
        await handleAction(
          state.distinguishCancelAndClose ? 'close' : 'cancel'
        );
      }
    };

    const overlayEvent = useSameTarget(handleWrapperClick);

    const handleAction = async (action: Action) => {
      state.action = action;

      if (state.beforeClose) {
        await state.beforeClose(action, state, doClose);
      } else {
        doClose();
      }
    };

    const handleClose = async () => {
      await handleAction('close');
    };

    // when close on press escape is disabled, pressing esc should not callout
    // any other message box and close any other dialog-ish elements
    // e.g. Dialog has a close on press esc feature, and when it closes, it calls
    // props.beforeClose method to make a intermediate state by callout a message box
    // for some verification or alerting. then if we allow global event liek this
    // to dispatch, it could callout another message box.
    const onCloseRequested = async () => {
      if (props.closeOnPressEscape) {
        await handleClose();
      }
    };

    // locks the screen to prevent scroll
    if (props.lockScroll) {
      useLockscreen(visible);
    }

    // restore to prev active element.
    // useRestoreActive(visible);

    // 提供给PopupCloseButton
    provide('PopupContainer', handleClose);

    return {
      ...toRefs(state),
      ns,
      overlayEvent,
      visible,
      contentId,
      inputId,
      btnSize,
      confirmButtonClasses,
      rootRef,
      focusStartRef,
      headerRef,
      inputRef,
      confirmRef,
      doClose, // for outside usage
      handleClose, // for out side usage
      onCloseRequested,
      handleWrapperClick,
      handleAction,
      t,
      positionType,
      left,
      top
    };
  }
});
</script>
