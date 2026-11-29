import { useCallback, useMemo, useState } from 'react';
import { Plus, RefreshCw, Search } from 'lucide-react';
import { api } from '../api/client';
import { DataTable, type DataTableColumn } from '../components/DataTable';
import { Modal } from '../components/Modal';
import { useToast } from '../components/ToastProvider';
import { Card, ErrorBanner, MetricCard, PageHeader, PreviewNotice } from '../components/ui';
import { previewInventory, previewWarehouses } from '../data/previewData';
import { useApiData } from '../hooks/useApiData';
import { formatNumber, positionsFromRecords } from '../utils/format';
import { FleetMap } from '../maps/FleetMap';
import type { WarehouseResponse } from '../types';

interface WarehouseForm {
  code: string;
  name: string;
  address: string;
  city: string;
  country: string;
  latitude: string;
  longitude: string;
  capacityPallets: string;
}

const emptyWarehouseForm: WarehouseForm = {
  code: '',
  name: '',
  address: '',
  city: '',
  country: '',
  latitude: '',
  longitude: '',
  capacityPallets: ''
};

function numberOrUndefined(value: string): number | undefined {
  if (!value.trim()) {
    return undefined;
  }
  const parsed = Number(value);
  return Number.isFinite(parsed) ? parsed : undefined;
}

