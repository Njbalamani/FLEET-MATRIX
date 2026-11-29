import { useCallback, useEffect, useMemo, useState } from 'react';
import { CircleDot, Plus, Radio, RefreshCw, Search } from 'lucide-react';
import { api, getAccessToken, getTenantId } from '../api/client';
import { Modal } from '../components/Modal';
import { useToast } from '../components/ToastProvider';
import { Card, DataList, EmptyState, ErrorBanner, PageHeader, PreviewNotice, StatusBadge } from '../components/ui';
import { previewPositions } from '../data/previewData';
import { useApiData } from '../hooks/useApiData';
import { FleetMap } from '../maps/FleetMap';
import type { MapPosition } from '../maps/types';
import { useTrackingSocket } from '../realtime/useTrackingSocket';
import { formatDate, formatNumber, positionFromRecord, positionsFromRecords } from '../utils/format';
import type { VehiclePosition } from '../types';

interface GpsForm {
  vehicleId: string;
  latitude: string;
  longitude: string;
  speedKph: string;
  heading: string;
  recordedAt: string;
  source: string;
}

const emptyGpsForm: GpsForm = {
  vehicleId: '',
  latitude: '',
  longitude: '',
  speedKph: '',
  heading: '',
  recordedAt: '',
  source: 'MANUAL'
};

function decimalOrUndefined(value: string): number | undefined {
  if (!value.trim()) {
    return undefined;
  }
  const parsed = Number(value);
  return Number.isFinite(parsed) ? parsed : undefined;
}

function instantOrUndefined(value: string): string | undefined {
  if (!value) {
    return undefined;
  }
  const parsed = new Date(value);
  return Number.isNaN(parsed.getTime()) ? undefined : parsed.toISOString();
}

