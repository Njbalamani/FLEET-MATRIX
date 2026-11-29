import type { MapProvider, MapProviderConfig } from './MapProvider';

export class LeafletMapProvider implements MapProvider {
  readonly id = 'leaflet';
  readonly name = 'Leaflet';
  readonly kind = 'LEAFLET' as const;
  readonly tileUrl: string;
  readonly attribution: string;
  readonly maxZoom: number;

  constructor(config: MapProviderConfig) {
    this.tileUrl = config.tileUrl;
    this.attribution = config.attribution;
    this.maxZoom = config.maxZoom ?? 19;
  }

  getTileLayerProps(): { url: string; attribution: string; maxZoom: number; key: string } {
    return {
      url: this.tileUrl,
      attribution: this.attribution,
      maxZoom: this.maxZoom,
      key: `${this.id}:${this.tileUrl}`
    };
  }
}
