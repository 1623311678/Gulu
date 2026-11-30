/**
 * RN 工程只提供 JS（页面代码），原生壳在 ../../android。
 * 这里显式声明 packageName，让 autolinking 生成的
 * ReactNativeApplicationEntryPoint 指到宿主 App 的 BuildConfig。
 */
module.exports = {
  project: {
    android: {
      packageName: 'com.gulu.app',
    },
  },
};