export function WarehousesPage() {
  const warehouses = useApiData({ fetcher: api.warehouses.list, fallback: previewWarehouses });
  const [selectedId, setSelectedId] = useState<string | null>(String(previewWarehouses[0].id));
  const [query, setQuery] = useState('');
  const [createOpen, setCreateOpen] = useState(false);
  const [creating, setCreating] = useState(false);
  const [formError, setFormError] = useState<string | null>(null);
  const [form, setForm] = useState<WarehouseForm>(emptyWarehouseForm);
  const toast = useToast();

  const selectedWarehouse = useMemo(
    () => (Array.isArray(warehouses.data) ? warehouses.data : []).find((row) => String(row.id) === selectedId) ?? null,
    [warehouses.data, selectedId]
  );

  const inventory = useApiData({
    fetcher: () => api.warehouses.inventory(selectedWarehouse?.id ?? ''),
    fallback: previewInventory,
    enabled: Boolean(selectedWarehouse),
    deps: [selectedWarehouse?.id]
  });

  const filtered = useMemo(() => {
    const values = Array.isArray(warehouses.data) ? warehouses.data : previewWarehouses;
    const normalized = query.trim().toLowerCase();
    if (!normalized) {
      return values;
    }
    return values.filter((warehouse) =>
      [warehouse.code, warehouse.name, warehouse.city, warehouse.country]
        .filter(Boolean)
        .some((value) => String(value).toLowerCase().includes(normalized))
    );
  }, [warehouses.data, query]);

  const reloadAll = useCallback(() => {
    void Promise.all([warehouses.reload(), inventory.reload()]);
  }, [warehouses.reload, inventory.reload]);

  function updateForm<K extends keyof WarehouseForm>(key: K, value: string): void {
    setForm((current) => ({ ...current, [key]: value }));
  }

  async function createWarehouse(): Promise<void> {
    if (!form.code.trim() || !form.name.trim()) {
      setFormError('Code and name are required.');
      return;
    }
    setCreating(true);
    setFormError(null);
    try {
      const created = await api.warehouses.create({
        code: form.code.trim(),
        name: form.name.trim(),
        address: form.address.trim() || undefined,
        city: form.city.trim() || undefined,
        country: form.country.trim() || undefined,
        latitude: numberOrUndefined(form.latitude),
        longitude: numberOrUndefined(form.longitude),
        capacityPallets: numberOrUndefined(form.capacityPallets)
      });
      setCreateOpen(false);
      setForm(emptyWarehouseForm);
      setSelectedId(String(created.id));
      await warehouses.reload();
      toast.showSuccess('Warehouse created', `${created.name} added to the network.`);
    } catch (cause) {
      const message = cause instanceof Error ? cause.message : 'Unable to create warehouse';
      setFormError(message);
      toast.showError('Warehouse not created', message);
    } finally {
      setCreating(false);
    }
  }

  const totalCapacity = (Array.isArray(warehouses.data) ? warehouses.data : previewWarehouses).reduce(
    (sum, warehouse) => sum + (warehouse.capacityPallets ?? 0),
    0
  );

  const warehousePositions = positionsFromRecords(
    (Array.isArray(warehouses.data) ? warehouses.data : previewWarehouses).map((warehouse) => ({
      ...warehouse,
      vehicleId: warehouse.id,
      label: warehouse.name
    }))
  );

  const columns: Array<DataTableColumn<WarehouseResponse>> = [
    {
      key: 'warehouse',
      header: 'Warehouse',
      render: (row) => (
        <div className="cell-stack">
          <strong>{row.name}</strong>
          <small>{row.code}</small>
        </div>
      ),
      sortValue: (row) => row.name
    },
    {
      key: 'location',
      header: 'Location',
      render: (row) => [row.city, row.country].filter(Boolean).join(', ') || '—',
      sortValue: (row) => row.city
    },
    {
      key: 'capacity',
      header: 'Capacity',
      align: 'right',
      render: (row) => `${formatNumber(row.capacityPallets)} pallets`,
      sortValue: (row) => row.capacityPallets
    }
  ];

  return (
    <div className="page-stack">
      <PageHeader
        eyebrow="Facilities"
        title="Warehouses"
        description="Warehouse locations, capacity, and inventory availability."
        actions={
          <div className="header-actions">
            <button type="button" className="secondary-button" onClick={reloadAll}>
              <RefreshCw size={16} /> Refresh
            </button>
            <button type="button" className="primary-button" onClick={() => setCreateOpen(true)}>
              <Plus size={16} /> Add warehouse
            </button>
          </div>
        }
      />
      <PreviewNotice active={warehouses.isOfflinePreview || inventory.isOfflinePreview} />
      <ErrorBanner message={warehouses.error ?? inventory.error} onRetry={reloadAll} />

      <div className="metric-grid compact-grid">
        <MetricCard label="Sites" value={formatNumber((Array.isArray(warehouses.data) ? warehouses.data : []).length)} tone="info" />
        <MetricCard label="Total pallet capacity" value={formatNumber(totalCapacity)} />
        <MetricCard
          label="Inventory SKUs"
          value={formatNumber((Array.isArray(inventory.data) ? inventory.data : []).length)}
          tone="success"
        />
      </div>

      <div className="two-column-layout">
        <Card
          title="Warehouse network"
          subtitle={`${formatNumber(filtered.length)} sites`}
          action={
            <div className="input-with-icon compact-search">
              <Search size={15} />
              <input
                type="search"
                value={query}
                onChange={(event) => setQuery(event.target.value)}
                placeholder="Search warehouses"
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
            exportName="warehouses"
            pageSize={8}
          />
          <FleetMap positions={warehousePositions} height={280} />
        </Card>

        <Card title="Inventory availability" subtitle={selectedWarehouse?.name ?? 'Select a warehouse'}>
          <DataTable
            columns={[
              {
                key: 'sku',
                header: 'SKU',
                render: (row) => (
                  <div className="cell-stack">
                    <strong>{row.sku}</strong>
                    <small>{row.unit ?? 'unit'}</small>
                  </div>
                )
              },
              {
                key: 'name',
                header: 'Item',
                render: (row) => row.name
              },
              {
                key: 'onHand',
                header: 'On hand',
                align: 'right',
                render: (row) => formatNumber(row.quantityOnHand)
              },
              {
                key: 'reserved',
                header: 'Reserved',
                align: 'right',
                render: (row) => formatNumber(row.quantityReserved)
              },
              {
                key: 'available',
                header: 'Available',
                align: 'right',
                render: (row) => (
                  <strong className="text-success">{formatNumber(row.quantityAvailable)}</strong>
                )
              }
            ]}
            rows={Array.isArray(inventory.data) ? inventory.data : previewInventory}
            rowKey={(row) => `${row.warehouseId}-${row.sku}`}
            exportName="inventory"
            pageSize={8}
            emptyTitle="No inventory items"
          />
        </Card>
      </div>

      <Modal
        open={createOpen}
        title="Add warehouse"
        description="Register a facility and its storage capacity."
        onClose={() => {
          setCreateOpen(false);
          setFormError(null);
        }}
        footer={
          <>
            <button type="button" className="secondary-button" onClick={() => setCreateOpen(false)}>
              Cancel
            </button>
            <button type="button" className="primary-button" disabled={creating} onClick={() => void createWarehouse()}>
              {creating ? 'Creating...' : 'Create warehouse'}
            </button>
          </>
        }
      >
        {formError ? <ErrorBanner message={formError} /> : null}
        <div className="form-grid">
          <label>
            <span className="field-label">Code</span>
            <input value={form.code} onChange={(event) => updateForm('code', event.target.value)} />
          </label>
          <label>
            <span className="field-label">Name</span>
            <input value={form.name} onChange={(event) => updateForm('name', event.target.value)} />
          </label>
          <label>
            <span className="field-label">City</span>
            <input value={form.city} onChange={(event) => updateForm('city', event.target.value)} />
          </label>
          <label>
            <span className="field-label">Country</span>
            <input value={form.country} onChange={(event) => updateForm('country', event.target.value)} />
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
            <span className="field-label">Pallet capacity</span>
            <input type="number" value={form.capacityPallets} onChange={(event) => updateForm('capacityPallets', event.target.value)} />
          </label>
          <label className="form-grid-full">
            <span className="field-label">Address</span>
            <input value={form.address} onChange={(event) => updateForm('address', event.target.value)} />
          </label>
        </div>
      </Modal>
    </div>
  );
}
