import { useCallback, useMemo, useState } from 'react';
import { Plus, RefreshCw, Search, Wrench } from 'lucide-react';
import { api } from '../api/client';
import { DataTable, type DataTableColumn } from '../components/DataTable';
import { Modal } from '../components/Modal';
import { useToast } from '../components/ToastProvider';
import { Card, ErrorBanner, MetricCard, PageHeader, PreviewNotice, StatusBadge } from '../components/ui';
import {
  previewAvailability,
  previewDocuments,
  previewVehicles
} from '../data/previewData';
import { useApiData } from '../hooks/useApiData';
import { formatDate, formatNumber } from '../utils/format';
import type { VehicleResponse } from '../types';

interface VehicleForm {
  registrationNumber: string;
  vin: string;
  make: string;
  model: string;
  modelYear: string;
  vehicleType: string;
  capacityKg: string;
  odometerKm: string;
  gpsDeviceId: string;
}

const emptyVehicleForm: VehicleForm = {
  registrationNumber: '',
  vin: '',
  make: '',
  model: '',
  modelYear: '',
  vehicleType: '',
  capacityKg: '',
  odometerKm: '',
  gpsDeviceId: ''
};

function numericOrUndefined(value: string): number | undefined {
  if (!value.trim()) {
    return undefined;
  }
  const parsed = Number(value);
  return Number.isFinite(parsed) ? parsed : undefined;
}

