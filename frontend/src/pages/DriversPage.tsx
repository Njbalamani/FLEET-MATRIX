import { useCallback, useMemo, useState } from 'react';
import { Plus, RefreshCw, Search } from 'lucide-react';
import { api } from '../api/client';
import { DataTable, type DataTableColumn } from '../components/DataTable';
import { Modal } from '../components/Modal';
import { useToast } from '../components/ToastProvider';
import { Card, ErrorBanner, MetricCard, PageHeader, PreviewNotice, StatusBadge } from '../components/ui';
import { previewDriverPerformance, previewDrivers } from '../data/previewData';
import { useApiData } from '../hooks/useApiData';
import { formatDate, formatNumber, formatPercent } from '../utils/format';
import type { DriverResponse } from '../types';

interface DriverForm {
  employeeCode: string;
  firstName: string;
  lastName: string;
  email: string;
  phone: string;
  licenseNumber: string;
  licenseExpiry: string;
}

const emptyDriverForm: DriverForm = {
  employeeCode: '',
  firstName: '',
  lastName: '',
  email: '',
  phone: '',
  licenseNumber: '',
  licenseExpiry: ''
};

export function DriversPage() {
  const drivers = useApiData({ fetcher: api.drivers.list, fallback: previewDrivers });
  const report = useApiData({ fetcher: api.analytics.drivers, fallback: previewDriverPerformance });
  const [query, setQuery] = useState('');
  const [selectedId, setSelectedId] = useState<string | null>(String(previewDrivers[0].id));
  const [createOpen, setCreateOpen] = useState(false);
  const [creating, setCreating] = useState(false);
  const [formError, setFormError] = useState<string | null>(null);
  const [form, setForm] = useState<DriverForm>(emptyDriverForm);
  const toast = useToast();

  const selectedDriver = useMemo(
    () => (Array.isArray(drivers.data) ? drivers.data : []).find((driver) => String(driver.id) === selectedId) ?? null,
    [drivers.data, selectedId]
  );

  const performance = useApiData({
    fetcher: () => api.drivers.performance(selectedDriver?.id ?? ''),
    fallback: null,
    enabled: Boolean(selectedDriver),
    deps: [selectedDriver?.id]
  });

  const filtered = useMemo(() => {
    const values = Array.isArray(drivers.data) ? drivers.data : previewDrivers;
    const normalized = query.trim().toLowerCase();
    if (!normalized) {
      return values;
    }
    return values.filter((driver) =>
      [driver.employeeCode, driver.firstName, driver.lastName, driver.licenseNumber, driver.status]
        .filter(Boolean)
        .some((value) => String(value).toLowerCase().includes(normalized))
    );
  }, [drivers.data, query]);

  const reloadAll = useCallback(() => {
    void Promise.all([drivers.reload(), report.reload(), performance.reload()]);
  }, [drivers.reload, report.reload, performance.reload]);

  function updateForm<K extends keyof DriverForm>(key: K, value: string): void {
    setForm((current) => ({ ...current, [key]: value }));
  }

  async function createDriver(): Promise<void> {
    if (!form.firstName.trim() || !form.lastName.trim() || !form.licenseNumber.trim() || !form.licenseExpiry) {
      setFormError('First name, last name, license number, and expiry date are required.');
      return;
    }
    setCreating(true);
    setFormError(null);
    try {
      const created = await api.drivers.create({
        employeeCode: form.employeeCode.trim() || undefined,
        firstName: form.firstName.trim(),
        lastName: form.lastName.trim(),
        email: form.email.trim() || undefined,
        phone: form.phone.trim() || undefined,
        licenseNumber: form.licenseNumber.trim(),
        licenseExpiry: form.licenseExpiry
      });
      setCreateOpen(false);
      setForm(emptyDriverForm);
      setSelectedId(String(created.id));
      await Promise.all([drivers.reload(), report.reload()]);
      toast.showSuccess('Driver created', `${created.firstName} ${created.lastName} added to the registry.`);
    } catch (cause) {
      const message = cause instanceof Error ? cause.message : 'Unable to create driver';
      setFormError(message);
      toast.showError('Driver not created', message);
    } finally {
      setCreating(false);
    }
  }

  const isPreview = drivers.isOfflinePreview || report.isOfflinePreview || performance.isOfflinePreview;

  const columns: Array<DataTableColumn<DriverResponse>> = [
    {
      key: 'driver',
      header: 'Driver',
      render: (row) => (
        <div className="cell-stack">
          <strong>{row.firstName} {row.lastName}</strong>
          <small>{row.employeeCode}</small>
        </div>
      ),
      sortValue: (row) => `${row.firstName} ${row.lastName}`
    },
    {
      key: 'contact',
      header: 'Contact',
      render: (row) => row.email ?? row.phone ?? '—',
      sortValue: (row) => row.email ?? row.phone
    },
    {
      key: 'license',
      header: 'License',
      render: (row) => row.licenseNumber,
      sortValue: (row) => row.licenseNumber
    },
    {
      key: 'expiry',
      header: 'License expiry',
      render: (row) => formatDate(row.licenseExpiry),
      sortValue: (row) => row.licenseExpiry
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
        eyebrow="People"
        title="Drivers"
        description="Driver registry, license validity, availability, and assignment performance."
        actions={
          <div className="header-actions">
            <button type="button" className="secondary-button" onClick={reloadAll}>
              <RefreshCw size={16} /> Refresh
            </button>
            <button type="button" className="primary-button" onClick={() => setCreateOpen(true)}>
              <Plus size={16} /> Add driver
            </button>
          </div>
        }
      />
      <PreviewNotice active={isPreview} />
      <ErrorBanner message={drivers.error ?? report.error ?? performance.error} onRetry={reloadAll} />

      <div className="metric-grid compact-grid">
        <MetricCard label="Total drivers" value={formatNumber(report.data.totalDrivers)} tone="info" />
        <MetricCard label="Active drivers" value={formatNumber(report.data.activeDrivers)} tone="success" />
        <MetricCard label="Assignments completed" value={formatNumber(report.data.assignmentsCompleted)} />
        <MetricCard label="Avg. shift" value={`${formatNumber(report.data.averageShiftHours, 1)} h`} />
      </div>

      <div className="two-column-layout">
        <Card
          title="Driver registry"
          subtitle={`${formatNumber(filtered.length)} drivers`}
          action={
            <div className="input-with-icon compact-search">
              <Search size={15} />
              <input
                type="search"
                value={query}
                onChange={(event) => setQuery(event.target.value)}
                placeholder="Search drivers"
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
            exportName="drivers"
            pageSize={10}
          />
        </Card>

        <Card title="Driver performance" subtitle={selectedDriver ? `${selectedDriver.firstName} ${selectedDriver.lastName}` : 'Select a driver'}>
          {selectedDriver ? (
            <>
              <dl className="data-list">
                <div>
                  <dt>Employee code</dt>
                  <dd>{selectedDriver.employeeCode}</dd>
                </div>
                <div>
                  <dt>Phone</dt>
                  <dd>{selectedDriver.phone ?? '—'}</dd>
                </div>
                <div>
                  <dt>License status</dt>
                  <dd>
                    <StatusBadge
                      value={performance.data?.licenseVerified ? 'VERIFIED' : 'PENDING'}
                    />
                  </dd>
                </div>
                <div>
                  <dt>Joined</dt>
                  <dd>{formatDate(selectedDriver.joinedAt)}</dd>
                </div>
              </dl>
              <div className="detail-divider" />
              <div className="snapshot-grid tight-grid">
                <div>
                  <span>Completed assignments</span>
                  <strong>{formatNumber(performance.data?.completedAssignments)}</strong>
                </div>
                <div>
                  <span>Total shift hours</span>
                  <strong>{formatNumber(performance.data?.totalShiftHours, 1)}</strong>
                </div>
                <div>
                  <span>License utilization</span>
                  <strong>{performance.data?.licenseVerified ? formatPercent(100) : '—'}</strong>
                </div>
              </div>
            </>
          ) : (
            <p className="muted">Select a driver to view performance.</p>
          )}
        </Card>
      </div>

      <Modal
        open={createOpen}
        title="Add driver"
        description="Create a driver profile with license details."
        onClose={() => {
          setCreateOpen(false);
          setFormError(null);
        }}
        footer={
          <>
            <button type="button" className="secondary-button" onClick={() => setCreateOpen(false)}>
              Cancel
            </button>
            <button type="button" className="primary-button" disabled={creating} onClick={() => void createDriver()}>
              {creating ? 'Creating...' : 'Create driver'}
            </button>
          </>
        }
      >
        {formError ? <ErrorBanner message={formError} /> : null}
        <div className="form-grid">
          <label>
            <span className="field-label">Employee code</span>
            <input value={form.employeeCode} onChange={(event) => updateForm('employeeCode', event.target.value)} />
          </label>
          <label>
            <span className="field-label">License number</span>
            <input value={form.licenseNumber} onChange={(event) => updateForm('licenseNumber', event.target.value)} />
          </label>
          <label>
            <span className="field-label">First name</span>
            <input value={form.firstName} onChange={(event) => updateForm('firstName', event.target.value)} />
          </label>
          <label>
            <span className="field-label">Last name</span>
            <input value={form.lastName} onChange={(event) => updateForm('lastName', event.target.value)} />
          </label>
          <label>
            <span className="field-label">Email</span>
            <input type="email" value={form.email} onChange={(event) => updateForm('email', event.target.value)} />
          </label>
          <label>
            <span className="field-label">Phone</span>
            <input value={form.phone} onChange={(event) => updateForm('phone', event.target.value)} />
          </label>
          <label className="form-grid-full">
            <span className="field-label">License expiry</span>
            <input type="date" value={form.licenseExpiry} onChange={(event) => updateForm('licenseExpiry', event.target.value)} />
          </label>
        </div>
      </Modal>
    </div>
  );
}
