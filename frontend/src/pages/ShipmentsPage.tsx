import { useCallback, useEffect, useMemo, useState } from 'react';
import { Plus, RefreshCw, Search } from 'lucide-react';
import { api } from '../api/client';
import { DataTable, type DataTableColumn } from '../components/DataTable';
import { Modal } from '../components/Modal';
import { useToast } from '../components/ToastProvider';
import { Card, DataList, EmptyState, ErrorBanner, PageHeader, PreviewNotice, StatusBadge } from '../components/ui';
import { previewShipmentTracking, previewShipments } from '../data/previewData';
import { useApiData } from '../hooks/useApiData';
import { FleetMap } from '../maps/FleetMap';
import { formatDate, formatNumber, positionsFromRecords } from '../utils/format';
import type { ShipmentResponse } from '../types';

const statusOptions = ['SCHEDULED', 'IN_TRANSIT', 'DELAYED', 'DELIVERED', 'CANCELLED'];

interface ShipmentForm {
  origin: string;
  destination: string;
  pickupTime: string;
  deliveryTime: string;
  priority: string;
  weightKg: string;
  volumeM3: string;
}

const emptyShipmentForm: ShipmentForm = {
  origin: '',
  destination: '',
  pickupTime: '',
  deliveryTime: '',
  priority: 'STANDARD',
  weightKg: '',
  volumeM3: ''
};

function instantOrUndefined(value: string): string | undefined {
  if (!value) {
    return undefined;
  }
  const parsed = new Date(value);
  return Number.isNaN(parsed.getTime()) ? undefined : parsed.toISOString();
}

function numberOrUndefined(value: string): number | undefined {
  if (!value.trim()) {
    return undefined;
  }
  const parsed = Number(value);
  return Number.isFinite(parsed) ? parsed : undefined;
}

