import { useEffect } from 'react';
import L from 'leaflet';
import { MapContainer, Marker, Polyline, Popup, TileLayer, Tooltip, useMap } from 'react-leaflet';
import 'leaflet/dist/leaflet.css';
import type { MapPosition, MapRoutePolyline } from './types';
import { formatDate, formatNumber } from '../utils/format';
import { createMapProvider } from './mapConfig';

const markerIcon = L.divIcon({
  className: 'fleet-map-marker',
  html: '<span class="fleet-map-dot"></span>',
  iconSize: [18, 18],
  iconAnchor: [9, 9]
});

const defaultCenter: [number, number] = [37.8, -121.9];

function FitMap({ positions, routes }: { positions: MapPosition[]; routes: MapRoutePolyline[] }) {
  const map = useMap();

  useEffect(() => {
    const points: [number, number][] = [
      ...positions.map((position) => [position.latitude, position.longitude] as [number, number]),
      ...routes.flatMap((route) => route.points)
    ];
    if (points.length === 0) {
      return;
    }
    map.fitBounds(L.latLngBounds(points), { padding: [48, 48], maxZoom: 13 });
  }, [map, positions, routes]);

  return null;
}

export function FleetMap({
  positions,
  routes = [],
  height = 520
}: {
  positions: MapPosition[];
  routes?: MapRoutePolyline[];
  height?: number;
}) {
  const provider = createMapProvider();
  const tiles = provider.getTileLayerProps();

  return (
    <div className="map-frame" style={{ height }}>
      <MapContainer center={defaultCenter} zoom={6} scrollWheelZoom className="fleet-map">
        <TileLayer url={tiles.url} attribution={tiles.attribution} maxZoom={tiles.maxZoom} key={tiles.key} />
        <FitMap positions={positions} routes={routes} />
        {routes.map((route) => (
          <Polyline
            key={route.id}
            positions={route.points}
            pathOptions={{ color: '#38bdf8', weight: 3, opacity: 0.75, dashArray: route.simulated ? '6 6' : undefined }}
          >
            {route.label ? <Tooltip sticky>{route.label}</Tooltip> : null}
          </Polyline>
        ))}
        {positions.map((position) => (
          <Marker
            key={position.id}
            position={[position.latitude, position.longitude]}
            icon={markerIcon}
          >
            <Popup>
              <strong>{position.label}</strong>
              <br />
              <span>{position.status ?? 'Position reported'}</span>
              <br />
              <span>Speed: {formatNumber(position.speedKph)} km/h</span>
              {position.updatedAt ? (
                <>
                  <br />
                  <span>Updated: {formatDate(position.updatedAt)}</span>
                </>
              ) : null}
              {position.simulated ? (
                <>
                  <br />
                  <span className="map-simulated">Simulated position</span>
                </>
              ) : null}
            </Popup>
            <Tooltip direction="top" offset={[0, -10]}>
              {position.label}
              {position.simulated ? ' · simulated' : ''}
            </Tooltip>
          </Marker>
        ))}
      </MapContainer>
      <div className="map-legend">
        <span className="legend-item">
          <span className="legend-dot legend-live" /> Reported position
        </span>
        <span className="legend-item">
          <span className="legend-line" /> Route
        </span>
      </div>
    </div>
  );
}
