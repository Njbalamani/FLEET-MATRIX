import type {
  AuditLog,
  DashboardResponse,
  DeliveryPerformanceResponse,
  DriverPerformanceReportResponse,
  DriverResponse,
  ExpiringDocumentResponse,
  FleetUtilizationResponse,
  FinanceSummaryResponse,
  InventoryAvailabilityResponse,
  InvoiceResponse,
  NotificationResponse,
  OperatingCostSummaryResponse,
  PageResponse,
  RouteResponse,
  RouteResult,
  ShipmentResponse,
  ShipmentTrackingResponse,
  UserResponse,
  VehicleAvailabilityResponse,
  VehiclePosition,
  VehicleResponse,
  WarehouseResponse
} from '../types';

export const previewVehicles: VehicleResponse[] = [
  {
    id: 'preview-vehicle-1',
    registrationNumber: 'FM-2041',
    make: 'Mercedes',
    model: 'Actros',
    modelYear: 2022,
    vehicleType: 'Tractor',
    capacityKg: 24000,
    odometerKm: 184320,
    status: 'ON_TRIP',
    currentDriverId: 'preview-driver-1',
    gpsDeviceId: 'GPS-8821'
  },
  {
    id: 'preview-vehicle-2',
    registrationNumber: 'FM-1187',
    make: 'Volvo',
    model: 'FH16',
    modelYear: 2021,
    vehicleType: 'Box truck',
    capacityKg: 12000,
    odometerKm: 96340,
    status: 'AVAILABLE',
    gpsDeviceId: 'GPS-7742'
  },
  {
    id: 'preview-vehicle-3',
    registrationNumber: 'FM-3905',
    make: 'Scania',
    model: 'R450',
    modelYear: 2023,
    vehicleType: 'Reefer',
    capacityKg: 18000,
    odometerKm: 52110,
    status: 'IN_SERVICE',
    gpsDeviceId: 'GPS-9012'
  },
  {
    id: 'preview-vehicle-4',
    registrationNumber: 'FM-4520',
    make: 'MAN',
    model: 'TGX',
    modelYear: 2020,
    vehicleType: 'Tractor',
    capacityKg: 26000,
    odometerKm: 241800,
    status: 'OUT_OF_SERVICE',
    gpsDeviceId: 'GPS-6630'
  }
];

export const previewAvailability: VehicleAvailabilityResponse = {
  total: 4,
  available: 1,
  inService: 1,
  onTrip: 1,
  outOfService: 1
};

export const previewDocuments: ExpiringDocumentResponse[] = [
  {
    documentId: 'preview-doc-1',
    vehicleId: 'preview-vehicle-1',
    registrationNumber: 'FM-2041',
    documentType: 'INSURANCE',
    documentNumber: 'INS-88214',
    expiryDate: '2026-12-14T00:00:00Z',
    daysUntilExpiry: 15
  },
  {
    documentId: 'preview-doc-2',
    vehicleId: 'preview-vehicle-3',
    registrationNumber: 'FM-3905',
    documentType: 'MOT',
    documentNumber: 'MOT-19082',
    expiryDate: '2026-12-27T00:00:00Z',
    daysUntilExpiry: 28
  }
];

export const previewDrivers: DriverResponse[] = [
  {
    id: 'preview-driver-1',
    employeeCode: 'EMP-1042',
    firstName: 'Maya',
    lastName: 'Chen',
    email: 'maya.chen@example.com',
    phone: '+1 415 555 0142',
    licenseNumber: 'DL-88301',
    licenseExpiry: '2028-05-18T00:00:00Z',
    status: 'ON_DUTY',
    joinedAt: '2022-03-14T00:00:00Z'
  },
  {
    id: 'preview-driver-2',
    employeeCode: 'EMP-1077',
    firstName: 'Andre',
    lastName: 'Silva',
    email: 'andre.silva@example.com',
    phone: '+1 415 555 0177',
    licenseNumber: 'DL-11942',
    licenseExpiry: '2027-11-02T00:00:00Z',
    status: 'AVAILABLE',
    joinedAt: '2023-07-09T00:00:00Z'
  },
  {
    id: 'preview-driver-3',
    employeeCode: 'EMP-1108',
    firstName: 'Priya',
    lastName: 'Nair',
    email: 'priya.nair@example.com',
    phone: '+1 415 555 0108',
    licenseNumber: 'DL-45019',
    licenseExpiry: '2026-12-19T00:00:00Z',
    status: 'OFF_DUTY',
    joinedAt: '2024-01-22T00:00:00Z'
  }
];

