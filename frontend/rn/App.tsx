import { useCallback, useEffect, useRef, useState } from 'react';
import { Animated, ScrollView, StatusBar, Text, View } from 'react-native';
import { SafeAreaProvider, SafeAreaView } from 'react-native-safe-area-context';
import { gulu, type GuluState } from './src/native/gulu';
import { SCENES, type Scene } from './src/data/scenes';
import { SceneCard } from './src/components/SceneCard';
import { radius, spacing, theme } from './src/theme';

/** 剧场：非核心页，用 RN 承载。原生只负责把会话状态递过来。 */
const STATE_LABEL: Record<GuluState, string> = {
  IDLE: '呼噜在打盹',
  CONNECTING: '呼噜在靠近',
  READY: '呼噜在等你',
  LISTENING: '呼噜在听',
  THINKING: '呼噜在想',
  SPEAKING: '呼噜在说',
};

const TOAST_MS = 2200;

function TheaterScreen() {
  const [state, setState] = useState<GuluState>('IDLE');
  const [toast, setToast] = useState<string | null>(null);
  const toastOpacity = useRef(new Animated.Value(0)).current;
  const toastTimer = useRef<ReturnType<typeof setTimeout> | null>(null);

  useEffect(() => {
    try {
      setState(gulu.snapshot().state);
    } catch {
      // 原生桥不可用时保持默认态，页面不该因此白屏
    }
    return gulu.onState(setState);
  }, []);

  useEffect(() => {
    Animated.timing(toastOpacity, {
      toValue: toast ? 1 : 0,
      duration: 220,
      useNativeDriver: true,
    }).start();
  }, [toast, toastOpacity]);

  useEffect(() => {
    return () => {
      if (toastTimer.current) {
        clearTimeout(toastTimer.current);
      }
    };
  }, []);

  const openScene = useCallback((scene: Scene) => {
    if (toastTimer.current) {
      clearTimeout(toastTimer.current);
    }
    setToast(`「${scene.title}」还在排练，先给你记下`);
    toastTimer.current = setTimeout(() => setToast(null), TOAST_MS);
  }, []);

  const [featured, ...rest] = SCENES;

  return (
    <View style={{ flex: 1, backgroundColor: theme.bg }}>
      <StatusBar barStyle="dark-content" backgroundColor={theme.bg} />

      {/* 顶部留白给原生容器的悬浮返回按钮（RnActivity，约 48dp） */}
      <View style={{ paddingHorizontal: spacing.gutter, paddingTop: 64 }}>
        <View style={{ flexDirection: 'row', alignItems: 'flex-start' }}>
          <View style={{ flex: 1 }}>
            <Text style={{ fontSize: 28, fontWeight: '700', color: theme.text }}>剧场</Text>
            <Text
              style={{
                marginTop: 7,
                fontSize: 13,
                letterSpacing: 0.8,
                color: theme.textSecondary,
              }}>
              和呼噜一起演点什么
            </Text>
          </View>

          <View
            style={{
              backgroundColor: theme.primaryPale,
              borderRadius: radius.pill,
              paddingHorizontal: 14,
              paddingVertical: 7,
            }}>
            <Text style={{ fontSize: 12, color: theme.primaryDark }}>
              {STATE_LABEL[state]}
            </Text>
          </View>
        </View>
      </View>

      <ScrollView
        style={{ flex: 1 }}
        contentContainerStyle={{
          paddingHorizontal: spacing.gutter,
          paddingTop: spacing.sectionGap,
          paddingBottom: 44,
        }}
        showsVerticalScrollIndicator={false}>
        <Text style={{ fontSize: 12, color: theme.textSecondary, marginBottom: 12 }}>
          本期推荐
        </Text>
        <SceneCard scene={featured} onPress={openScene} featured />

        <Text
          style={{
            fontSize: 12,
            color: theme.textSecondary,
            marginTop: spacing.sectionGap - 10,
            marginBottom: 12,
          }}>
          全部场景
        </Text>
        {rest.map((scene) => (
          <SceneCard key={scene.id} scene={scene} onPress={openScene} />
        ))}

        <Text
          style={{
            marginTop: 12,
            textAlign: 'center',
            fontSize: 12,
            color: theme.textSecondary,
          }}>
          还有几出在排练，慢慢来
        </Text>
      </ScrollView>

      <Animated.View
        pointerEvents="none"
        style={{
          position: 'absolute',
          left: spacing.gutter,
          right: spacing.gutter,
          bottom: 34,
          opacity: toastOpacity,
          backgroundColor: theme.primary,
          borderRadius: radius.pill,
          paddingVertical: 13,
          paddingHorizontal: 20,
        }}>
        <Text style={{ textAlign: 'center', fontSize: 13, color: theme.card }}>
          {toast ?? ''}
        </Text>
      </Animated.View>
    </View>
  );
}

export default function App() {
  return (
    <SafeAreaProvider>
      <SafeAreaView style={{ flex: 1, backgroundColor: theme.bg }} edges={['top', 'bottom']}>
        <TheaterScreen />
      </SafeAreaView>
    </SafeAreaProvider>
  );
}
