import { Pressable, Text, View } from 'react-native';
import { radius, theme } from '../theme';
import type { Scene } from '../data/scenes';

type Props = {
  scene: Scene;
  onPress: (scene: Scene) => void;
  /** 横向大卡：本期推荐用 */
  featured?: boolean;
};

export function SceneCard({ scene, onPress, featured = false }: Props) {
  return (
    <Pressable
      onPress={() => onPress(scene)}
      style={{
        flexDirection: 'row',
        alignItems: 'center',
        backgroundColor: theme.card,
        borderRadius: radius.card,
        padding: featured ? 22 : 18,
        marginBottom: 14,
      }}>
      <View
        style={{
          width: featured ? 64 : 52,
          height: featured ? 64 : 52,
          borderRadius: featured ? 22 : 18,
          backgroundColor: scene.tint,
          alignItems: 'center',
          justifyContent: 'center',
        }}>
        <Text style={{ fontSize: featured ? 30 : 24 }}>{scene.emoji}</Text>
      </View>

      <View style={{ flex: 1, marginLeft: 16 }}>
        <Text
          style={{
            fontSize: featured ? 19 : 16,
            fontWeight: '600',
            color: theme.text,
          }}>
          {scene.title}
        </Text>
        <Text
          style={{
            marginTop: 5,
            fontSize: 13,
            lineHeight: 19,
            color: theme.textSecondary,
          }}>
          {scene.desc}
        </Text>
      </View>

      <Text style={{ fontSize: 12, color: theme.primary }}>
        {scene.minutes} 分钟
      </Text>
    </Pressable>
  );
}
