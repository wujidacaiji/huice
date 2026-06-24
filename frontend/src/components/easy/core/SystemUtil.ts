// 跟踪对象回收的函数
// 用法:
// 1. 调用 watchDestruct(obj, "o1")
// 2. 当obj被回收进会打印destructed--> "o1"
function destructCallback(held: unknown) {
  console.info('destructed-->', held);
}

let registry: FinalizationRegistry<unknown>;
// eslint-disable-next-line @typescript-eslint/ban-types
export function watchDestruct(obj: object, held: unknown) {
  if (!registry) {
    registry = new FinalizationRegistry(destructCallback);
  }

  registry.register(obj, held);
}

export function getCallStack() {
  try {
    throw new Error();
  } catch (e: any) {
    return e.stack;
  }
}