export const previewShipments: ShipmentResponse[] = [
  {
    id: 'preview-shipment-1',
    shipmentNumber: 'SHP-10028',
    origin: 'San Francisco, CA',
    destination: 'Sacramento, CA',
    pickupTime: '2026-11-29T06:30:00Z',
    deliveryTime: '2026-11-29T14:00:00Z',
    status: 'IN_TRANSIT',
    priority: 'HIGH',
    weightKg: 8200,
    driverId: 'preview-driver-1',
    vehicleId: 'preview-vehicle-1'
  },
  {
    id: 'preview-shipment-2',
    shipmentNumber: 'SHP-10027',
    origin: 'Oakland, CA',
    destination: 'San Jose, CA',
    pickupTime: '2026-11-29T08:00:00Z',
    deliveryTime: '2026-11-29T11:30:00Z',
    status: 'DELIVERED',
    priority: 'STANDARD',
    weightKg: 4100,
    driverId: 'preview-driver-2',
    vehicleId: 'preview-vehicle-2',
    deliveredAt: '2026-11-29T11:18:00Z'
  },
  {
    id: 'preview-shipment-3',
    shipmentNumber: 'SHP-10026',
    origin: 'Fresno, CA',
    destination: 'Bakersfield, CA',
    pickupTime: '2026-11-29T09:15:00Z',
    deliveryTime: '2026-11-29T17:45:00Z',
    status: 'SCHEDULED',
    priority: 'STANDARD',
    weightKg: 11600,
    vehicleId: 'preview-vehicle-3'
  },
  {
    id: 'preview-shipment-4',
    shipmentNumber: 'SHP-10025',
    origin: 'Los Angeles, CA',
    destination: 'Long Beach, CA',
    pickupTime: '2026-11-28T13:00:00Z',
    deliveryTime: '2026-11-28T16:00:00Z',
    status: 'DELAYED',
    priority: 'HIGH',
    weightKg: 7300,
    driverId: 'preview-driver-3',
    vehicleId: 'preview-vehicle-4'
  }
];

export const previewShipmentTracking: ShipmentTrackingResponse = {
  shipment: previewShipments[0],
  stops: [
    {
      id: 'preview-stop-1',
      shipmentId: 'preview-shipment-1',
      sequence: 1,
      locationName: 'San Francisco, CA',
      stopType: 'PICKUP',
      status: 'COMPLETED',
      latitude: 37.7749,
      longitude: -122.4194
    },
    {
      id: 'preview-stop-2',
      shipmentId: 'preview-shipment-1',
      sequence: 2,
      locationName: 'Sacramento, CA',
      stopType: 'DELIVERY',
      status: 'PENDING',
      latitude: 38.5816,
      longitude: -121.4944
    }
  ],
  events: [
    {
      id: 'preview-event-1',
      shipmentId: 'preview-shipment-1',
      status: 'PICKED_UP',
      location: 'San Francisco, CA',
      note: 'Cargo loaded and sealed',
      latitude: 37.7749,
      longitude: -122.4194,
      occurredAt: '2026-11-29T06:42:00Z'
    },
    {
      id: 'preview-event-2',
      shipmentId: 'preview-shipment-1',
      status: 'IN_TRANSIT',
      location: 'Vacaville, CA',
      latitude: 38.3564,
      longitude: -121.9877,
      occurredAt: '2026-11-29T09:05:00Z'
    }
  ]
};

