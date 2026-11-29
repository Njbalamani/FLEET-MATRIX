import { beforeEach, describe, expect, it, vi } from 'vitest';
import {
  ApiError,
  apiFetch,
  buildApiUrl,
  clearTokens,
  getStoredRoles,
  getTenantName,
  persistAuthResponse,
  persistUser,
  readStoredUser,
  withQuery
} from '../api/client';

describe('api client', () => {
  beforeEach(() => {
    localStorage.clear();
    vi.unstubAllGlobals();
  });

  it('builds URLs and query strings', () => {
    expect(buildApiUrl('/fleet/vehicles', 'http://localhost:8080/api/v1/')).toBe(
      'http://localhost:8080/api/v1/fleet/vehicles'
    );
    expect(withQuery('/tracking/1/history', { from: '2026-11-29T00:00:00Z', limit: 50, to: undefined })).toBe(
      '/tracking/1/history?from=2026-11-29T00%3A00%3A00Z&limit=50'
    );
  });

  it('persists session and user without clearing the tenant name', () => {
    persistAuthResponse({
      accessToken: 'token',
      refreshToken: 'refresh',
      tenantId: 'tenant-1',
      tenantName: 'Northstar Logistics',
      roles: ['ROLE_DISPATCHER']
    });
    persistUser({
      id: 'user-1',
      tenantId: 'tenant-1',
      email: 'dispatcher@example.com',
      roles: ['ROLE_DISPATCHER'],
      active: true
    });

    expect(getTenantName()).toBe('Northstar Logistics');
    expect(getStoredRoles()).toEqual(['ROLE_DISPATCHER']);
    expect(readStoredUser()).toMatchObject({
      tenantName: 'Northstar Logistics',
      email: 'dispatcher@example.com',
      active: true
    });

    clearTokens();
    expect(readStoredUser()).toBeNull();
  });

  it('uses ProblemDetail messages for API errors', async () => {
    const response = new Response(
      JSON.stringify({ type: 'about:blank', title: 'Bad Request', status: 400, detail: 'Invalid shipment status' }),
      { status: 400, headers: { 'Content-Type': 'application/json' } }
    );
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(response));

    await expect(apiFetch('/shipments/1/status', { method: 'PATCH' })).rejects.toMatchObject({
      name: 'ApiError',
      status: 400,
      message: 'Invalid shipment status'
    } satisfies Partial<ApiError>);
  });
});