export function ShipmentsPage() {
  const shipments = useApiData({ fetcher: api.shipments.list, fallback: previewShipments });
  const [selectedId, setSelectedId] = useState<string | null>(String(previewShipments[0].id));
  const [query, setQuery] = useState('');
  const [statusFilter, setStatusFilter] = useState('ALL');
  const [statusDraft, setStatusDraft] = useState('SCHEDULED');
  const [actionError, setActionError] = useState<string | null>(null);
  const [actionNotice, setActionNotice] = useState<string | null>(null);
  const [createOpen, setCreateOpen] = useState(false);
  const [creating, setCreating] = useState(false);
  const [formError, setFormError] = useState<string | null>(null);
  const [form, setForm] = useState<ShipmentForm>(emptyShipmentForm);
  const toast = useToast();

  const selectedShipment = useMemo(
    () => (Array.isArray(shipments.data) ? shipments.data : []).find((row) => String(row.id) === selectedId) ?? null,
    [shipments.data, selectedId]
  );

  const tracking = useApiData({
    fetcher: () => api.shipments.track(selectedShipment?.id ?? ''),
    fallback: previewShipmentTracking,
    enabled: Boolean(selectedShipment),
    deps: [selectedShipment?.id]
  });

  useEffect(() => {
    setStatusDraft(selectedShipment?.status ?? 'SCHEDULED');
  }, [selectedShipment?.status]);

  const filtered = useMemo(() => {
    const values = Array.isArray(shipments.data) ? shipments.data : previewShipments;
    const normalized = query.trim().toLowerCase();
    return values.filter((row) => {
      const matchesStatus = statusFilter === 'ALL' || row.status === statusFilter;
      const matchesQuery =
        normalized === '' ||
        [row.shipmentNumber, row.origin, row.destination, row.status]
          .filter(Boolean)
          .some((value) => String(value).toLowerCase().includes(normalized));
      return matchesStatus && matchesQuery;
    });
  }, [shipments.data, query, statusFilter]);

  const reloadAll = useCallback(() => {
    void Promise.all([shipments.reload(), tracking.reload()]);
  }, [shipments.reload, tracking.reload]);

  async function updateStatus(): Promise<void> {
    if (!selectedShipment) {
      return;
    }
    setActionError(null);
    setActionNotice(null);
    try {
      await api.shipments.updateStatus(selectedShipment.id, { status: statusDraft });
      setActionNotice(`Status updated to ${statusDraft}`);
      await shipments.reload();
      await tracking.reload();
      toast.showSuccess('Status updated', `${selectedShipment.shipmentNumber} is now ${statusDraft.toLowerCase()}.`);
    } catch (cause) {
      const message = cause instanceof Error ? cause.message : 'Unable to update shipment status';
      setActionError(message);
      toast.showError('Update failed', message);
    }
  }

  function updateForm<K extends keyof ShipmentForm>(key: K, value: string): void {
    setForm((current) => ({ ...current, [key]: value }));
  }

  async function createShipment(): Promise<void> {
    if (!form.origin.trim() || !form.destination.trim()) {
      setFormError('Origin and destination are required.');
      return;
    }
    setCreating(true);
    setFormError(null);
    try {
      const created = await api.shipments.create({
        origin: form.origin.trim(),
        destination: form.destination.trim(),
        pickupTime: instantOrUndefined(form.pickupTime),
        deliveryTime: instantOrUndefined(form.deliveryTime),
        priority: form.priority,
        weightKg: numberOrUndefined(form.weightKg),
        volumeM3: numberOrUndefined(form.volumeM3)
      });
      setCreateOpen(false);
      setForm(emptyShipmentForm);
      setSelectedId(String(created.id));
      await shipments.reload();
      toast.showSuccess('Shipment created', `${created.shipmentNumber} is ready for planning.`);
    } catch (cause) {
      const message = cause instanceof Error ? cause.message : 'Unable to create shipment';
      setFormError(message);
      toast.showError('Shipment not created', message);
    } finally {
      setCreating(false);
    }
  }

  const stopPositions = useMemo(
    () => positionsFromRecords(tracking.data.stops ?? []),
    [tracking.data]
  );

  const columns: Array<DataTableColumn<ShipmentResponse>> = [
    {
      key: 'shipment',
      header: 'Shipment',
      render: (row) => (
        <div className="cell-stack">
          <strong>{row.shipmentNumber}</strong>
          <small>{row.priority ?? 'STANDARD'}</small>
        </div>
      ),
      sortValue: (row) => row.shipmentNumber
    },
    {
      key: 'route',
      header: 'Origin → destination',
      render: (row) => `${row.origin} → ${row.destination}`,
      sortValue: (row) => row.destination
    },
    {
      key: 'weight',
      header: 'Weight',
      align: 'right',
      render: (row) => `${formatNumber(row.weightKg)} kg`,
      sortValue: (row) => row.weightKg
    },
    {
      key: 'delivery',
      header: 'Delivery window',
      render: (row) => formatDate(row.deliveryTime),
      sortValue: (row) => row.deliveryTime
    },
    {
      key: 'status',
      header: 'Status',
      render: (row) => <StatusBadge value={row.status} />,
      sortValue: (row) => row.status
    }
  ];

  return (
    <div className="page-stack">
      <PageHeader
        eyebrow="Execution"
        title="Shipments"
        description="Monitor shipment progress, checkpoints, delivery events, and status changes."
        actions={
          <div className="header-actions">
            <button type="button" className="secondary-button" onClick={reloadAll}>
              <RefreshCw size={16} /> Refresh
            </button>
            <button type="button" className="primary-button" onClick={() => setCreateOpen(true)}>
              <Plus size={16} /> New shipment
            </button>
          </div>
        }
      />
      <PreviewNotice active={shipments.isOfflinePreview || tracking.isOfflinePreview} />
      {(actionError || shipments.error || tracking.error) ? (
        <ErrorBanner
          message={actionError ?? shipments.error ?? tracking.error}
          onRetry={reloadAll}
        />
      ) : null}
      {actionNotice ? <div className="notice notice-success">{actionNotice}</div> : null}

      <Card
        title="Shipment board"
        subtitle={`${formatNumber(filtered.length)} shipments`}
        action={
          <div className="toolbar">
            <div className="input-with-icon compact-search">
              <Search size={15} />
              <input
                type="search"
                value={query}
                onChange={(event) => setQuery(event.target.value)}
                placeholder="Search shipments"
              />
            </div>
            <select className="select-control" value={statusFilter} onChange={(event) => setStatusFilter(event.target.value)}>
              <option value="ALL">All statuses</option>
              {statusOptions.map((status) => (
                <option key={status} value={status}>
                  {status}
                </option>
              ))}
            </select>
          </div>
        }
      >
        <DataTable
          columns={columns}
          rows={filtered}
          rowKey={(row) => String(row.id)}
          selectedKey={selectedId ?? undefined}
          onRowClick={(row) => setSelectedId(String(row.id))}
          exportName="shipments"
          pageSize={10}
        />
      </Card>

      <div className="two-column-layout shipment-detail-layout">
        <Card title="Shipment detail" subtitle={selectedShipment?.shipmentNumber ?? 'Select a shipment'}>
          {selectedShipment ? (
            <>
              <DataList
                items={[
                  { label: 'Origin', value: selectedShipment.origin },
                  { label: 'Destination', value: selectedShipment.destination },
                  { label: 'Pickup', value: formatDate(selectedShipment.pickupTime) },
                  { label: 'Delivery', value: formatDate(selectedShipment.deliveryTime) },
                  { label: 'Delivered', value: formatDate(selectedShipment.deliveredAt) },
                  {
                    label: 'Assigned vehicle',
                    value: selectedShipment.vehicleId ?? '—'
                  },
                  {
                    label: 'Assigned driver',
                    value: selectedShipment.driverId ?? '—'
                  }
                ]}
              />
              <div className="status-update-row">
                <select
                  className="select-control"
                  value={statusDraft}
                  onChange={(event) => setStatusDraft(event.target.value)}
                  aria-label="New shipment status"
                >
                  {statusOptions.map((status) => (
                    <option key={status} value={status}>
                      {status}
                    </option>
                  ))}
                </select>
                <button type="button" className="primary-button" onClick={() => void updateStatus()}>
                  Update status
                </button>
              </div>
            </>
          ) : (
            <EmptyState title="No shipment selected" />
          )}
        </Card>

        <Card title="Route and checkpoints" subtitle="Planned stops from the tracking service">
          {stopPositions.length > 0 ? <FleetMap positions={stopPositions} height={280} /> : null}
          <ol className="timeline-list numbered-list">
            {(tracking.data.stops ?? []).map((stop) => (
              <li key={String(stop.id)}>
                <div>
                  <strong>{stop.locationName}</strong>
                  <small>{stop.stopType ?? 'STOP'}</small>
                </div>
                <StatusBadge value={stop.status} />
              </li>
            ))}
          </ol>
        </Card>
      </div>

      <Card title="Shipment events" subtitle="Most recent status events">
        {(tracking.data.events ?? []).length === 0 ? (
          <EmptyState title="No events recorded" description="Events appear here as the shipment progresses." />
        ) : (
          <ul className="timeline-list">
            {[...(tracking.data.events ?? [])]
              .sort((left, right) => String(right.occurredAt).localeCompare(String(left.occurredAt)))
              .map((event) => (
                <li key={String(event.id)}>
                  <div>
                    <strong>{event.status}</strong>
                    <small>{event.location ?? event.note ?? 'Location not reported'}</small>
                  </div>
                  <span>{formatDate(event.occurredAt)}</span>
                </li>
              ))}
          </ul>
        )}
      </Card>

      <Modal
        open={createOpen}
        title="New shipment"
        description="Create a shipment and add it to the execution board."
        onClose={() => {
          setCreateOpen(false);
          setFormError(null);
        }}
        footer={
          <>
            <button type="button" className="secondary-button" onClick={() => setCreateOpen(false)}>
              Cancel
            </button>
            <button type="button" className="primary-button" disabled={creating} onClick={() => void createShipment()}>
              {creating ? 'Creating...' : 'Create shipment'}
            </button>
          </>
        }
      >
        {formError ? <ErrorBanner message={formError} /> : null}
        <div className="form-grid">
          <label>
            <span className="field-label">Origin</span>
            <input value={form.origin} onChange={(event) => updateForm('origin', event.target.value)} />
          </label>
          <label>
            <span className="field-label">Destination</span>
            <input value={form.destination} onChange={(event) => updateForm('destination', event.target.value)} />
          </label>
          <label>
            <span className="field-label">Pickup time</span>
            <input type="datetime-local" value={form.pickupTime} onChange={(event) => updateForm('pickupTime', event.target.value)} />
          </label>
          <label>
            <span className="field-label">Delivery time</span>
            <input type="datetime-local" value={form.deliveryTime} onChange={(event) => updateForm('deliveryTime', event.target.value)} />
          </label>
          <label>
            <span className="field-label">Priority</span>
            <select value={form.priority} onChange={(event) => updateForm('priority', event.target.value)}>
              <option value="STANDARD">Standard</option>
              <option value="HIGH">High</option>
              <option value="URGENT">Urgent</option>
              <option value="LOW">Low</option>
            </select>
          </label>
          <label>
            <span className="field-label">Weight (kg)</span>
            <input type="number" value={form.weightKg} onChange={(event) => updateForm('weightKg', event.target.value)} />
          </label>
          <label className="form-grid-full">
            <span className="field-label">Volume (m³)</span>
            <input type="number" value={form.volumeM3} onChange={(event) => updateForm('volumeM3', event.target.value)} />
          </label>
        </div>
      </Modal>
    </div>
  );
}
