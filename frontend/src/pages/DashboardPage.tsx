import { useCallback, useMemo } from 'react';
import { Link } from 'react-router-dom';
import {
  AlertTriangle,
  CircleCheck,
  Package,
  RefreshCw,
  Truck
} from 'lucide-react';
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
import { api } from '../api/client';
import { DataTable, type DataTableColumn } from '../components/DataTable';
import { Card, ErrorBanner, MetricCard, PageHeader, PreviewNotice, StatusBadge } from '../components/ui';
import {
  previewDashboard,
  previewPositions,
  previewShipments
} from '../data/previewData';
import { useApiData } from '../hooks/useApiData';
import { FleetMap } from '../maps/FleetMap';
import { positionsFromRecords, formatDate, formatNumber, formatPercent } from '../utils/format';
import type { ShipmentResponse } from '../types';

const fleetColors = ['#22c55e', '#38bdf8', '#f59e0b', '#64748b'];

export function DashboardPage() {
  const dashboard = useApiData({ fetcher: api.analytics.dashboard, fallback: previewDashboard });
  const tracking = useApiData({ fetcher: api.tracking.vehicles, fallback: previewPositions });
  const shipments = useApiData({ fetcher: api.shipments.list, fallback: previewShipments });

  const reloadAll = useCallback(() => {
    void Promise.all([dashboard.reload(), tracking.reload(), shipments.reload()]);
  }, [dashboard.reload, tracking.reload, shipments.reload]);

  const positions = useMemo(
    () => positionsFromRecords(Array.isArray(tracking.data) ? tracking.data : previewPositions),
    [tracking.data]
  );

  const shipmentRows = Array.isArray(shipments.data) ? shipments.data : previewShipments;
  const isPreview = dashboard.isOfflinePreview || tracking.isOfflinePreview || shipments.isOfflinePreview;
  const errorMessage = dashboard.error ?? tracking.error ?? shipments.error;

  const fleetStatus = useMemo(() => {
    const util = dashboard.data.fleetUtilization;
    const idle = Math.max(0, util.totalVehicles - util.availableVehicles - util.onTripVehicles);
    return [
      { name: 'On trip', value: util.onTripVehicles },
      { name: 'Available', value: util.availableVehicles },
      { name: 'In service', value: idle }
    ];
  }, [dashboard.data]);

  const costData = useMemo(() => {
    const costs = dashboard.data.operatingCosts;
    return [
      { name: 'Fuel', value: costs.fuelTotal ?? 0 },
      { name: 'Trips', value: costs.tripTotal ?? 0 },
      { name: 'Delivery', value: costs.deliveryCostTotal ?? 0 }
    ];
  }, [dashboard.data]);

  const columns: Array<DataTableColumn<ShipmentResponse>> = [
    {
      key: 'shipment',
      header: 'Shipment',
      render: (row) => <strong>{row.shipmentNumber}</strong>,
      sortValue: (row) => row.shipmentNumber
    },
    {
      key: 'route',
      header: 'Route',
      render: (row) => `${row.origin} → ${row.destination}`,
      sortValue: (row) => row.destination
    },
    {
      key: 'status',
      header: 'Status',
      render: (row) => <StatusBadge value={row.status} />,
      sortValue: (row) => row.status
    },
    {
      key: 'delivery',
      header: 'Delivery window',
      render: (row) => formatDate(row.deliveryTime),
      sortValue: (row) => row.deliveryTime
    }
  ];

  return (
    <div className="page-stack">
      <PageHeader
        eyebrow="Overview"
        title="Control tower dashboard"
        description="A live view of fleet utilization, delivery execution, costs, and current vehicle positions."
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
          label="Fleet utilization"
          value={formatPercent(dashboard.data.fleetUtilization.utilizationPercent)}
          hint={`${formatNumber(dashboard.data.fleetUtilization.totalVehicles)} registered vehicles`}
          icon={<Truck size={18} />}
          tone="info"
        />
        <MetricCard
          label="Vehicles on trip"
          value={formatNumber(dashboard.data.fleetUtilization.onTripVehicles)}
          hint={`${formatNumber(dashboard.data.fleetUtilization.availableVehicles)} available`}
          icon={<CircleCheck size={18} />}
          tone="success"
        />
        <MetricCard
          label="On-time delivery"
          value={formatPercent(dashboard.data.deliveryPerformance.successRatePercent, 1)}
          hint={`${formatNumber(dashboard.data.deliveryPerformance.delivered)} of ${formatNumber(dashboard.data.deliveryPerformance.totalShipments)} delivered`}
          icon={<Package size={18} />}
        />
        <MetricCard
          label="Active alerts"
          value={formatNumber(dashboard.data.activeAlertsCount)}
          hint="Requires attention"
          icon={<AlertTriangle size={18} />}
          tone="warning"
        />
      </div>

      <div className="dashboard-grid">
        <Card title="Vehicle positions" subtitle="Most recent reported telemetry">
          <FleetMap positions={positions} height={360} />
          <div className="card-footer-link">
            <Link to="/live-map">Open live map →</Link>
          </div>
        </Card>

        <Card title="Fleet status" subtitle="Current distribution by operational state">
          <div className="chart-block">
            <ResponsiveContainer width="100%" height={220}>
              <PieChart>
                <Pie data={fleetStatus} dataKey="value" nameKey="name" innerRadius={55} outerRadius={82} paddingAngle={3}>
                  {fleetStatus.map((entry, index) => (
                    <Cell key={entry.name} fill={fleetColors[index % fleetColors.length]} />
                  ))}
                </Pie>
                <Tooltip />
              </PieChart>
            </ResponsiveContainer>
            <div className="chart-legend">
              {fleetStatus.map((entry, index) => (
                <span key={entry.name}>
                  <i style={{ backgroundColor: fleetColors[index % fleetColors.length] }} />
                  {entry.name}: <strong>{formatNumber(entry.value)}</strong>
                </span>
              ))}
            </div>
          </div>
        </Card>

        <Card title="Operating costs" subtitle="Current period totals by category">
          <div className="chart-block">
            <ResponsiveContainer width="100%" height={220}>
              <BarChart data={costData} margin={{ top: 8, right: 8, left: 0, bottom: 0 }}>
                <CartesianGrid strokeDasharray="3 3" vertical={false} />
                <XAxis dataKey="name" />
                <YAxis />
                <Tooltip />
                <Bar dataKey="value" fill="#38bdf8" radius={[6, 6, 0, 0]} />
              </BarChart>
            </ResponsiveContainer>
          </div>
        </Card>

        <Card title="Shipment activity" subtitle="Latest shipments across the network" className="wide-card">
          <DataTable
            columns={columns}
            rows={shipmentRows.slice(0, 6)}
            rowKey={(row) => String(row.id)}
            exportName="dashboard-shipments"
            pageSize={5}
          />
          <div className="card-footer-link">
            <Link to="/shipments">View all shipments →</Link>
          </div>
        </Card>
      </div>

      <Card title="Operational snapshot" subtitle="Supporting metrics from the analytics service">
        <div className="snapshot-grid">
          <div>
            <span>Active drivers</span>
            <strong>{formatNumber(dashboard.data.driverPerformance.activeDrivers)}</strong>
            <small>of {formatNumber(dashboard.data.driverPerformance.totalDrivers)}</small>
          </div>
          <div>
            <span>Completed assignments</span>
            <strong>{formatNumber(dashboard.data.driverPerformance.assignmentsCompleted)}</strong>
            <small>Average {formatNumber(dashboard.data.driverPerformance.averageShiftHours, 1)} h shift</small>
          </div>
          <div>
            <span>Average delivery duration</span>
            <strong>{formatNumber(dashboard.data.deliveryPerformance.averageDeliveryDurationHours, 1)} h</strong>
            <small>Per completed delivery</small>
          </div>
          <div>
            <span>Invoice total</span>
            <strong>{formatNumber(dashboard.data.operatingCosts.invoiceTotal)}</strong>
            <small>{dashboard.data.operatingCosts.currency ?? 'USD'}</small>
          </div>
        </div>
      </Card>
    </div>
  );
}
