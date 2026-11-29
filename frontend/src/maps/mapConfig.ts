import {
  DEFAULT_MAP_ATTRIBUTION,
  DEFAULT_MAP_TILE_URL,
  type MapProvider
} from './MapProvider';
import { LeafletMapProvider } from './LeafletMapProvider';

export function createMapProvider(env: ImportMetaEnv = import.meta.env): MapProvider {
  const requested = (env.VITE_MAP_PROVIDER || 'LEAFLET').trim().toUpperCase();
  if (requested !== 'LEAFLET') {
    throw new Error(`Unsupported VITE_MAP_PROVIDER "${requested}". Supported provider: LEAFLET.`);
  }
  return new LeafletMapProvider({
    tileUrl: (env.VITE_MAP_TILE_URL || DEFAULT_MAP_TILE_URL).trim(),
    attribution: (env.VITE_MAP_ATTRIBUTION || DEFAULT_MAP_ATTRIBUTION).trim()
  });
}
