import { describe, expect, it } from 'vitest';
import { renderHook, waitFor } from '@testing-library/react';
import { useApiData } from '../hooks/useApiData';

describe('useApiData', () => {
  it('returns fetched data when the API succeeds', async () => {
    const { result } = renderHook(() =>
      useApiData({
        fetcher: () => Promise.resolve({ value: 42 }),
        fallback: { value: 0 }
      })
    );

    await waitFor(() => expect(result.current.data).toEqual({ value: 42 }));
    expect(result.current.isOfflinePreview).toBe(false);
    expect(result.current.error).toBeNull();
  });

  it('uses fallback data and flags offline preview when the API fails', async () => {
    const { result } = renderHook(() =>
      useApiData({
        fetcher: () => Promise.reject(new Error('Network down')),
        fallback: { value: -1 }
      })
    );

    await waitFor(() => expect(result.current.isOfflinePreview).toBe(true));
    expect(result.current.data).toEqual({ value: -1 });
    expect(result.current.error).toBe('Network down');
    expect(result.current.loading).toBe(false);
  });
});
