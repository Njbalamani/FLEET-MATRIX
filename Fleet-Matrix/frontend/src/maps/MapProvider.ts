export type MapProviderKind = 'LEAFLET';

export interface MapProvider {
  readonly id: string;
  readonly name: string;
  readonly kind: MapProviderKind;
  readonly tileUrl: string;
  readonly attribution: string;
  readonly maxZoom: number;
  getTileLayerProps(): {
    url: string;
    attribution: string;
    maxZoom: number;
    key: string;
  };
}

export interface MapProviderConfig {
  tileUrl: string;
  attribution: string;
  maxZoom?: number;
}

export const DEFAULT_MAP_TILE_URL = 'https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png';
export const DEFAULT_MAP_ATTRIBUTION = '&copy; OpenStreetMap contributors';