export const previewPositions: VehiclePosition[] = [
  {
    vehicleId: 'preview-vehicle-1',
    latitude: 38.3564,
    longitude: -121.9877,
    speedKph: 76,
    heading: 42,
    recordedAt: '2026-11-29T09:05:00Z',
    source: 'SIMULATOR',
    simulated: true
  },
  {
    vehicleId: 'preview-vehicle-2',
    latitude: 37.3382,
    longitude: -121.8863,
    speedKph: 0,
    heading: 0,
    recordedAt: '2026-11-29T09:02:00Z',
    source: 'SIMULATOR',
    simulated: true
  },
  {
    vehicleId: 'preview-vehicle-3',
    latitude: 36.7378,
    longitude: -119.7871,
    speedKph: 63,
    heading: 118,
    recordedAt: '2026-11-29T08:58:00Z',
    source: 'SIMULATOR',
    simulated: true
  }
];

export const previewRoutes: RouteResponse[] = [
  {
    id: 'preview-route-1',
    routeNumber: 'RTE-2029',
    originLat: 37.7749,
    originLng: -122.4194,
    status: 'ACTIVE',
    totalDistanceKm: 138,
    totalDurationMin: 135,
    optimized: true,
    stops: [
      {
        id: 'preview-route-stop-1',
        routeId: 'preview-route-1',
        sequence: 1,
        shipmentId: 'preview-shipment-1',
        name: 'San Francisco, CA',
        latitude: 37.7749,
        longitude: -122.4194,
        eta: '2026-11-29T06:30:00Z'
      },
      {
        id: 'preview-route-stop-2',
        routeId: 'preview-route-1',
        sequence: 2,
        shipmentId: 'preview-shipment-1',
        name: 'Sacramento, CA',
        latitude: 38.5816,
        longitude: -121.4944,
        eta: '2026-11-29T14:00:00Z'
      }
    ]
  }
];

export const previewRouteResult: RouteResult = {
  totalDistanceKm: 138,
  totalDurationMin: 135,
  legs: previewRoutes[0].stops.map((stop) => ({
    latitude: stop.latitude,
    longitude: stop.longitude,
    distanceKm: stop.distanceFromPreviousKm,
    durationMin: undefined
  }))
};

export const previewWarehouses: WarehouseResponse[] = [
  {
    id: 'preview-warehouse-1',
    code: 'WH-SFO',
    name: 'Bay Area Distribution',
    address: '1200 Port Road',
    city: 'San Francisco',
    country: 'USA',
    latitude: 37.7749,
    longitude: -122.4194,
    capacityPallets: 4200
  },
  {
    id: 'preview-warehouse-2',
    code: 'WH-SAC',
    name: 'Sacramento Hub',
    address: '88 Industrial Way',
    city: 'Sacramento',
    country: 'USA',
    latitude: 38.5816,
    longitude: -121.4944,
    capacityPallets: 2800
  }
];

export const previewInventory: InventoryAvailabilityResponse[] = [
  {
    warehouseId: 'preview-warehouse-1',
    sku: 'SKU-1001',
    name: 'Palletized dry goods',
    unit: 'pallet',
    quantityOnHand: 2840,
    quantityReserved: 410,
    quantityAvailable: 2430
  },
  {
    warehouseId: 'preview-warehouse-1',
    sku: 'SKU-1002',
    name: 'Refrigerated produce',
    unit: 'pallet',
    quantityOnHand: 960,
    quantityReserved: 220,
    quantityAvailable: 740
  },
  {
    warehouseId: 'preview-warehouse-1',
    sku: 'SKU-1003',
    name: 'Industrial parts',
    unit: 'crate',
    quantityOnHand: 480,
    quantityReserved: 320,
    quantityAvailable: 160
  }
];

export const previewDashboard: DashboardResponse = {
  fleetUtilization: {
    totalVehicles: 48,
    availableVehicles: 17,
    onTripVehicles: 24,
    utilizationPercent: 68
  },
  deliveryPerformance: {
    totalShipments: 312,
    delivered: 286,
    successRatePercent: 91.7,
    averageDeliveryDurationHours: 7.4,
    averageCostPerDelivery: 184
  },
  driverPerformance: {
    totalDrivers: 36,
    activeDrivers: 29,
    assignmentsCompleted: 274,
    averageShiftHours: 8.2
  },
  operatingCosts: {
    fuelTotal: 84200,
    tripTotal: 31600,
    deliveryCostTotal: 12500,
    invoiceTotal: 148900,
    currency: 'USD'
  },
  activeAlertsCount: 7
};

