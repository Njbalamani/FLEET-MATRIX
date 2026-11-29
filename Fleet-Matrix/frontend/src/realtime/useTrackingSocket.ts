import { useEffect, useRef, useState } from 'react';
import { Client, type IMessage } from '@stomp/stompjs';
import SockJS from 'sockjs-client';
import { getWebSocketUrl } from '../api/client';
import type { VehiclePosition } from '../types';

export type TrackingSocketStatus = 'idle' | 'connecting' | 'connected' | 'error';

function isPosition(value: unknown): value is VehiclePosition {
  if (typeof value !== 'object' || value === null) {
    return false;
  }
  return 'vehicleId' in value && 'latitude' in value && 'longitude' in value;
}

export function useTrackingSocket({
  enabled,
  token,
  tenantId,
  onPosition
}: {
  enabled: boolean;
  token: string | null;
  tenantId: string | null;
  onPosition: (position: VehiclePosition) => void;
}): TrackingSocketStatus {
  const [status, setStatus] = useState<TrackingSocketStatus>('idle');
  const onPositionRef = useRef(onPosition);
  onPositionRef.current = onPosition;

  useEffect(() => {
    if (!enabled || !token || !tenantId) {
      setStatus('idle');
      return;
    }

    setStatus('connecting');
    let active = true;
    let subscription: { unsubscribe: () => void } | null = null;

    const client = new Client({
      webSocketFactory: () => new SockJS(getWebSocketUrl()),
      connectHeaders: { token },
      reconnectDelay: 5000,
      heartbeatIncoming: 10000,
      heartbeatOutgoing: 10000,
      onConnect: () => {
        if (active) {
          setStatus('connected');
        }
        subscription = client.subscribe(`/topic/tracking.${tenantId}`, (message: IMessage) => {
          try {
            const payload: unknown = JSON.parse(message.body);
            if (isPosition(payload)) {
              onPositionRef.current(payload);
            }
          } catch {
            if (active) {
              setStatus('error');
            }
          }
        });
      },
      onStompError: () => {
        if (active) {
          setStatus('error');
        }
      },
      onWebSocketClose: () => {
        if (active) {
          setStatus('connecting');
        }
      }
    });

    client.activate();

    return () => {
      active = false;
      subscription?.unsubscribe();
      void client.deactivate();
      setStatus('idle');
    };
  }, [enabled, token, tenantId]);

  return status;
}
