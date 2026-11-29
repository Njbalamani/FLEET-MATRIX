import { useCallback, useEffect, useRef, useState, type DependencyList } from 'react';
import { ApiError } from '../api/client';

export interface UseApiDataOptions<T> {
  fetcher: () => Promise<T>;
  fallback: T;
  deps?: DependencyList;
  enabled?: boolean;
}

export interface UseApiDataResult<T> {
  data: T;
  loading: boolean;
  error: string | null;
  isOfflinePreview: boolean;
  reload: () => Promise<void>;
}

export function useApiData<T>({
  fetcher,
  fallback,
  deps = [],
  enabled = true
}: UseApiDataOptions<T>): UseApiDataResult<T> {
  const fetcherRef = useRef(fetcher);
  const fallbackRef = useRef(fallback);
  const enabledRef = useRef(enabled);
  fetcherRef.current = fetcher;
  fallbackRef.current = fallback;
  enabledRef.current = enabled;

  const [state, setState] = useState<Omit<UseApiDataResult<T>, 'reload'>>({
    data: fallback,
    loading: enabled,
    error: null,
    isOfflinePreview: false
  });

  const load = useCallback(async () => {
    if (!enabledRef.current) {
      setState({ data: fallbackRef.current, loading: false, error: null, isOfflinePreview: false });
      return;
    }
    setState((previous) => ({ ...previous, loading: true, error: null }));
    try {
      const data = await fetcherRef.current();
      setState({ data, loading: false, error: null, isOfflinePreview: false });
    } catch (error) {
      const message =
        error instanceof ApiError
          ? error.message
          : error instanceof Error
            ? error.message
            : 'Unable to load data';
      setState({ data: fallbackRef.current, loading: false, error: message, isOfflinePreview: true });
    }
  }, []);

  useEffect(() => {
    void load();
  }, [load, enabled, ...deps]);

  return { ...state, reload: load };
}