export function LiveMapPage() {
  const tracking = useApiData({ fetcher: api.tracking.vehicles, fallback: previewPositions });
  const [positions, setPositions] = useState<MapPosition[]>([]);
  const [selectedId, setSelectedId] = useState<string | null>(null);
  const [query, setQuery] = useState('');
  const [ingestOpen, setIngestOpen] = useState(false);
  const [ingesting, setIngesting] = useState(false);
  const [formError, setFormError] = useState<string | null>(null);
  const [form, setForm] = useState<GpsForm>(emptyGpsForm);
  const toast = useToast();
  const token = getAccessToken();
  const tenantId = getTenantId();

  const handlePosition = useCallback((position: VehiclePosition) => {
    const mapped = positionFromRecord(position);
    if (!mapped) {
      return;
    }
    setPositions((current) => {
      const index = current.findIndex((item) => item.id === mapped.id);
      if (index === -1) {
        return [...current, mapped];
      }
      const next = [...current];
      next[index] = mapped;
      return next;
    });
    setSelectedId(mapped.id);
  }, []);

  function updateForm<K extends keyof GpsForm>(key: K, value: string): void {
    setForm((current) => ({ ...current, [key]: value }));
  }

  async function ingestReading(): Promise<void> {
    const latitude = decimalOrUndefined(form.latitude);
    const longitude = decimalOrUndefined(form.longitude);
    if (!form.vehicleId.trim() || latitude === undefined || longitude === undefined) {
      setFormError('Vehicle ID, latitude, and longitude are required.');
      return;
    }
    setIngesting(true);
    setFormError(null);
    try {
      const created = await api.tracking.ingest({
        vehicleId: form.vehicleId.trim(),
        latitude,
        longitude,
        speedKph: decimalOrUndefined(form.speedKph),
        heading: decimalOrUndefined(form.heading),
        recordedAt: instantOrUndefined(form.recordedAt),
        source: form.source.trim() || 'MANUAL'
      });
      handlePosition(created);
      setIngestOpen(false);
      setForm(emptyGpsForm);
      toast.showSuccess('Reading ingested', 'The new position is now visible on the live map.');
    } catch (cause) {
      const message = cause instanceof Error ? cause.message : 'Unable to ingest GPS reading';
      setFormError(message);
      toast.showError('Reading rejected', message);
    } finally {
      setIngesting(false);
    }
  }

  const socketStatus = useTrackingSocket({
    enabled: Boolean(token),
    token,
    tenantId,
    onPosition: handlePosition
  });

  useEffect(() => {
    const mapped = positionsFromRecords(Array.isArray(tracking.data) ? tracking.data : previewPositions);
    setPositions(mapped);
    setSelectedId((current) => (current && mapped.some((item) => item.id === current) ? current : (mapped[0]?.id ?? null)));
  }, [tracking.data]);

  const filteredPositions = useMemo(() => {
    const normalized = query.trim().toLowerCase();
    if (!normalized) {
      return positions;
    }
    return positions.filter(
      (position) =>
        position.label.toLowerCase().includes(normalized) ||
        position.id.toLowerCase().includes(normalized) ||
        (position.status ?? '').toLowerCase().includes(normalized)
    );
  }, [positions, query]);

  const selected = positions.find((position) => position.id === selectedId) ?? filteredPositions[0] ?? null;
  const simulatedCount = positions.filter((position) => position.simulated).length;

  const statusLabel = token
    ? socketStatus === 'connected'
      ? 'Stream connected'
      : socketStatus === 'error'
        ? 'Stream error — retrying'
        : 'Connecting to stream'
    : 'Not connected';

  return (
    <div className="page-stack">
      <PageHeader
        eyebrow="Telemetry"
        title="Live fleet map"
        description="Track reported vehicle positions and incoming WebSocket updates across your tenant."
        actions={
          <div className="header-status">
            <span className={`connection-pill connection-${socketStatus}`}>
              <Radio size={14} /> {statusLabel}
            </span>
            <button type="button" className="secondary-button" onClick={() => void tracking.reload()}>
              <RefreshCw size={16} /> Refresh
            </button>
            <button type="button" className="primary-button" onClick={() => setIngestOpen(true)}>
              <Plus size={16} /> Ingest GPS
            </button>
          </div>
        }
      />
      <PreviewNotice active={tracking.isOfflinePreview} />
      <ErrorBanner message={tracking.error} onRetry={() => void tracking.reload()} />

      <div className="map-layout">
        <div className="map-primary">
          <FleetMap positions={filteredPositions} height={560} />
          <div className="map-caption">
            <CircleDot size={15} />
            <span>
              {formatNumber(filteredPositions.length)} vehicles shown · {formatNumber(simulatedCount)} marked as
              simulated. Simulated positions are explicitly labelled and never presented as live GPS.
            </span>
          </div>
        </div>

        <div className="map-sidebar">
          <Card title="Vehicle search" subtitle="Select a vehicle to inspect its latest position">
            <div className="input-with-icon search-field">
              <Search size={16} />
              <input
                type="search"
                value={query}
                onChange={(event) => setQuery(event.target.value)}
                placeholder="Search vehicle or status"
              />
            </div>
            <div className="vehicle-list">
              {filteredPositions.length === 0 ? (
                <EmptyState title="No positions available" description="Waiting for reported telemetry." />
              ) : (
                filteredPositions.map((position) => (
                  <button
                    type="button"
                    key={position.id}
                    className={`vehicle-list-item ${selected?.id === position.id ? 'vehicle-list-item-active' : ''}`}
                    onClick={() => setSelectedId(position.id)}
                  >
                    <span className="vehicle-list-dot" />
                    <span className="vehicle-list-copy">
                      <strong>{position.label}</strong>
                      <small>{formatDate(position.updatedAt)}</small>
                    </span>
                    {position.simulated ? <span className="tiny-badge">SIM</span> : null}
                  </button>
                ))
              )}
            </div>
          </Card>

          <Card title="Selected vehicle" subtitle={selected ? selected.id : 'No vehicle selected'}>
            {selected ? (
              <>
                <div className="detail-heading">
                  <strong>{selected.label}</strong>
                  <StatusBadge value={selected.status ?? (selected.simulated ? 'SIMULATED' : 'REPORTED')} />
                </div>
                <DataList
                  items={[
                    { label: 'Latitude', value: formatNumber(selected.latitude, 5) },
                    { label: 'Longitude', value: formatNumber(selected.longitude, 5) },
                    { label: 'Speed', value: `${formatNumber(selected.speedKph)} km/h` },
                    { label: 'Last update', value: formatDate(selected.updatedAt) },
                    { label: 'Source', value: selected.simulated ? 'Simulated' : 'Device reported' }
                  ]}
                />
              </>
            ) : (
              <EmptyState title="No vehicle selected" description="Choose a vehicle from the list." />
            )}
          </Card>
        </div>
      </div>

      <Modal
        open={ingestOpen}
        title="Ingest GPS reading"
        description="Submit a single vehicle position to the tracking service."
        onClose={() => {
          setIngestOpen(false);
          setFormError(null);
        }}
        footer={
          <>
            <button type="button" className="secondary-button" onClick={() => setIngestOpen(false)}>
              Cancel
            </button>
            <button type="button" className="primary-button" disabled={ingesting} onClick={() => void ingestReading()}>
              {ingesting ? 'Submitting...' : 'Ingest reading'}
            </button>
          </>
        }
      >
        {formError ? <ErrorBanner message={formError} /> : null}
        <div className="form-grid">
          <label className="form-grid-full">
            <span className="field-label">Vehicle ID (UUID)</span>
            <input value={form.vehicleId} onChange={(event) => updateForm('vehicleId', event.target.value)} />
          </label>
          <label>
            <span className="field-label">Latitude</span>
            <input type="number" value={form.latitude} onChange={(event) => updateForm('latitude', event.target.value)} />
          </label>
          <label>
            <span className="field-label">Longitude</span>
            <input type="number" value={form.longitude} onChange={(event) => updateForm('longitude', event.target.value)} />
          </label>
          <label>
            <span className="field-label">Speed (km/h)</span>
            <input type="number" value={form.speedKph} onChange={(event) => updateForm('speedKph', event.target.value)} />
          </label>
          <label>
            <span className="field-label">Heading (degrees)</span>
            <input type="number" value={form.heading} onChange={(event) => updateForm('heading', event.target.value)} />
          </label>
          <label>
            <span className="field-label">Recorded at</span>
            <input type="datetime-local" value={form.recordedAt} onChange={(event) => updateForm('recordedAt', event.target.value)} />
          </label>
          <label>
            <span className="field-label">Source</span>
            <input value={form.source} onChange={(event) => updateForm('source', event.target.value)} />
          </label>
        </div>
      </Modal>
    </div>
  );
}
