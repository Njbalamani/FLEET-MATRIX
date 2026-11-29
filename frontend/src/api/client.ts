import type {
  AuditLog,
  AuthResponse,
  AuthUser,
  CreateVehicleRequest,
  DashboardResponse,
  DeliveryPerformanceResponse,
  Dispatch,
  DriverAssignment,
  DriverPerformanceReportResponse,
  DriverPerformanceResponse,
  DriverResponse,
  EtaResponse,
  ExpiringDocumentResponse,
  FinanceSummaryResponse,
  FleetUtilizationResponse,
  Id,
  InventoryAvailabilityResponse,
  InvoiceResponse,
  ListResponse,
  LoginRequest,
  MaintenanceRecord,
  NotificationResponse,
  OperatingCostSummaryResponse,
  PageResponse,
  RefreshTokenRequest,
  RefreshTokenResponse,
  RoutePoint,
  RouteResponse,
  RouteResult,
  ShipmentEvent,
  ShipmentResponse,
  ShipmentTrackingResponse,
  StatusUpdateRequest,
  UserResponse,
  VehicleAvailabilityResponse,
  VehicleDocument,
  VehiclePosition,
  VehicleResponse,
  WarehouseResponse
} from '../types';

export const STORAGE_KEYS = {
  accessToken: 'fleetmatrix.accessToken',
  refreshToken: 'fleetmatrix.refreshToken',
  tenantId: 'fleetmatrix.tenantId',
  tenantName: 'fleetmatrix.tenantName',
  roles: 'fleetmatrix.roles',
  user: 'fleetmatrix.user'
} as const;

