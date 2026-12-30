import type { TransitionKind } from '../motion/Transitions';
import type { SceneId } from '../timeline';

export type TemplateArchetype =
  | 'HookGridTemplate'
  | 'HeroPhoneTemplate'
  | 'SplitStateTemplate'
  | 'PromptToResultTemplate'
  | 'MultiShowcaseTemplate'
  | 'BrandOutroTemplate';

export interface StoryboardEntry {
  id: SceneId;
  template: TemplateArchetype;
  enter: TransitionKind;
  exit: TransitionKind;
  /** Seconds mounted BEFORE musical startSec (half of beat-centered whip overlap) */
  enterOverlapSec: number;
  /** Seconds mounted AFTER musical startSec + durationSec */
  exitOverlapSec: number;
  backdropVariant: 'dark' | 'gallery';
  directorNote: string;
}

/**
 * High-energy v3 cinema storyboard.
 * Generous 0.30s–0.36s beat-centered overlaps over a shared persistent ink backdrop
 * eliminate abrupt seams and let 3D whips, spins, and dives flow continuously.
 */
export const MAIN_STORYBOARD: Record<SceneId, StoryboardEntry> = {
  hook: {
    id: 'hook',
    template: 'HookGridTemplate',
    enter: 'fadeIn',
    exit: 'cameraPushThrough',
    enterOverlapSec: 0,
    exitOverlapSec: 0.32,
    backdropVariant: 'dark',
    directorNote: 'Cluttered alarm app rapid-scroll rockets straight past camera into Scene 2 slam.',
  },
  groupsIntro: {
    id: 'groupsIntro',
    template: 'HeroPhoneTemplate',
    enter: 'cameraPushThrough',
    exit: 'phoneMatchCut',
    enterOverlapSec: 0.32,
    exitOverlapSec: 0.32,
    backdropVariant: 'dark',
    directorNote: 'Macro toggle tap + real 05_group_detail slide -> 54deg mid-air 3D flip into Scene 3.',
  },
  groupsAutoSwitch: {
    id: 'groupsAutoSwitch',
    template: 'SplitStateTemplate',
    enter: 'phoneMatchCut',
    exit: 'depthPullToComposer',
    enterOverlapSec: 0.32,
    exitOverlapSec: 0.34,
    backdropVariant: 'dark',
    directorNote: 'Fast midnight countdown + golden scan-beam swap -> horizontal whip-pan left into AI.',
  },
  aiSection: {
    id: 'aiSection',
    template: 'PromptToResultTemplate',
    enter: 'depthPullToComposer',
    exit: 'inkCurtainMorph',
    enterOverlapSec: 0.34,
    exitOverlapSec: 0.34,
    backdropVariant: 'dark',
    directorNote: '2.15x macro right-tracking typing -> Send tap -> box folds into golden paper airplane -> pierces light phone -> water ripples spawn alarms.',
  },
  focusMode: {
    id: 'focusMode',
    template: 'HeroPhoneTemplate',
    enter: 'inkCurtainMorph',
    exit: 'galleryFanReveal',
    enterOverlapSec: 0.34,
    exitOverlapSec: 0.32,
    backdropVariant: 'dark',
    directorNote: 'Vertical drop-in from Gallery -> 1.72x macro Focus toggle -> pull-back into starburst fan.',
  },
  inkThemes: {
    id: 'inkThemes',
    template: 'MultiShowcaseTemplate',
    enter: 'galleryFanReveal',
    exit: 'heroResolve',
    enterOverlapSec: 0.32,
    exitOverlapSec: 0.36,
    backdropVariant: 'dark',
    directorNote: 'High-energy 3D Coverflow / starburst trio -> vortex recede into brand lockup.',
  },
  endCard: {
    id: 'endCard',
    template: 'BrandOutroTemplate',
    enter: 'heroResolve',
    exit: 'none',
    enterOverlapSec: 0.36,
    exitOverlapSec: 0,
    backdropVariant: 'dark',
    directorNote: 'Heroic punch-in logo lockup with golden shockwave & breathing aura.',
  },
};
