import { useCallback, useState } from 'react';
import { ChevronLeft, ChevronRight, RefreshCw } from 'lucide-react';
import { api } from '../api/client';
import { DataTable, type DataTableColumn } from '../components/DataTable';
import { Card, ErrorBanner, PageHeader, PreviewNotice } from '../components/ui';
import { previewAuditPage } from '../data/previewData';
import { useApiData } from '../hooks/useApiData';
import { formatDate, stringFrom } from '../utils/format';
import type { AuditLog } from '../types';

export function AuditPage() {
  const [page, setPage] = useState(0);
  const size = 20;
  const audit = useApiData({
    fetcher: () => api.audit.list(page, size),
    fallback: previewAuditPage,
    deps: [page]
  });

  const rows = audit.data.content ?? [];
  const totalPages = audit.data.totalPages ?? 1;

  const reload = useCallback(() => void audit.reload(), [audit.reload]);

  const columns: Array<DataTableColumn<AuditLog>> = [
    {
      key: 'action',
      header: 'Action',
      render: (row) => <strong>{stringFrom(row.action, '—')}</strong>
    },
    {
      key: 'entity',
      header: 'Entity',
      render: (row) => `${stringFrom(row.entityType, '—')} · ${stringFrom(row.entityId, '—')}`
    },
    {
      key: 'actor',
      header: 'Actor',
      render: (row) => stringFrom(row.actor, '—')
    },
    {
      key: 'details',
      header: 'Details',
      render: (row) => stringFrom(row.details, '—')
    },
    {
      key: 'occurred',
      header: 'Occurred',
      render: (row) => formatDate(stringFrom(row.occurredAt, undefined))
    }
  ];

  return (
    <div className="page-stack">
      <PageHeader
        eyebrow="Governance"
        title="Audit log"
        description="Review security-relevant actions and domain changes recorded by the backend."
        actions={
          <button type="button" className="secondary-button" onClick={reload}>
            <RefreshCw size={16} /> Refresh
          </button>
        }
      />
      <PreviewNotice active={audit.isOfflinePreview} />
      <ErrorBanner message={audit.error} onRetry={reload} />

      <Card
        title="Audit events"
        subtitle={`Page ${page + 1} of ${totalPages}`}
      >
        <DataTable
          columns={columns}
          rows={rows}
          rowKey={(row, index) => String(row.id ?? index)}
          exportName="audit-log"
          emptyTitle="No audit events"
        />
        <div className="pagination-row">
          <button
            type="button"
            className="small-button"
            disabled={page === 0}
            onClick={() => setPage((current) => Math.max(0, current - 1))}
          >
            <ChevronLeft size={15} /> Previous
          </button>
          <span>Page {page + 1}</span>
          <button
            type="button"
            className="small-button"
            disabled={page + 1 >= totalPages}
            onClick={() => setPage((current) => current + 1)}
          >
            Next <ChevronRight size={15} />
          </button>
        </div>
      </Card>
    </div>
  );
}