const API_BASE_URL = (import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api/v1').trim();

export interface SessionPayload {
  accessToken?: string;
  refreshToken?: string;
  tokenType?: string;
  expiresInSeconds?: number;
  tenantId?: string;
  tenantName?: string;
  roles?: string[];
}

export class ApiError extends Error {
  readonly status: number;

  constructor(message: string, status: number) {
    super(message);
    this.name = 'ApiError';
    this.status = status;
  }
}

export function buildApiUrl(path: string, baseUrl: string = API_BASE_URL): string {
  const base = baseUrl.replace(/\/+$/, '');
  if (/^https?:\/\//i.test(path)) {
    return path;
  }
  return `${base}/${path.replace(/^\/+/, '')}`;
}

export function withQuery(
  path: string,
  params: Record<string, string | number | boolean | undefined | null>
): string {
  const search = new URLSearchParams();
  Object.entries(params).forEach(([key, value]) => {
    if (value !== undefined && value !== null && value !== '') {
      search.set(key, String(value));
    }
  });
  const query = search.toString();
  return query ? `${path}?${query}` : path;
}

function encodeId(id: Id): string {
  return encodeURIComponent(String(id));
}

export function getAccessToken(): string | null {
  return localStorage.getItem(STORAGE_KEYS.accessToken);
}

export function getRefreshToken(): string | null {
  return localStorage.getItem(STORAGE_KEYS.refreshToken);
}

export function getTenantId(): string | null {
  return localStorage.getItem(STORAGE_KEYS.tenantId);
}

export function getTenantName(): string | null {
  return localStorage.getItem(STORAGE_KEYS.tenantName);
}

export function getStoredRoles(): string[] {
  const raw = localStorage.getItem(STORAGE_KEYS.roles);
  if (!raw) {
    return [];
  }
  try {
    const parsed: unknown = JSON.parse(raw);
    return Array.isArray(parsed) ? parsed.filter((item): item is string => typeof item === 'string') : [];
  } catch {
    return [];
  }
}

export function persistAuthResponse(response: SessionPayload): void {
  if (response.accessToken) {
    localStorage.setItem(STORAGE_KEYS.accessToken, response.accessToken);
  }
  if (response.refreshToken) {
    localStorage.setItem(STORAGE_KEYS.refreshToken, response.refreshToken);
  }
  if (response.tenantId) {
    localStorage.setItem(STORAGE_KEYS.tenantId, response.tenantId);
  }
  if (response.tenantName) {
    localStorage.setItem(STORAGE_KEYS.tenantName, response.tenantName);
  }
  if (response.roles) {
    localStorage.setItem(STORAGE_KEYS.roles, JSON.stringify(response.roles));
  }
}

export function persistUser(user: UserResponse, tenantName: string | null = getTenantName()): void {
  localStorage.setItem(STORAGE_KEYS.user, JSON.stringify(user));
  persistAuthResponse({
    tenantId: user.tenantId,
    tenantName: tenantName ?? undefined,
    roles: user.roles
  });
}

export function readStoredUser(): AuthUser | null {
  if (!getAccessToken()) {
    return null;
  }
  const raw = localStorage.getItem(STORAGE_KEYS.user);
  if (!raw) {
    return {
      id: '',
      tenantId: getTenantId() ?? '',
      tenantName: getTenantName() ?? '',
      email: '',
      roles: getStoredRoles(),
      active: true
    };
  }
  try {
    const parsed = JSON.parse(raw) as Partial<AuthUser>;
    return {
      ...parsed,
      id: parsed.id ?? '',
      tenantId: parsed.tenantId ?? getTenantId() ?? '',
      tenantName: getTenantName() ?? '',
      email: parsed.email ?? '',
      roles: parsed.roles ?? getStoredRoles(),
      active: parsed.active ?? true
    };
  } catch {
    return null;
  }
}

export function clearTokens(): void {
  Object.values(STORAGE_KEYS).forEach((key) => localStorage.removeItem(key));
}

export function getWebSocketUrl(): string {
  const configured = import.meta.env.VITE_WS_URL;
  if (configured) {
    return configured;
  }
  const origin = API_BASE_URL.replace(/\/api\/v1\/?$/, '').replace(/\/+$/, '');
  const wsOrigin = origin.replace(/^http:\/\//, 'ws://').replace(/^https:\/\//, 'wss://');
  return `${wsOrigin}/ws`;
}

let refreshPromise: Promise<string | null> | null = null;

async function refreshAccessToken(): Promise<string | null> {
  const refreshToken = getRefreshToken();
  if (!refreshToken) {
    return null;
  }
  if (!refreshPromise) {
    refreshPromise = (async () => {
      try {
        const response = await fetch(buildApiUrl('/auth/refresh'), {
          method: 'POST',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify({ refreshToken } satisfies RefreshTokenRequest)
        });
        if (!response.ok) {
          clearTokens();
          return null;
        }
        const payload = (await response.json()) as RefreshTokenResponse;
        persistAuthResponse(payload);
        return payload.accessToken ?? null;
      } catch {
        return null;
      } finally {
        refreshPromise = null;
      }
    })();
  }
  return refreshPromise;
}

async function readErrorMessage(response: Response): Promise<string> {
  try {
    const payload = (await response.json()) as {
      message?: string;
      detail?: string;
      error?: string;
      title?: string;
    };
    return payload.detail ?? payload.message ?? payload.error ?? payload.title ?? `Request failed with status ${response.status}`;
  } catch {
    return `Request failed with status ${response.status}`;
  }
}

export async function apiFetch<T>(path: string, options: RequestInit = {}, retryOnUnauthorized = true): Promise<T> {
  const headers = new Headers(options.headers);
  const token = getAccessToken();
  if (token) {
    headers.set('Authorization', `Bearer ${token}`);
  }
  if (options.body && !headers.has('Content-Type') && !(options.body instanceof FormData)) {
    headers.set('Content-Type', 'application/json');
  }

  const response = await fetch(buildApiUrl(path), { ...options, headers });

  if (response.status === 401 && retryOnUnauthorized && !path.startsWith('/auth/')) {
    const refreshedToken = await refreshAccessToken();
    if (refreshedToken) {
      return apiFetch<T>(path, options, false);
    }
  }

  if (!response.ok) {
    throw new ApiError(await readErrorMessage(response), response.status);
  }

  if (response.status === 204) {
    return undefined as T;
  }
  return (await response.json()) as T;
}

function body(value: unknown): string {
  return JSON.stringify(value);
}

export const api = {
  auth: {
    login: (credentials: LoginRequest): Promise<AuthResponse> =>
      apiFetch<AuthResponse>('/auth/login', { method: 'POST', body: body(credentials) }, false),
    refresh: (refreshToken: string): Promise<RefreshTokenResponse> =>
      apiFetch<RefreshTokenResponse>(
        '/auth/refresh',
        { method: 'POST', body: body({ refreshToken } satisfies RefreshTokenRequest) },
        false
      ),
    me: (): Promise<UserResponse> => apiFetch<UserResponse>('/auth/me')
  },
  users: {
    list: (): Promise<UserResponse[]> => apiFetch<UserResponse[]>('/users'),
    create: (payload: {
      email: string;
      password: string;
      fullName?: string;
      roles: string[];
    }): Promise<UserResponse> => apiFetch<UserResponse>('/users', { method: 'POST', body: body(payload) })
  },
  fleet: {
    vehicles: (): Promise<VehicleResponse[]> => apiFetch<VehicleResponse[]>('/fleet/vehicles'),
    create: (payload: CreateVehicleRequest): Promise<VehicleResponse> =>
      apiFetch<VehicleResponse>('/fleet/vehicles', { method: 'POST', body: body(payload) }),
    vehicle: (id: Id): Promise<VehicleResponse> => apiFetch<VehicleResponse>(`/fleet/vehicles/${encodeId(id)}`),
    availability: (): Promise<VehicleAvailabilityResponse> =>
      apiFetch<VehicleAvailabilityResponse>('/fleet/availability'),
    expiringDocuments: (days?: number): Promise<ExpiringDocumentResponse[]> =>
      apiFetch<ExpiringDocumentResponse[]>(withQuery('/fleet/documents/expiring', { days })),
    setAvailability: (id: Id, status: string): Promise<VehicleResponse> =>
      apiFetch<VehicleResponse>(withQuery(`/fleet/vehicles/${encodeId(id)}/availability`, { status }), {
        method: 'PATCH'
      }),
    maintenance: (id: Id): Promise<MaintenanceRecord[]> =>
      apiFetch<MaintenanceRecord[]>(`/fleet/vehicles/${encodeId(id)}/maintenance`),
    addMaintenance: (id: Id, payload: Record<string, unknown>): Promise<MaintenanceRecord> =>
      apiFetch<MaintenanceRecord>(`/fleet/vehicles/${encodeId(id)}/maintenance`, {
        method: 'POST',
        body: body(payload)
      }),
    documents: (id: Id): Promise<VehicleDocument[]> =>
      apiFetch<VehicleDocument[]>(`/fleet/vehicles/${encodeId(id)}/documents`),
    addDocument: (id: Id, payload: Record<string, unknown>): Promise<VehicleDocument> =>
      apiFetch<VehicleDocument>(`/fleet/vehicles/${encodeId(id)}/documents`, {
        method: 'POST',
        body: body(payload)
      }),
    assignDriver: (id: Id, driverId: Id): Promise<VehicleResponse> =>
      apiFetch<VehicleResponse>(withQuery(`/fleet/vehicles/${encodeId(id)}/assign-driver`, { driverId }), {
        method: 'POST'
      })
  },
  drivers: {
    list: (): Promise<DriverResponse[]> => apiFetch<DriverResponse[]>('/drivers'),
    get: (id: Id): Promise<DriverResponse> => apiFetch<DriverResponse>(`/drivers/${encodeId(id)}`),
    create: (payload: Record<string, unknown>): Promise<DriverResponse> =>
      apiFetch<DriverResponse>('/drivers', { method: 'POST', body: body(payload) }),
    addLicense: (id: Id, payload: Record<string, unknown>): Promise<Record<string, unknown>> =>
      apiFetch<Record<string, unknown>>(`/drivers/${encodeId(id)}/licenses`, {
        method: 'POST',
        body: body(payload)
      }),
    verifyLicense: (licenseId: Id): Promise<Record<string, unknown>> =>
      apiFetch<Record<string, unknown>>(`/drivers/licenses/${encodeId(licenseId)}/verify`, { method: 'POST' }),
    startShift: (payload: Record<string, unknown>): Promise<Record<string, unknown>> =>
      apiFetch<Record<string, unknown>>('/drivers/shifts', { method: 'POST', body: body(payload) }),
    endShift: (shiftId: Id): Promise<Record<string, unknown>> =>
      apiFetch<Record<string, unknown>>(`/drivers/shifts/${encodeId(shiftId)}/end`, { method: 'POST' }),
    createAssignment: (payload: Record<string, unknown>): Promise<DriverAssignment> =>
      apiFetch<DriverAssignment>('/drivers/assignments', { method: 'POST', body: body(payload) }),
    assignments: (id: Id): Promise<DriverAssignment[]> =>
      apiFetch<DriverAssignment[]>(`/drivers/${encodeId(id)}/assignments`),
    performance: (id: Id): Promise<DriverPerformanceResponse> =>
      apiFetch<DriverPerformanceResponse>(`/drivers/${encodeId(id)}/performance`)
  },
  shipments: {
    list: (): Promise<ShipmentResponse[]> => apiFetch<ShipmentResponse[]>('/shipments'),
    get: (id: Id): Promise<ShipmentResponse> => apiFetch<ShipmentResponse>(`/shipments/${encodeId(id)}`),
    track: (id: Id): Promise<ShipmentTrackingResponse> =>
      apiFetch<ShipmentTrackingResponse>(`/shipments/${encodeId(id)}/track`),
    create: (payload: Record<string, unknown>): Promise<ShipmentResponse> =>
      apiFetch<ShipmentResponse>('/shipments', { method: 'POST', body: body(payload) }),
    updateStatus: (id: Id, payload: StatusUpdateRequest): Promise<ShipmentResponse> =>
      apiFetch<ShipmentResponse>(`/shipments/${encodeId(id)}/status`, {
        method: 'PATCH',
        body: body(payload)
      }),
    proofOfDelivery: (id: Id, payload: Record<string, unknown>): Promise<ShipmentResponse> =>
      apiFetch<ShipmentResponse>(`/shipments/${encodeId(id)}/proof-of-delivery`, {
        method: 'POST',
        body: body(payload)
      }),
    events: (id: Id): Promise<ShipmentEvent[]> =>
      apiFetch<ShipmentEvent[]>(`/shipments/${encodeId(id)}/events`)
  },
  routes: {
    create: (payload: Record<string, unknown>): Promise<RouteResponse> =>
      apiFetch<RouteResponse>('/routes', { method: 'POST', body: body(payload) }),
    get: (id: Id): Promise<RouteResponse> => apiFetch<RouteResponse>(`/routes/${encodeId(id)}`),
    optimize: (points: RoutePoint[]): Promise<RouteResult> =>
      apiFetch<RouteResult>('/routes/optimize', { method: 'POST', body: body(points) }),
    fromShipments: (shipmentIds: Id[]): Promise<RouteResponse> =>
      apiFetch<RouteResponse>('/routes/from-shipments', {
        method: 'POST',
        body: body(shipmentIds.map(String))
      }),
    eta: (id: Id, stop: number): Promise<EtaResponse> =>
      apiFetch<EtaResponse>(withQuery(`/routes/${encodeId(id)}/eta`, { stop }))
  },
  warehouses: {
    list: (): Promise<WarehouseResponse[]> => apiFetch<WarehouseResponse[]>('/warehouses'),
    create: (payload: Record<string, unknown>): Promise<WarehouseResponse> =>
      apiFetch<WarehouseResponse>('/warehouses', { method: 'POST', body: body(payload) }),
    inventory: (id: Id): Promise<InventoryAvailabilityResponse[]> =>
      apiFetch<InventoryAvailabilityResponse[]>(`/warehouses/${encodeId(id)}/inventory`),
    addInventory: (id: Id, payload: Record<string, unknown>): Promise<Record<string, unknown>> =>
      apiFetch<Record<string, unknown>>(`/warehouses/${encodeId(id)}/inventory`, {
        method: 'POST',
        body: body(payload)
      }),
    dispatches: (id: Id): Promise<Dispatch[]> => apiFetch<Dispatch[]>(`/warehouses/${encodeId(id)}/dispatches`),
    createDispatch: (payload: Record<string, unknown>): Promise<Dispatch> =>
      apiFetch<Dispatch>('/warehouses/dispatches', { method: 'POST', body: body(payload) })
  },
  tracking: {
    ingest: (payload: Record<string, unknown>): Promise<VehiclePosition> =>
      apiFetch<VehiclePosition>('/tracking/readings', { method: 'POST', body: body(payload) }),
    latest: (vehicleId: Id): Promise<VehiclePosition> =>
      apiFetch<VehiclePosition>(`/tracking/${encodeId(vehicleId)}/latest`),
    history: (
      vehicleId: Id,
      params: { from?: string; limit?: number } = {}
    ): Promise<VehiclePosition[]> =>
      apiFetch<VehiclePosition[]>(
        withQuery(`/tracking/${encodeId(vehicleId)}/history`, params)
      ),
    vehicles: (): Promise<VehiclePosition[]> => apiFetch<VehiclePosition[]>('/tracking/vehicles')
  },
  finance: {
    summary: (): Promise<FinanceSummaryResponse> => apiFetch<FinanceSummaryResponse>('/finance/summary'),
    invoices: (): Promise<InvoiceResponse[]> => apiFetch<InvoiceResponse[]>('/finance/invoices'),
    createInvoice: (payload: Record<string, unknown>): Promise<InvoiceResponse> =>
      apiFetch<InvoiceResponse>('/finance/invoices', { method: 'POST', body: body(payload) }),
    payInvoice: (id: Id): Promise<InvoiceResponse> =>
      apiFetch<InvoiceResponse>(`/finance/invoices/${encodeId(id)}/pay`, { method: 'POST' }),
    fuel: (payload: Record<string, unknown>): Promise<Record<string, unknown>> =>
      apiFetch<Record<string, unknown>>('/finance/fuel', { method: 'POST', body: body(payload) }),
    tripExpense: (payload: Record<string, unknown>): Promise<Record<string, unknown>> =>
      apiFetch<Record<string, unknown>>('/finance/trip-expenses', { method: 'POST', body: body(payload) }),
    deliveryCost: (payload: Record<string, unknown>): Promise<Record<string, unknown>> =>
      apiFetch<Record<string, unknown>>('/finance/delivery-costs', { method: 'POST', body: body(payload) })
  },
  analytics: {
    dashboard: (): Promise<DashboardResponse> => apiFetch<DashboardResponse>('/analytics/dashboard'),
    fleetUtilization: (): Promise<FleetUtilizationResponse> =>
      apiFetch<FleetUtilizationResponse>('/analytics/fleet-utilization'),
    deliveryPerformance: (): Promise<DeliveryPerformanceResponse> =>
      apiFetch<DeliveryPerformanceResponse>('/analytics/delivery-performance'),
    drivers: (): Promise<DriverPerformanceReportResponse> =>
      apiFetch<DriverPerformanceReportResponse>('/analytics/drivers'),
    costs: (): Promise<OperatingCostSummaryResponse> =>
      apiFetch<OperatingCostSummaryResponse>('/analytics/costs')
  },
  notifications: {
    list: (): Promise<NotificationResponse[]> => apiFetch<NotificationResponse[]>('/notifications'),
    unreadCount: (): Promise<number> => apiFetch<number>('/notifications/unread-count'),
    create: (payload: Record<string, unknown>): Promise<NotificationResponse> =>
      apiFetch<NotificationResponse>('/notifications', { method: 'POST', body: body(payload) }),
    markRead: (id: Id): Promise<NotificationResponse> =>
      apiFetch<NotificationResponse>(`/notifications/${encodeId(id)}/read`, { method: 'POST' })
  },
  audit: {
    list: (page = 0, size = 20): Promise<PageResponse<AuditLog>> =>
      apiFetch<PageResponse<AuditLog>>(withQuery('/audit', { page, size })),
    get: (id: Id): Promise<AuditLog> => apiFetch<AuditLog>(`/audit/${encodeId(id)}`)
  }
};

export type ApiList<T> = ListResponse<T>;
