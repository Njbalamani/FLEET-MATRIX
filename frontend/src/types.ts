export type Id = string | number;

export interface BaseEntity {
  id?: Id;
  tenantId?: string;
  createdAt?: string;
  updatedAt?: string;
  createdBy?: string;
  updatedBy?: string;
}

export interface LoginRequest {
  email: string;
  password: string;
}

export interface RefreshTokenRequest {
  refreshToken: string;
}

export interface AuthResponse {
  accessToken: string;
  refreshToken: string;
  tokenType: string;
  expiresInSeconds: number;
  tenantId: string;
  tenantName: string;
  roles: string[];
}

export type RefreshTokenResponse = AuthResponse;

export interface UserResponse {
  id?: Id;
  tenantId: string;
  email: string;
  fullName?: string;
  roles: string[];
  active: boolean;
}

export interface AuthUser extends UserResponse {
  tenantName: string;
}

export interface CreateUserRequest {
  email: string;
  password: string;
  fullName?: string;
  roles: string[];
}

export interface PageResponse<T> {
  content: T[];
  pageable?: Record<string, unknown>;
  last?: boolean;
  totalElements?: number;
  totalPages?: number;
  size?: number;
  number?: number;
  sort?: Record<string, unknown>;
  first?: boolean;
  numberOfElements?: number;
  empty?: boolean;
}

export type ListResponse<T> = T[] | PageResponse<T>;

export interface VehicleResponse {
  id: Id;
  registrationNumber: string;
  vin?: string;
  make?: string;
  model?: string;
  modelYear?: number;
  vehicleType?: string;
  capacityKg?: number;
  odometerKm?: number;
  status?: string;
  gpsDeviceId?: string;
  currentDriverId?: Id;
}

export interface CreateVehicleRequest {
  registrationNumber: string;
  vin?: string;
  make?: string;
  model?: string;
  modelYear?: number;
  vehicleType?: string;
  capacityKg?: number;
  odometerKm?: number;
  gpsDeviceId?: string;
}

export interface VehicleAvailabilityResponse {
  total: number;
  available: number;
  inService: number;
  onTrip: number;
  outOfService: number;
}

export interface ExpiringDocumentResponse {
  documentId: Id;
  vehicleId?: Id;
  registrationNumber?: string;
  documentType?: string;
  documentNumber?: string;
  expiryDate: string;
  daysUntilExpiry: number;
}

export interface MaintenanceRecord extends BaseEntity {
  vehicleId: Id;
  serviceType: string;
  serviceDate: string;
  nextDueDate?: string;
  odometerKm?: number;
  cost?: number;
  currency?: string;
  vendor?: string;
  notes?: string;
}

export interface VehicleDocument extends BaseEntity {
  vehicleId: Id;
  documentType: string;
  documentNumber?: string;
  issuedDate?: string;
  expiryDate: string;
  reminderDays?: number;
}

export interface DriverResponse {
  id: Id;
  employeeCode: string;
  firstName: string;
  lastName: string;
  email?: string;
  phone?: string;
  licenseNumber: string;
  licenseExpiry: string;
  status?: string;
  joinedAt?: string;
}

export interface DriverPerformanceResponse {
  driverId: Id;
  completedAssignments: number;
  totalShiftHours: number;
  licenseVerified: boolean;
}

export interface DriverAssignment extends BaseEntity {
  driverId: Id;
  vehicleId?: Id;
  shipmentId?: Id;
  assignedAt?: string;
  releasedAt?: string;
  status?: string;
}

export interface ShipmentResponse {
  id: Id;
  shipmentNumber: string;
  origin: string;
  destination: string;
  pickupTime?: string;
  deliveryTime?: string;
  deliveredAt?: string;
  status?: string;
  priority?: string;
  weightKg?: number;
  volumeM3?: number;
  driverId?: Id;
  vehicleId?: Id;
  warehouseId?: Id;
  podDocumentUrl?: string;
  podSignature?: string;
}

export interface ShipmentEvent extends BaseEntity {
  shipmentId: Id;
  status: string;
  location?: string;
  note?: string;
  latitude?: number;
  longitude?: number;
  occurredAt?: string;
}

export interface ShipmentStop extends BaseEntity {
  shipmentId: Id;
  sequence: number;
  locationName: string;
  stopType?: string;
  status?: string;
  latitude?: number;
  longitude?: number;
  plannedArrival?: string;
  actualArrival?: string;
}

export interface ShipmentTrackingResponse {
  shipment: ShipmentResponse;
  stops: ShipmentStop[];
  events: ShipmentEvent[];
}

