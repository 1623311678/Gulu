/** 剧场场景。服务端未接，先用本地假数据占位。 */
export type Scene = {
  id: string;
  emoji: string;
  title: string;
  desc: string;
  minutes: number;
  tint: string;
};

export const SCENES: Scene[] = [
  {
    id: 'rain',
    emoji: '🌧️',
    title: '雨天的窗边',
    desc: '雨声和翻页声，慢慢待一会儿',
    minutes: 30,
    tint: '#DCE6EA',
  },
  {
    id: 'radio',
    emoji: '📻',
    title: '深夜电台',
    desc: '呼噜在读收到的信',
    minutes: 20,
    tint: '#E9E3DA',
  },
  {
    id: 'moon',
    emoji: '🌙',
    title: '一起看月亮',
    desc: '不说话也行，就待着',
    minutes: 15,
    tint: '#E2E5EC',
  },
  {
    id: 'tea',
    emoji: '🍵',
    title: '睡前一杯茶',
    desc: '聊几句，然后好好睡',
    minutes: 10,
    tint: '#EDE7DE',
  },
];
