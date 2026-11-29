import { useCallback, useMemo, useState } from 'react';
import { RefreshCw } from 'lucide-react';
import { api } from '../api/client';
import { DataTable, type DataTableColumn } from '../components/DataTable';
import { Card, ErrorBanner, MetricCard, PageHeader, PreviewNotice, StatusBadge } from '../components/ui';
import { previewFinanceSummary, previewInvoices } from '../data/previewData';
import { useApiData } from '../hooks/useApiData';
import { formatCurrency, formatDate, formatNumber } from '../utils/format';
import type { InvoiceResponse } from '../types';

export function FinancePage() {
  const summary = useApiData({ fetcher: api.finance.summary, fallback: previewFinanceSummary });
  const invoices = useApiData({ fetcher: api.finance.invoices, fallback: previewInvoices });
  const [customer, setCustomer] = useState('');
  const [amount, setAmount] = useState('');
  const [invoiceNumber, setInvoiceNumber] = useState('');
  const [dueDate, setDueDate] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const currency = summary.data.currency ?? 'USD';
  const invoiceRows = Array.isArray(invoices.data) ? invoices.data : previewInvoices;

  const outstanding = useMemo(
    () =>
      invoiceRows
        .filter((invoice) => invoice.status?.toUpperCase() !== 'PAID')
        .reduce((total, invoice) => total + (invoice.amount ?? 0), 0),
    [invoiceRows]
  );

  const reloadAll = useCallback(() => {
    void Promise.all([summary.reload(), invoices.reload()]);
  }, [summary.reload, invoices.reload]);

  async function payInvoice(invoice: InvoiceResponse): Promise<void> {
    setError(null);
    setNotice(null);
    setBusy(true);
    try {
      await api.finance.payInvoice(invoice.id);
      setNotice(`${invoice.invoiceNumber} marked as paid`);
      await Promise.all([summary.reload(), invoices.reload()]);
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Unable to mark invoice as paid');
    } finally {
      setBusy(false);
    }
  }

  async function createInvoice(): Promise<void> {
    const parsedAmount = Number(amount);
    if (!customer.trim() || !Number.isFinite(parsedAmount) || parsedAmount <= 0) {
      setError('Enter a customer and a positive amount.');
      return;
    }
    setError(null);
    setNotice(null);
    setBusy(true);
    try {
      await api.finance.createInvoice({
        customer: customer.trim(),
        amount: parsedAmount,
        currency,
        invoiceNumber: invoiceNumber.trim() || undefined,
        issuedAt: new Date().toISOString(),
        dueAt: dueDate ? new Date(`${dueDate}T00:00:00Z`).toISOString() : undefined
      });
      setCustomer('');
      setAmount('');
      setInvoiceNumber('');
      setDueDate('');
      setNotice('Invoice created');
      await Promise.all([summary.reload(), invoices.reload()]);
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Unable to create invoice');
    } finally {
      setBusy(false);
    }
  }

  const columns: Array<DataTableColumn<InvoiceResponse>> = [
    {
      key: 'invoice',
      header: 'Invoice',
      render: (row) => (
        <div className="cell-stack">
          <strong>{row.invoiceNumber}</strong>
          <small>{row.customer}</small>
        </div>
      ),
      sortValue: (row) => row.invoiceNumber
    },
    {
      key: 'issued',
      header: 'Issued',
      render: (row) => formatDate(row.issuedAt),
      sortValue: (row) => row.issuedAt
    },
    {
      key: 'due',
      header: 'Due',
      render: (row) => formatDate(row.dueAt),
      sortValue: (row) => row.dueAt
    },
    {
      key: 'paid',
      header: 'Paid',
      render: (row) => formatDate(row.paidAt),
      sortValue: (row) => row.paidAt
    },
    {
      key: 'status',
      header: 'Status',
      render: (row) => <StatusBadge value={row.status} />,
      sortValue: (row) => row.status
    },
    {
      key: 'amount',
      header: 'Amount',
      align: 'right',
      render: (row) => <strong>{formatCurrency(row.amount, row.currency ?? currency)}</strong>,
      sortValue: (row) => row.amount
    },
    {
      key: 'action',
      header: '',
      align: 'right',
      render: (row) =>
        row.status?.toUpperCase() === 'PAID' ? null : (
          <button
            type="button"
            className="text-button"
            disabled={busy}
            onClick={(event) => {
              event.stopPropagation();
              void payInvoice(row);
            }}
          >
            Mark paid
          </button>
        )
    }
  ];

  return (
    <div className="page-stack">
      <PageHeader
        eyebrow="Financials"
        title="Finance"
        description="Cost totals, invoice status, and receivables across the tenant."
        actions={
          <button type="button" className="secondary-button" onClick={reloadAll}>
            <RefreshCw size={16} /> Refresh
          </button>
        }
      />
      <PreviewNotice active={summary.isOfflinePreview || invoices.isOfflinePreview} />
      {(error || summary.error || invoices.error) ? (
        <ErrorBanner message={error ?? summary.error ?? invoices.error} onRetry={reloadAll} />
      ) : null}
      {notice ? <div className="notice notice-success">{notice}</div> : null}

      <div className="metric-grid">
        <MetricCard label="Invoice total" value={formatCurrency(summary.data.invoiceTotal, currency)} tone="info" />
        <MetricCard label="Paid total" value={formatCurrency(summary.data.paidTotal, currency)} tone="success" />
        <MetricCard label="Outstanding invoices" value={formatCurrency(outstanding, currency)} tone="warning" />
        <MetricCard label="Operating costs" value={formatCurrency(
          (summary.data.fuelTotal ?? 0) + (summary.data.tripTotal ?? 0) + (summary.data.deliveryCostTotal ?? 0),
          currency
        )} />
      </div>

      <div className="two-column-layout finance-layout">
        <Card title="Invoices" subtitle={`${formatNumber(invoiceRows.length)} records`}>
          <DataTable
            columns={columns}
            rows={invoiceRows}
            rowKey={(row) => String(row.id)}
            exportName="invoices"
            pageSize={10}
          />
        </Card>

        <div className="side-stack">
          <Card title="Cost breakdown" subtitle="Current period totals">
            <dl className="data-list">
              <div>
                <dt>Fuel</dt>
                <dd>{formatCurrency(summary.data.fuelTotal, currency)}</dd>
              </div>
              <div>
                <dt>Trip expenses</dt>
                <dd>{formatCurrency(summary.data.tripTotal, currency)}</dd>
              </div>
              <div>
                <dt>Delivery costs</dt>
                <dd>{formatCurrency(summary.data.deliveryCostTotal, currency)}</dd>
              </div>
              <div>
                <dt>Invoiced</dt>
                <dd>{formatCurrency(summary.data.invoiceTotal, currency)}</dd>
              </div>
            </dl>
          </Card>

          <Card title="Create invoice" subtitle="Add a customer invoice to the ledger">
            <div className="form-stack">
              <label className="field-label" htmlFor="invoice-customer">Customer</label>
              <input
                id="invoice-customer"
                value={customer}
                onChange={(event) => setCustomer(event.target.value)}
                placeholder="Customer name"
              />
              <label className="field-label" htmlFor="invoice-number">Invoice number</label>
              <input
                id="invoice-number"
                value={invoiceNumber}
                onChange={(event) => setInvoiceNumber(event.target.value)}
                placeholder="Optional"
              />
              <div className="form-row">
                <div>
                  <label className="field-label" htmlFor="invoice-amount">Amount</label>
                  <input
                    id="invoice-amount"
                    type="number"
                    min="0"
                    step="0.01"
                    value={amount}
                    onChange={(event) => setAmount(event.target.value)}
                    placeholder="0.00"
                  />
                </div>
                <div>
                  <label className="field-label" htmlFor="invoice-due">Due date</label>
                  <input
                    id="invoice-due"
                    type="date"
                    value={dueDate}
                    onChange={(event) => setDueDate(event.target.value)}
                  />
                </div>
              </div>
              <button type="button" className="primary-button" disabled={busy} onClick={() => void createInvoice()}>
                Create invoice
              </button>
            </div>
          </Card>
        </div>
      </div>
    </div>
  );
}
