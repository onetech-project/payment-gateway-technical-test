import { useWindowDimensions } from 'react-native';

/**
 * Breakpoint helper: the tracker renders a dense table on wide screens (web/desktop)
 * and a stacked card list on narrow screens (mobile), matching the two slide mockups.
 */
export function useResponsive() {
  const { width } = useWindowDimensions();
  const isWide = width >= 768;
  return { width, isWide };
}
