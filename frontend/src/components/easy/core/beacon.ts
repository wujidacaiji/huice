type SendBeaconHandle = (sign: string, target?: HTMLElement) => any;

let sendBeaconHandle: SendBeaconHandle | null = null;

export function setBeaconHandle(sendBeaconApi: SendBeaconHandle) {
  sendBeaconHandle = sendBeaconApi;
}

export function beaconHandle(id: string, target?: HTMLElement) {
  if (!sendBeaconHandle) {
    return;
  }
  sendBeaconHandle(id, target);
}

export type { SendBeaconHandle };
