export interface MapPosition {
  id: string;
  label: string;
  latitude: number;
  longitude: number;
  status?: string;
  speedKph?: number;
  simulated: boolean;
  updatedAt?: string;
}

export interface MapRoutePolyline {
  id: string;
  label?: string;
  points: [number, number][];
  simulated: boolean;
}
