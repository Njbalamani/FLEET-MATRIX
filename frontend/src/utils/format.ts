import type { RouteResponse, RouteResult } from '../types';
import type { MapPosition, MapRoutePolyline } from '../maps/types';

export function normalizeList<T>(value: T[] | { content?: T[] } | null | undefined): T[] {
  if (Array.isArray(value)) {
    return value;
  }
  if (value && Array.isArray(value.content)) {
    return value.content;
  }
  return [];
}

export function numberFrom(value: unknown): number | null {
  if (typeof value === 'number' && Number.isFinite(value)) {
    return value;
  }
  if (typeof value === 'string' && value.trim() !== '') {
    const parsed = Number(value);
    if (Number.isFinite(parsed)) {
      return parsed;
    }
  }
  return null;
}

export function stringFrom(value: unknown, fallback?: string): string | undefined {
  if (typeof value === 'string') {
    return value;
  }
  if (typeof value === 'number' || typeof value === 'boolean') {
    return String(value);
  }
  return fallback;
}

function isRecord(value: unknown): value is Record<string, unknown> {
  return typeof value === 'object' && value !== null && !Array.isArray(value);
}

export function positionFromRecord(value: unknown, index = 0): MapPosition | null {
  if (!isRecord(value)) {
    return null;
  }
  const latitude = numberFrom(value.latitude);
  const longitude = numberFrom(value.longitude);
  if (latitude === null || longitude === null) {
    return null;
  }
  const id = stringFrom(value.vehicleId ?? value.id ?? index, `position-${index}`) ?? `position-${index}`;
  const label =
    stringFrom(
      value.vehicleLabel ?? value.label ?? value.registrationNumber ?? value.name ?? value.locationName,
      undefined
    ) ??
    `Vehicle ${id}`;
  return {
    id,
    label,
    latitude,
    longitude,
    status: stringFrom(value.status, undefined),
    speedKph: numberFrom(value.speedKph ?? value.speed) ?? undefined,
    simulated: Boolean(value.simulated ?? false),
    updatedAt: stringFrom(value.recordedAt ?? value.lastSeen ?? value.timestamp, undefined)
  };
}

export function positionsFromRecords(values: unknown[]): MapPosition[] {
  return values
    .map((value, index) => positionFromRecord(value, index))
    .filter((position): position is MapPosition => position !== null);
}

export function routeToPolyline(route: RouteResponse): MapRoutePolyline | null {
  const points = (route.stops ?? [])
    .sort((left, right) => left.sequence - right.sequence)
    .map((stop) => {
      const latitude = numberFrom(stop.latitude);
      const longitude = numberFrom(stop.longitude);
      return latitude !== null && longitude !== null ? ([latitude, longitude] as [number, number]) : null;
    })
    .filter((point): point is [number, number] => point !== null);
  if (points.length === 0) {
    return null;
  }
  return {
    id: String(route.id),
    label: route.routeNumber,
    points: [[route.originLat, route.originLng], ...points],
    simulated: false
  };
}

export function routeResultToPolyline(result: RouteResult): MapRoutePolyline | null {
  const points = (result.legs ?? [])
    .map((leg) => {
      const latitude = numberFrom(leg.latitude);
      const longitude = numberFrom(leg.longitude);
      return latitude !== null && longitude !== null ? ([latitude, longitude] as [number, number]) : null;
    })
    .filter((point): point is [number, number] => point !== null);
  if (points.length === 0) {
    return null;
  }
  return {
    id: 'optimized-route',
    label: 'Optimized route',
    points,
    simulated: false
  };
}

export function formatNumber(value: number | undefined | null, digits = 0): string {
  if (value === undefined || value === null || !Number.isFinite(value)) {
    return '—';
  }
  return new Intl.NumberFormat('en-US', {
    minimumFractionDigits: digits,
    maximumFractionDigits: digits
  }).format(value);
}

export function formatCurrency(value: number | undefined | null, currency = 'USD'): string {
  if (value === undefined || value === null || !Number.isFinite(value)) {
    return '—';
  }
  return new Intl.NumberFormat('en-US', {
    style: 'currency',
    currency,
    maximumFractionDigits: 0
  }).format(value);
}

export function formatPercent(value: number | undefined | null, digits = 0): string {
  if (value === undefined || value === null || !Number.isFinite(value)) {
    return '—';
  }
  return `${formatNumber(value, digits)}%`;
}

export function formatDate(value: string | undefined | null): string {
  if (!value) {
    return '—';
  }
  const date = new Date(value);
  if (Number.isNaN(date.getTime())) {
    return value;
  }
  return new Intl.DateTimeFormat('en-US', {
    month: 'short',
    day: 'numeric',
    year: 'numeric',
    hour: '2-digit',
    minute: '2-digit'
  }).format(date);
}

export type StatusTone = 'success' | 'warning' | 'danger' | 'info' | 'neutral';

export function getStatusTone(value: string | undefined | null): StatusTone {
  const status = (value ?? '').toLowerCase();
  if (/delivered|completed|active|available|healthy|paid|online|on_time|on-time|resolved|verified/.test(status)) {
    return 'success';
  }
  if (/transit|in_progress|in-progress|loading|scheduled|assigned|pending|review|en_route/.test(status)) {
    return 'info';
  }
  if (/late|delayed|expiring|warning|idle|maintenance|unpaid|overdue/.test(status)) {
    return 'warning';
  }
  if (/cancelled|failed|critical|offline|suspended|breached|expired/.test(status)) {
    return 'danger';
  }
  return 'neutral';
}

export function initials(value: string | undefined | null): string {
  const parts = (value ?? '').trim().split(/\s+/).filter(Boolean);
  if (parts.length === 0) {
    return 'FM';
  }
  return (parts[0][0] ?? '') + (parts[1]?.[0] ?? '');
}
