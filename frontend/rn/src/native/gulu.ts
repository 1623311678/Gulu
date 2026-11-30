import { NativeEventEmitter } from 'react-native';
import NativeGulu from '../../specs/NativeGulu';

/** 与 docs/protocol.md §4 一一对应。 */
export type GuluState =
  | 'IDLE'
  | 'CONNECTING'
  | 'READY'
  | 'LISTENING'
  | 'THINKING'
  | 'SPEAKING';

export type SessionSnapshot = {
  state: GuluState;
  sessionId: string | null;
};

const emitter = new NativeEventEmitter(NativeGulu);

export const gulu = {
  start(sessionId: string = String(Date.now())) {
    NativeGulu.startSession(sessionId);
  },
  stop() {
    NativeGulu.stopSession();
  },
  interrupt() {
    NativeGulu.interrupt();
  },
  snapshot(): SessionSnapshot {
    return JSON.parse(NativeGulu.getSessionSnapshot());
  },
  /** 原生持有唯一状态，这里只订阅，不自己算状态。 */
  onState(callback: (state: GuluState) => void) {
    const subscription = emitter.addListener('GuluEvent', (event: { type: string; state: GuluState }) => {
      if (event?.type === 'state') {
        callback(event.state);
      }
    });
    return () => subscription.remove();
  },
};