export interface CreateShipmentRequest {
  origin: string;
  destination: string;
  pickupTime?: string;
  deliveryTime?: string;
  priority?: string;
  weightKg?: number;
  volumeM3?: number;
  driverId?: Id;
  vehicleId?: Id;
  warehouseId?: Id;
  stops?: Array<{
    locationName: string;
    latitude?: number;
    longitude?: number;
    stopType?: string;
    plannedArrival?: string;
  }>;
}

export interface StatusUpdateRequest {
  status: string;
  location?: string;
  latitude?: number;
  longitude?: number;
  note?: string;
}

export interface RouteStop extends BaseEntity {
  routeId: Id;
  sequence: number;
  shipmentId?: Id;
  name: string;
  latitude: number;
  longitude: number;
  priority?: string;
  eta?: string;
  distanceFromPreviousKm?: number;
}

export interface RouteResponse {
  id: Id;
  routeNumber: string;
  originLat: number;
  originLng: number;
  status?: string;
  totalDistanceKm?: number;
  totalDurationMin?: number;
  optimized?: boolean;
  stops: RouteStop[];
}

export interface RoutePoint {
  latitude: number;
  longitude: number;
  priority?: string;
}

export interface RouteLeg {
  distanceKm?: number;
  durationMin?: number;
  latitude?: number;
  longitude?: number;
}

export interface RouteResult {
  totalDistanceKm?: number;
  totalDurationMin?: number;
  legs: RouteLeg[];
}

export interface EtaResponse {
  routeId: Id;
  stopSequence: number;
  eta?: string;
  cumulativeDistanceKm?: number;
  cumulativeDurationMin?: number;
}

export interface WarehouseResponse extends BaseEntity {
  code: string;
  name: string;
  address?: string;
  city?: string;
  country?: string;
  latitude?: number;
  longitude?: number;
  capacityPallets?: number;
}

export interface InventoryAvailabilityResponse {
  warehouseId: Id;
  sku: string;
  name: string;
  unit?: string;
  quantityOnHand?: number;
  quantityReserved?: number;
  quantityAvailable?: number;
}

export interface Dispatch extends BaseEntity {
  warehouseId: Id;
  shipmentId: Id;
  scheduledAt: string;
  status?: string;
}

export interface VehiclePosition {
  vehicleId: Id;
  latitude?: number;
  longitude?: number;
  speedKph?: number;
  heading?: number;
  recordedAt?: string;
  source?: string;
  simulated: boolean;
}

export interface FinanceSummaryResponse {
  fuelTotal?: number;
  tripTotal?: number;
  deliveryCostTotal?: number;
  invoiceTotal?: number;
  paidTotal?: number;
  currency?: string;
}

export interface InvoiceResponse {
  id: Id;
  invoiceNumber: string;
  customer: string;
  shipmentId?: Id;
  amount: number;
  currency?: string;
  status?: string;
  issuedAt?: string;
  dueAt?: string;
  paidAt?: string;
}

export interface FleetUtilizationResponse {
  totalVehicles: number;
  availableVehicles: number;
  onTripVehicles: number;
  utilizationPercent: number;
}

export interface DeliveryPerformanceResponse {
  totalShipments: number;
  delivered: number;
  successRatePercent: number;
  averageDeliveryDurationHours?: number;
  averageCostPerDelivery?: number;
}

export interface DriverPerformanceReportResponse {
  totalDrivers: number;
  activeDrivers: number;
  assignmentsCompleted: number;
  averageShiftHours?: number;
}

export interface OperatingCostSummaryResponse {
  fuelTotal?: number;
  tripTotal?: number;
  deliveryCostTotal?: number;
  invoiceTotal?: number;
  currency?: string;
}

export interface DashboardResponse {
  fleetUtilization: FleetUtilizationResponse;
  deliveryPerformance: DeliveryPerformanceResponse;
  driverPerformance: DriverPerformanceReportResponse;
  operatingCosts: OperatingCostSummaryResponse;
  activeAlertsCount: number;
}

export interface NotificationResponse {
  id: Id;
  recipient?: string;
  channel?: string;
  title: string;
  message: string;
  status?: string;
  eventType?: string;
  aggregateId?: Id;
  readAt?: string;
  createdAt?: string;
}

export interface AuditLog extends BaseEntity {
  action: string;
  entityType: string;
  entityId?: string;
  actor: string;
  details?: string;
  occurredAt?: string;
}

export interface MetricPoint {
  label: string;
  value: number;
  secondaryValue?: number;
}
