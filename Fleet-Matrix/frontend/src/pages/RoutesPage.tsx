import { useMemo, useState } from 'react';
import { MapPin, Navigation, RefreshCw, Search } from 'lucide-react';
import { api } from '../api/client';
import { DataTable, type DataTableColumn } from '../components/DataTable';
import { Card, EmptyState, ErrorBanner, PageHeader, PreviewNotice, StatusBadge } from '../components/ui';
import { previewRouteResult, previewRoutes } from '../data/previewData';
import { FleetMap } from '../maps/FleetMap';
import { formatDate, formatNumber, positionsFromRecords, routeResultToPolyline, routeToPolyline } from '../utils/format';
import type { RouteResponse, RouteResult, RouteStop } from '../types';

const sampleCoordinates = `37.7749,-122.4194,HIGH
37.8044,-122.2712,STANDARD
38.3564,-121.9877,HIGH
38.5816,-121.4944,STANDARD`;

export function RoutesPage() {
  const [routeId, setRouteId] = useState('');
  const [route, setRoute] = useState<RouteResponse>(previewRoutes[0]);
  const [routePreview, setRoutePreview] = useState(true);
  const [routeError, setRouteError] = useState<string | null>(null);
  const [coordinates, setCoordinates] = useState(sampleCoordinates);
  const [optimized, setOptimized] = useState<RouteResult | null>(null);
  const [optimizeError, setOptimizeError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const routePolyline = useMemo(() => {
    if (optimized) {
      return routeResultToPolyline(optimized);
    }
    return routeToPolyline(route);
  }, [optimized, route]);

  const stopPositions = useMemo(() => positionsFromRecords(route.stops ?? []), [route.stops]);

  async function lookupRoute(): Promise<void> {
    if (!routeId.trim()) {
      setRouteError('Enter a route ID to look up.');
      return;
    }
    setBusy(true);
    setRouteError(null);
    try {
      const result = await api.routes.get(routeId.trim());
      setRoute(result);
      setRoutePreview(false);
      setOptimized(null);
    } catch (cause) {
      setRouteError(cause instanceof Error ? cause.message : 'Unable to load route');
    } finally {
      setBusy(false);
    }
  }

  async function optimizeRoute(): Promise<void> {
    setBusy(true);
    setOptimizeError(null);
    try {
      const points = coordinates
        .split('\n')
        .map((line) => line.trim())
        .filter(Boolean)
        .map((line) => {
          const [latitudeText, longitudeText, priority] = line.split(',').map((part) => part.trim());
          const latitude = Number(latitudeText);
          const longitude = Number(longitudeText);
          if (!Number.isFinite(latitude) || !Number.isFinite(longitude)) {
            throw new Error(`Invalid coordinate line: ${line}`);
          }
          return { latitude, longitude, priority: priority || undefined };
        });
      if (points.length < 2) {
        throw new Error('Enter at least two coordinate lines.');
      }
      setOptimized(await api.routes.optimize(points));
    } catch (cause) {
      setOptimizeError(cause instanceof Error ? cause.message : 'Unable to optimize route');
    } finally {
      setBusy(false);
    }
  }

  const stopColumns: Array<DataTableColumn<RouteStop>> = [
    {
      key: 'sequence',
      header: '#',
      width: '60px',
      render: (row) => row.sequence
    },
    {
      key: 'name',
      header: 'Stop',
      render: (row) => <strong>{row.name}</strong>
    },
    {
      key: 'priority',
      header: 'Priority',
      render: (row) => <StatusBadge value={row.priority} />
    },
    {
      key: 'coords',
      header: 'Coordinates',
      render: (row) => `${formatNumber(row.latitude, 4)}, ${formatNumber(row.longitude, 4)}`
    },
    {
      key: 'eta',
      header: 'ETA',
      render: (row) => formatDate(row.eta)
    },
    {
      key: 'distance',
      header: 'Distance',
      align: 'right',
      render: (row) => `${formatNumber(row.distanceFromPreviousKm, 1)} km`
    }
  ];

  return (
    <div className="page-stack">
      <PageHeader
        eyebrow="Planning"
        title="Routes"
        description="Look up a saved route or optimize a sequence of stops using the routing provider."
      />
      <PreviewNotice active={routePreview} label="Sample route preview" />
      <ErrorBanner message={routeError ?? optimizeError} />

      <div className="two-column-layout route-layout">
        <div className="side-stack">
          <Card title="Route lookup" subtitle="The API exposes routes by ID rather than as a list">
            <div className="form-stack">
              <label className="field-label" htmlFor="route-id">Route ID</label>
              <div className="input-with-icon">
                <Search size={16} />
                <input
                  id="route-id"
                  value={routeId}
                  onChange={(event) => setRouteId(event.target.value)}
                  placeholder="Paste a route UUID"
                />
              </div>
              <button type="button" className="primary-button" disabled={busy} onClick={() => void lookupRoute()}>
                Load route
              </button>
            </div>
          </Card>

          <Card title="Route optimizer" subtitle="One latitude,longitude per line">
            <div className="form-stack">
              <label className="field-label" htmlFor="coordinates">Stops</label>
              <textarea
                id="coordinates"
                className="textarea-control"
                rows={7}
                value={coordinates}
                onChange={(event) => setCoordinates(event.target.value)}
              />
              <button type="button" className="secondary-button" disabled={busy} onClick={() => void optimizeRoute()}>
                <Navigation size={16} /> Optimize stops
              </button>
            </div>
          </Card>
        </div>

        <div className="side-stack">
          <Card
            title={optimized ? 'Optimized result' : 'Route overview'}
            subtitle={optimized ? undefined : route.routeNumber}
            action={<StatusBadge value={route.status} />}
          >
            {optimized ? (
              <div className="snapshot-grid tight-grid">
                <div>
                  <span>Total distance</span>
                  <strong>{formatNumber(optimized.totalDistanceKm, 1)} km</strong>
                </div>
                <div>
                  <span>Total duration</span>
                  <strong>{formatNumber(optimized.totalDurationMin)} min</strong>
                </div>
                <div>
                  <span>Legs</span>
                  <strong>{formatNumber(optimized.legs.length)}</strong>
                </div>
              </div>
            ) : (
              <div className="snapshot-grid tight-grid">
                <div>
                  <span>Distance</span>
                  <strong>{formatNumber(route.totalDistanceKm, 1)} km</strong>
                </div>
                <div>
                  <span>Duration</span>
                  <strong>{formatNumber(route.totalDurationMin)} min</strong>
                </div>
                <div>
                  <span>Optimized</span>
                  <strong>{route.optimized ? 'Yes' : 'No'}</strong>
                </div>
              </div>
            )}
            {routePolyline ? (
              <FleetMap positions={stopPositions} routes={[routePolyline]} height={340} />
            ) : (
              <EmptyState title="No route geometry" description="Load a route with stops to see it on the map." />
            )}
          </Card>

          <Card title="Saved route stops" subtitle={routePreview ? 'Sample data' : route.routeNumber}>
            <DataTable
              columns={stopColumns}
              rows={route.stops ?? []}
              rowKey={(row) => String(row.id)}
              emptyTitle="No stops on this route"
            />
          </Card>
        </div>
      </div>

      {optimized ? (
        <Card title="Optimized legs" subtitle="Provider response" action={<RefreshCw size={16} className="muted-icon" />}>
          <ul className="timeline-list">
            {optimized.legs.map((leg, index) => (
              <li key={`${leg.latitude}-${leg.longitude}-${index}`}>
                <div>
                  <strong>Leg {index + 1}</strong>
                  <small>
                    <MapPin size={12} /> {formatNumber(leg.latitude, 4)}, {formatNumber(leg.longitude, 4)}
                  </small>
                </div>
                <span>
                  {formatNumber(leg.distanceKm, 1)} km · {formatNumber(leg.durationMin)} min
                </span>
              </li>
            ))}
          </ul>
        </Card>
      ) : null}

      {optimized === null ? (
        <Card title="Optimization preview" subtitle="Sample result before calling the API">
          <div className="snapshot-grid tight-grid">
            <div>
              <span>Distance</span>
              <strong>{formatNumber(previewRouteResult.totalDistanceKm, 1)} km</strong>
            </div>
            <div>
              <span>Duration</span>
              <strong>{formatNumber(previewRouteResult.totalDurationMin)} min</strong>
            </div>
          </div>
        </Card>
      ) : null}
    </div>
  );
}