export function FleetPage() {
  const vehicles = useApiData({ fetcher: api.fleet.vehicles, fallback: previewVehicles });
  const availability = useApiData({ fetcher: api.fleet.availability, fallback: previewAvailability });
  const documents = useApiData({ fetcher: () => api.fleet.expiringDocuments(30), fallback: previewDocuments });
  const [selectedId, setSelectedId] = useState<string | null>(String(previewVehicles[0].id));
  const [query, setQuery] = useState('');
  const [actionError, setActionError] = useState<string | null>(null);
  const [createOpen, setCreateOpen] = useState(false);
  const [creating, setCreating] = useState(false);
  const [formError, setFormError] = useState<string | null>(null);
  const [form, setForm] = useState<VehicleForm>(emptyVehicleForm);
  const toast = useToast();

  const selectedVehicle = useMemo(
    () => (Array.isArray(vehicles.data) ? vehicles.data : []).find((vehicle) => String(vehicle.id) === selectedId) ?? null,
    [vehicles.data, selectedId]
  );

  const maintenance = useApiData({
    fetcher: () => api.fleet.maintenance(selectedVehicle?.id ?? ''),
    fallback: [],
    enabled: Boolean(selectedVehicle),
    deps: [selectedVehicle?.id]
  });

  const filtered = useMemo(() => {
    const values = Array.isArray(vehicles.data) ? vehicles.data : previewVehicles;
    const normalized = query.trim().toLowerCase();
    if (!normalized) {
      return values;
    }
    return values.filter((vehicle) =>
      [vehicle.registrationNumber, vehicle.make, vehicle.model, vehicle.status]
        .filter(Boolean)
        .some((value) => String(value).toLowerCase().includes(normalized))
    );
  }, [vehicles.data, query]);

  const reloadAll = useCallback(() => {
    void Promise.all([vehicles.reload(), availability.reload(), documents.reload(), maintenance.reload()]);
  }, [vehicles.reload, availability.reload, documents.reload, maintenance.reload]);

  async function changeAvailability(status: string): Promise<void> {
    if (!selectedVehicle) {
      return;
    }
    setActionError(null);
    try {
      await api.fleet.setAvailability(selectedVehicle.id, status);
      await vehicles.reload();
      await availability.reload();
      toast.showSuccess('Availability updated', `${selectedVehicle.registrationNumber} is now ${status.toLowerCase()}.`);
    } catch (cause) {
      const message = cause instanceof Error ? cause.message : 'Unable to update vehicle availability';
      setActionError(message);
      toast.showError('Update failed', message);
    }
  }

  function updateForm<K extends keyof VehicleForm>(key: K, value: string): void {
    setForm((current) => ({ ...current, [key]: value }));
  }

  async function createVehicle(): Promise<void> {
    if (!form.registrationNumber.trim()) {
      setFormError('Registration number is required.');
      return;
    }
    setCreating(true);
    setFormError(null);
    try {
      const created = await api.fleet.create({
        registrationNumber: form.registrationNumber.trim(),
        vin: form.vin.trim() || undefined,
        make: form.make.trim() || undefined,
        model: form.model.trim() || undefined,
        modelYear: numericOrUndefined(form.modelYear),
        vehicleType: form.vehicleType.trim() || undefined,
        capacityKg: numericOrUndefined(form.capacityKg),
        odometerKm: numericOrUndefined(form.odometerKm),
        gpsDeviceId: form.gpsDeviceId.trim() || undefined
      });
      setCreateOpen(false);
      setForm(emptyVehicleForm);
      setSelectedId(String(created.id));
      await Promise.all([vehicles.reload(), availability.reload()]);
      toast.showSuccess('Vehicle created', `${created.registrationNumber} added to the fleet registry.`);
    } catch (cause) {
      const message = cause instanceof Error ? cause.message : 'Unable to create vehicle';
      setFormError(message);
      toast.showError('Vehicle not created', message);
    } finally {
      setCreating(false);
    }
  }

  const isPreview =
    vehicles.isOfflinePreview || availability.isOfflinePreview || documents.isOfflinePreview || maintenance.isOfflinePreview;

  const columns: Array<DataTableColumn<VehicleResponse>> = [
    {
      key: 'registration',
      header: 'Vehicle',
      render: (row) => (
        <div className="cell-stack">
          <strong>{row.registrationNumber}</strong>
          <small>{[row.make, row.model].filter(Boolean).join(' ') || '—'}</small>
        </div>
      ),
      sortValue: (row) => row.registrationNumber
    },
    {
      key: 'type',
      header: 'Type',
      render: (row) => row.vehicleType ?? '—',
      sortValue: (row) => row.vehicleType
    },
    {
      key: 'status',
      header: 'Status',
      render: (row) => <StatusBadge value={row.status} />,
      sortValue: (row) => row.status
    },
    {
      key: 'odometer',
      header: 'Odometer',
      align: 'right',
      render: (row) => `${formatNumber(row.odometerKm)} km`,
      sortValue: (row) => row.odometerKm
    },
    {
      key: 'gps',
      header: 'GPS device',
      render: (row) => row.gpsDeviceId ?? '—',
      sortValue: (row) => row.gpsDeviceId
    }
  ];

  return (
    <div className="page-stack">
      <PageHeader
        eyebrow="Assets"
        title="Fleet"
        description="Vehicle registry, availability summary, maintenance history, and expiring documents."
        actions={
          <div className="header-actions">
            <button type="button" className="secondary-button" onClick={reloadAll}>
              <RefreshCw size={16} /> Refresh
            </button>
            <button type="button" className="primary-button" onClick={() => setCreateOpen(true)}>
              <Plus size={16} /> Add vehicle
            </button>
          </div>
        }
      />
      <PreviewNotice active={isPreview} />
      <ErrorBanner
        message={actionError ?? vehicles.error ?? availability.error ?? documents.error ?? maintenance.error}
        onRetry={reloadAll}
      />

      <div className="metric-grid compact-grid">
        <MetricCard label="Total vehicles" value={formatNumber(availability.data.total)} tone="info" />
        <MetricCard label="Available" value={formatNumber(availability.data.available)} tone="success" />
        <MetricCard label="On trip" value={formatNumber(availability.data.onTrip)} />
        <MetricCard label="Out of service" value={formatNumber(availability.data.outOfService)} tone="warning" />
      </div>

      <div className="two-column-layout">
        <Card
          title="Vehicle registry"
          subtitle={`${formatNumber(filtered.length)} vehicles`}
          action={
            <div className="input-with-icon compact-search">
              <Search size={15} />
              <input
                type="search"
                value={query}
                onChange={(event) => setQuery(event.target.value)}
                placeholder="Search fleet"
              />
            </div>
          }
        >
          <DataTable
            columns={columns}
            rows={filtered}
            rowKey={(row) => String(row.id)}
            selectedKey={selectedId ?? undefined}
            onRowClick={(row) => setSelectedId(String(row.id))}
            exportName="fleet-vehicles"
            pageSize={10}
          />
        </Card>

        <div className="side-stack">
          <Card title="Vehicle details" subtitle={selectedVehicle?.registrationNumber ?? 'Select a vehicle'}>
            {selectedVehicle ? (
              <>
                <dl className="data-list">
                  <div>
                    <dt>VIN</dt>
                    <dd>{selectedVehicle.vin ?? '—'}</dd>
                  </div>
                  <div>
                    <dt>Type</dt>
                    <dd>{selectedVehicle.vehicleType ?? '—'}</dd>
                  </div>
                  <div>
                    <dt>Capacity</dt>
                    <dd>{formatNumber(selectedVehicle.capacityKg)} kg</dd>
                  </div>
                  <div>
                    <dt>Model year</dt>
                    <dd>{selectedVehicle.modelYear ?? '—'}</dd>
                  </div>
                  <div>
                    <dt>Assigned driver</dt>
                    <dd>{selectedVehicle.currentDriverId ?? '—'}</dd>
                  </div>
                </dl>
                <div className="button-row">
                  <button type="button" className="small-button" onClick={() => void changeAvailability('AVAILABLE')}>
                    Set available
                  </button>
                  <button type="button" className="small-button" onClick={() => void changeAvailability('IN_SERVICE')}>
                    In service
                  </button>
                  <button type="button" className="small-button danger-button" onClick={() => void changeAvailability('OUT_OF_SERVICE')}>
                    Ground
                  </button>
                </div>
              </>
            ) : (
              <p className="muted">Select a vehicle to view details.</p>
            )}
          </Card>

          <Card
            title="Maintenance history"
            subtitle="Recent service records"
            action={<Wrench size={17} className="muted-icon" />}
          >
            {(Array.isArray(maintenance.data) ? maintenance.data : []).length === 0 ? (
              <p className="muted">No maintenance records available for this vehicle.</p>
            ) : (
              <ul className="timeline-list">
                {(Array.isArray(maintenance.data) ? maintenance.data : []).map((record) => (
                  <li key={String(record.id)}>
                    <div>
                      <strong>{record.serviceType}</strong>
                      <small>{formatDate(record.serviceDate)}</small>
                    </div>
                    <span>{formatNumber(record.cost)} {record.currency ?? ''}</span>
                  </li>
                ))}
              </ul>
            )}
          </Card>
        </div>
      </div>

      <Card title="Expiring documents" subtitle="Documents expiring within 30 days">
        <DataTable
          columns={[
            {
              key: 'vehicle',
              header: 'Vehicle',
              render: (row) => <strong>{row.registrationNumber ?? row.vehicleId}</strong>
            },
            {
              key: 'document',
              header: 'Document',
              render: (row) => `${row.documentType ?? 'Document'} · ${row.documentNumber ?? '—'}`
            },
            {
              key: 'expiry',
              header: 'Expiry',
              render: (row) => formatDate(row.expiryDate)
            },
            {
              key: 'days',
              header: 'Days left',
              align: 'right',
              render: (row) => (
                <span className={row.daysUntilExpiry <= 15 ? 'text-warning' : undefined}>
                  {formatNumber(row.daysUntilExpiry)}
                </span>
              )
            }
          ]}
          rows={Array.isArray(documents.data) ? documents.data : previewDocuments}
          rowKey={(row) => String(row.documentId)}
          exportName="expiring-documents"
          pageSize={8}
          emptyTitle="No expiring documents"
        />
      </Card>

      <Modal
        open={createOpen}
        title="Add vehicle"
        description="Create a vehicle record in the connected FleetMatrix backend."
        onClose={() => {
          setCreateOpen(false);
          setFormError(null);
        }}
        footer={
          <>
            <button type="button" className="secondary-button" onClick={() => setCreateOpen(false)}>
              Cancel
            </button>
            <button type="button" className="primary-button" disabled={creating} onClick={() => void createVehicle()}>
              {creating ? 'Creating...' : 'Create vehicle'}
            </button>
          </>
        }
      >
        {formError ? <ErrorBanner message={formError} /> : null}
        <div className="form-grid">
          <label>
            <span className="field-label">Registration number</span>
            <input value={form.registrationNumber} onChange={(event) => updateForm('registrationNumber', event.target.value)} />
          </label>
          <label>
            <span className="field-label">VIN</span>
            <input value={form.vin} onChange={(event) => updateForm('vin', event.target.value)} />
          </label>
          <label>
            <span className="field-label">Make</span>
            <input value={form.make} onChange={(event) => updateForm('make', event.target.value)} />
          </label>
          <label>
            <span className="field-label">Model</span>
            <input value={form.model} onChange={(event) => updateForm('model', event.target.value)} />
          </label>
          <label>
            <span className="field-label">Model year</span>
            <input type="number" value={form.modelYear} onChange={(event) => updateForm('modelYear', event.target.value)} />
          </label>
          <label>
            <span className="field-label">Vehicle type</span>
            <select value={form.vehicleType} onChange={(event) => updateForm('vehicleType', event.target.value)}>
              <option value="">Select type</option>
              <option value="TRUCK">Truck</option>
              <option value="VAN">Van</option>
              <option value="CAR">Car</option>
              <option value="TRAILER">Trailer</option>
            </select>
          </label>
          <label>
            <span className="field-label">Capacity (kg)</span>
            <input type="number" value={form.capacityKg} onChange={(event) => updateForm('capacityKg', event.target.value)} />
          </label>
          <label>
            <span className="field-label">Odometer (km)</span>
            <input type="number" value={form.odometerKm} onChange={(event) => updateForm('odometerKm', event.target.value)} />
          </label>
          <label className="form-grid-full">
            <span className="field-label">GPS device ID</span>
            <input value={form.gpsDeviceId} onChange={(event) => updateForm('gpsDeviceId', event.target.value)} />
          </label>
        </div>
      </Modal>
    </div>
  );
}
