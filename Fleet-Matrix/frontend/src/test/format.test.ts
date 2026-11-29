import { describe, expect, it } from 'vitest';
import {
  formatNumber,
  formatPercent,
  getStatusTone,
  normalizeList,
  positionFromRecord,
  routeToPolyline
} from '../utils/format';

describe('format utilities', () => {
  it('normalizes arrays and paginated responses', () => {
    expect(normalizeList([1, 2])).toEqual([1, 2]);
    expect(normalizeList({ content: [3, 4] })).toEqual([3, 4]);
    expect(normalizeList(null)).toEqual([]);
  });

  it('maps a tracking position and preserves simulated status', () => {
    const position = positionFromRecord({
      vehicleId: 'v-1',
      latitude: 37.7749,
      longitude: -122.4194,
      speedKph: 64,
      simulated: true,
      recordedAt: '2026-11-29T09:00:00Z'
    });

    expect(position).toMatchObject({
      id: 'v-1',
      label: 'Vehicle v-1',
      latitude: 37.7749,
      longitude: -122.4194,
      speedKph: 64,
      simulated: true
    });
  });

  it('sorts route stops by sequence when building a polyline', () => {
    const polyline = routeToPolyline({
      id: 'r-1',
      routeNumber: 'RTE-1',
      originLat: 37,
      originLng: -122,
      stops: [
        {
          id: 's-2',
          routeId: 'r-1',
          sequence: 2,
          name: 'Second',
          latitude: 38,
          longitude: -121
        },
        {
          id: 's-1',
          routeId: 'r-1',
          sequence: 1,
          name: 'First',
          latitude: 37.5,
          longitude: -121.5
        }
      ]
    });

    expect(polyline?.points).toEqual([
      [37, -122],
      [37.5, -121.5],
      [38, -121]
    ]);
  });

  it('formats numbers and percentages', () => {
    expect(formatNumber(1234.56, 1)).toBe('1,234.6');
    expect(formatPercent(91.75, 1)).toBe('91.8%');
    expect(formatNumber(undefined)).toBe('—');
  });

  it('maps statuses to tones', () => {
    expect(getStatusTone('DELIVERED')).toBe('success');
    expect(getStatusTone('IN_TRANSIT')).toBe('info');
    expect(getStatusTone('OVERDUE')).toBe('warning');
    expect(getStatusTone('CANCELLED')).toBe('danger');
    expect(getStatusTone('UNKNOWN')).toBe('neutral');
  });
});
