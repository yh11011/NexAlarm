import React from 'react';
import type { PromoCopy } from '../copy/zh-TW';
import { MAIN_STORYBOARD } from '../director/storyboard';
import { BrandOutroTemplate } from '../templates';

export const EndCardScene: React.FC<{ copy: PromoCopy }> = ({ copy }) => {
  const board = MAIN_STORYBOARD.endCard;

  return (
    <BrandOutroTemplate
      brand={copy.brand}
      slogan={copy.slogan}
      planLine={copy.planLine}
      showPlanLine={copy.endCard.showPlanLine}
      enter={board.enter}
    />
  );
};
