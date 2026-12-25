import { useVideoConfig } from 'remotion';

export type AspectMode = 'portrait' | 'landscape';

export interface SceneLayout {
  mode: AspectMode;
  width: number;
  height: number;
  isLandscape: boolean;
  /** Standard phone mockup dimensions */
  phoneWidth: number;
  phoneHeight: number;
  /** Safe outer padding */
  padX: number;
  padY: number;
  /** Typography sizes */
  headlineSize: number;
  subSize: number;
}

export const useSceneLayout = (): SceneLayout => {
  const { width, height } = useVideoConfig();
  const isLandscape = width > height;

  if (isLandscape) {
    // 1920 x 1080
    return {
      mode: 'landscape',
      width,
      height,
      isLandscape: true,
      phoneWidth: 420,
      phoneHeight: 880,
      padX: 110,
      padY: 72,
      headlineSize: 66,
      subSize: 28,
    };
  }

  // 1080 x 1920
  return {
    mode: 'portrait',
    width,
    height,
    isLandscape: false,
    phoneWidth: 590,
    phoneHeight: 1230,
    padX: 72,
    padY: 112,
    headlineSize: 64,
    subSize: 29,
  };
};
