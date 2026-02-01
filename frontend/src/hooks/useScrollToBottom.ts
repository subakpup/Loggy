import { useEffect, useRef } from 'react';
import type { RefObject } from 'react';

export const useScrollToBottom = <T extends HTMLElement>(
  dependency: unknown[]
): RefObject<T | null> => {
  const ref = useRef<T>(null);

  useEffect(() => {
    ref.current?.scrollIntoView({ behavior: 'smooth' });
  }, dependency);

  return ref;
};

export default useScrollToBottom;