export const previewFleetUtilization: FleetUtilizationResponse = previewDashboard.fleetUtilization;
export const previewDeliveryPerformance: DeliveryPerformanceResponse = previewDashboard.deliveryPerformance;
export const previewDriverPerformance: DriverPerformanceReportResponse = previewDashboard.driverPerformance;
export const previewCosts: OperatingCostSummaryResponse = previewDashboard.operatingCosts;

export const previewFinanceSummary: FinanceSummaryResponse = {
  fuelTotal: 84200,
  tripTotal: 31600,
  deliveryCostTotal: 12500,
  invoiceTotal: 148900,
  paidTotal: 119200,
  currency: 'USD'
};

export const previewInvoices: InvoiceResponse[] = [
  {
    id: 'preview-invoice-1',
    invoiceNumber: 'INV-2026-0912',
    customer: 'Northstar Retail',
    amount: 18400,
    currency: 'USD',
    status: 'PAID',
    issuedAt: '2026-11-04T00:00:00Z',
    dueAt: '2026-11-18T00:00:00Z',
    paidAt: '2026-11-15T00:00:00Z'
  },
  {
    id: 'preview-invoice-2',
    invoiceNumber: 'INV-2026-0913',
    customer: 'Delta Foods',
    amount: 12650,
    currency: 'USD',
    status: 'PENDING',
    issuedAt: '2026-11-12T00:00:00Z',
    dueAt: '2026-11-26T00:00:00Z'
  },
  {
    id: 'preview-invoice-3',
    invoiceNumber: 'INV-2026-0914',
    customer: 'Apex Manufacturing',
    amount: 9800,
    currency: 'USD',
    status: 'OVERDUE',
    issuedAt: '2026-10-28T00:00:00Z',
    dueAt: '2026-11-11T00:00:00Z'
  }
];

export const previewNotifications: NotificationResponse[] = [
  {
    id: 'preview-notification-1',
    title: 'Document expiring soon',
    message: 'Insurance for FM-2041 expires in 15 days.',
    status: 'SENT',
    channel: 'IN_APP',
    eventType: 'DOCUMENT_EXPIRY',
    createdAt: '2026-11-29T08:30:00Z'
  },
  {
    id: 'preview-notification-2',
    title: 'Shipment delayed',
    message: 'SHP-10025 is running behind schedule.',
    status: 'SENT',
    channel: 'IN_APP',
    eventType: 'SHIPMENT_DELAY',
    readAt: '2026-11-29T07:45:00Z',
    createdAt: '2026-11-29T07:20:00Z'
  }
];

export const previewAuditPage: PageResponse<AuditLog> = {
  content: [
    {
      id: 'preview-audit-1',
      action: 'SHIPMENT_STATUS_UPDATED',
      entityType: 'Shipment',
      entityId: 'preview-shipment-1',
      actor: ' dispatcher@example.com',
      details: 'Status changed to IN_TRANSIT',
      occurredAt: '2026-11-29T09:05:00Z'
    },
    {
      id: 'preview-audit-2',
      action: 'VEHICLE_AVAILABILITY_CHANGED',
      entityType: 'Vehicle',
      entityId: 'preview-vehicle-3',
      actor: 'fleet@example.com',
      details: 'Status changed to IN_SERVICE',
      occurredAt: '2026-11-29T08:12:00Z'
    }
  ],
  totalElements: 2,
  totalPages: 1,
  size: 20,
  number: 0
};

export const previewUsers: UserResponse[] = [
  {
    id: 'preview-user-1',
    tenantId: 'preview-tenant',
    email: 'admin@example.com',
    fullName: 'Tenant Administrator',
    roles: ['ROLE_TENANT_ADMIN'],
    active: true
  },
  {
    id: 'preview-user-2',
    tenantId: 'preview-tenant',
    email: 'dispatcher@example.com',
    fullName: 'Dispatch Operator',
    roles: ['ROLE_DISPATCHER'],
    active: true
  }
];
