import { useCallback, useMemo } from 'react';
import {
  Bar,
  BarChart,
  CartesianGrid,
  Cell,
  Pie,
  PieChart,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis
} from 'recharts';
import { RefreshCw } from 'lucide-react';
import { api } from '../api/client';
import { Card, ErrorBanner, MetricCard, PageHeader, PreviewNotice } from '../components/ui';
import {
  previewCosts,
  previewDashboard,
  previewDeliveryPerformance,
  previewDriverPerformance,
  previewFleetUtilization
} from '../data/previewData';
import { useApiData } from '../hooks/useApiData';
import { formatCurrency, formatNumber, formatPercent } from '../utils/format';

const palette = ['#38bdf8', '#22c55e', '#f59e0b', '#a78bfa'];

export function AnalyticsPage() {
  const fleet = useApiData({ fetcher: api.analytics.fleetUtilization, fallback: previewFleetUtilization });
  const delivery = useApiData({
    fetcher: api.analytics.deliveryPerformance,
    fallback: previewDeliveryPerformance
  });
  const drivers = useApiData({ fetcher: api.analytics.drivers, fallback: previewDriverPerformance });
  const costs = useApiData({ fetcher: api.analytics.costs, fallback: previewCosts });
  const dashboard = useApiData({ fetcher: api.analytics.dashboard, fallback: previewDashboard });

  const reloadAll = useCallback(() => {
    void Promise.all([fleet.reload(), delivery.reload(), drivers.reload(), costs.reload(), dashboard.reload()]);
  }, [fleet.reload, delivery.reload, drivers.reload, costs.reload, dashboard.reload]);

  const fleetData = useMemo(
    () => [
      { name: 'On trip', value: fleet.data.onTripVehicles },
      { name: 'Available', value: fleet.data.availableVehicles },
      {
        name: 'Other',
        value: Math.max(0, fleet.data.totalVehicles - fleet.data.onTripVehicles - fleet.data.availableVehicles)
      }
    ],
    [fleet.data]
  );

  const deliveryData = useMemo(
    () => [
      { name: 'Delivered', value: delivery.data.delivered },
      { name: 'Remaining', value: Math.max(0, delivery.data.totalShipments - delivery.data.delivered) }
    ],
    [delivery.data]
  );

  const costData = useMemo(
    () => [
      { name: 'Fuel', value: costs.data.fuelTotal ?? 0 },
      { name: 'Trips', value: costs.data.tripTotal ?? 0 },
      { name: 'Delivery', value: costs.data.deliveryCostTotal ?? 0 },
      { name: 'Invoices', value: costs.data.invoiceTotal ?? 0 }
    ],
    [costs.data]
  );

  const isPreview =
    fleet.isOfflinePreview ||
    delivery.isOfflinePreview ||
    drivers.isOfflinePreview ||
    costs.isOfflinePreview ||
    dashboard.isOfflinePreview;

  const errorMessage =
    fleet.error ?? delivery.error ?? drivers.error ?? costs.error ?? dashboard.error;

  return (
    <div className="page-stack">
      <PageHeader
        eyebrow="Insights"
        title="Analytics"
        description="Operational performance indicators calculated directly from tenant data."
        actions={
          <button type="button" className="secondary-button" onClick={reloadAll}>
            <RefreshCw size={16} /> Refresh
          </button>
        }
      />
      <PreviewNotice active={isPreview} />
      <ErrorBanner message={errorMessage} onRetry={reloadAll} />

      <div className="metric-grid">
        <MetricCard
          label="Utilization"
          value={formatPercent(fleet.data.utilizationPercent)}
          hint="Fleet in active use"
          tone="info"
        />
        <MetricCard
          label="Delivery success"
          value={formatPercent(delivery.data.successRatePercent, 1)}
          hint={`${formatNumber(delivery.data.delivered)} delivered`}
          tone="success"
        />
        <MetricCard
          label="Active drivers"
          value={formatNumber(drivers.data.activeDrivers)}
          hint={`${formatNumber(drivers.data.totalDrivers)} total`}
        />
        <MetricCard
          label="Invoice total"
          value={formatCurrency(costs.data.invoiceTotal, costs.data.currency)}
          tone="warning"
        />
      </div>

      <div className="dashboard-grid">
        <Card title="Fleet composition" subtitle="Vehicles by current state">
          <div className="chart-block">
            <ResponsiveContainer width="100%" height={240}>
              <PieChart>
                <Pie data={fleetData} dataKey="value" nameKey="name" outerRadius={88} paddingAngle={3}>
                  {fleetData.map((entry, index) => (
                    <Cell key={entry.name} fill={palette[index % palette.length]} />
                  ))}
                </Pie>
                <Tooltip />
              </PieChart>
            </ResponsiveContainer>
            <div className="chart-legend">
              {fleetData.map((entry, index) => (
                <span key={entry.name}>
                  <i style={{ backgroundColor: palette[index % palette.length] }} />
                  {entry.name}: <strong>{formatNumber(entry.value)}</strong>
                </span>
              ))}
            </div>
          </div>
        </Card>

        <Card title="Delivery outcome" subtitle="Completed versus outstanding shipments">
          <div className="chart-block">
            <ResponsiveContainer width="100%" height={240}>
              <BarChart data={deliveryData} margin={{ top: 8, right: 8, left: 0, bottom: 0 }}>
                <CartesianGrid strokeDasharray="3 3" vertical={false} />
                <XAxis dataKey="name" />
                <YAxis />
                <Tooltip />
                <Bar dataKey="value" fill="#22c55e" radius={[6, 6, 0, 0]} />
              </BarChart>
            </ResponsiveContainer>
          </div>
        </Card>

        <Card title="Cost comparison" subtitle="Current period totals" className="wide-card">
          <div className="chart-block">
            <ResponsiveContainer width="100%" height={260}>
              <BarChart data={costData} margin={{ top: 8, right: 16, left: 16, bottom: 0 }}>
                <CartesianGrid strokeDasharray="3 3" vertical={false} />
                <XAxis dataKey="name" />
                <YAxis />
                <Tooltip formatter={(value) => formatCurrency(Number(value), costs.data.currency)} />
                <Bar dataKey="value" fill="#38bdf8" radius={[6, 6, 0, 0]} />
              </BarChart>
            </ResponsiveContainer>
          </div>
        </Card>
      </div>

      <Card title="Performance details" subtitle="Supporting measures">
        <div className="snapshot-grid">
          <div>
            <span>Average delivery duration</span>
            <strong>{formatNumber(delivery.data.averageDeliveryDurationHours, 1)} h</strong>
          </div>
          <div>
            <span>Average cost per delivery</span>
            <strong>{formatCurrency(delivery.data.averageCostPerDelivery, costs.data.currency)}</strong>
          </div>
          <div>
            <span>Assignments completed</span>
            <strong>{formatNumber(drivers.data.assignmentsCompleted)}</strong>
          </div>
          <div>
            <span>Average shift hours</span>
            <strong>{formatNumber(drivers.data.averageShiftHours, 1)} h</strong>
          </div>
          <div>
            <span>Active alerts</span>
            <strong>{formatNumber(dashboard.data.activeAlertsCount)}</strong>
          </div>
        </div>
      </Card>
    </div>
  );
}
