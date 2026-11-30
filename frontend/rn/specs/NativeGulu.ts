import type { TurboModule } from 'react-native';
import { TurboModuleRegistry } from 'react-native';

/**
 * 原生桥：会话只有一份状态，在原生侧，RN 只读快照 / 发动作。
 * 事件通道见 src/native/gulu.ts（原生 emit 'GuluEvent'）。
 */
export interface Spec extends TurboModule {
  startSession(sessionId: string): void;
  stopSession(): void;
  interrupt(): void;
  getSessionSnapshot(): string;
  addListener(eventName: string): void;
  removeListeners(count: number): void;
}

export default TurboModuleRegistry.getEnforcing<Spec>('NativeGulu');
