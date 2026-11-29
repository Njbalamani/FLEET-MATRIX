import { useCallback, useMemo, useState } from 'react';
import { Bell, CheckCheck, RefreshCw } from 'lucide-react';
import { api } from '../api/client';
import { Card, EmptyState, ErrorBanner, PageHeader, PreviewNotice, StatusBadge } from '../components/ui';
import { previewNotifications } from '../data/previewData';
import { useApiData } from '../hooks/useApiData';
import { formatDate, formatNumber } from '../utils/format';
import type { NotificationResponse } from '../types';

function isRead(notification: NotificationResponse): boolean {
  return Boolean(notification.readAt);
}

export function NotificationsPage() {
  const notifications = useApiData({ fetcher: api.notifications.list, fallback: previewNotifications });
  const unread = useApiData({ fetcher: api.notifications.unreadCount, fallback: 0 });
  const [showUnreadOnly, setShowUnreadOnly] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [busyId, setBusyId] = useState<string | null>(null);

  const rows = Array.isArray(notifications.data) ? notifications.data : previewNotifications;
  const filtered = useMemo(
    () => (showUnreadOnly ? rows.filter((notification) => !isRead(notification)) : rows),
    [rows, showUnreadOnly]
  );

  const reloadAll = useCallback(() => {
    void Promise.all([notifications.reload(), unread.reload()]);
  }, [notifications.reload, unread.reload]);

  async function markRead(notification: NotificationResponse): Promise<void> {
    setError(null);
    setBusyId(String(notification.id));
    try {
      await api.notifications.markRead(notification.id);
      await reloadAll();
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Unable to mark notification as read');
    } finally {
      setBusyId(null);
    }
  }

  async function markAllRead(): Promise<void> {
    const unreadRows = rows.filter((notification) => !isRead(notification));
    for (const notification of unreadRows) {
      await markRead(notification);
    }
  }

  return (
    <div className="page-stack">
      <PageHeader
        eyebrow="Inbox"
        title="Notifications"
        description="System events and operational alerts delivered to your tenant."
        actions={
          <div className="header-status">
            <button
              type="button"
              className="secondary-button"
              onClick={() => setShowUnreadOnly((current) => !current)}
            >
              {showUnreadOnly ? 'Show all' : 'Unread only'}
            </button>
            <button type="button" className="secondary-button" onClick={reloadAll}>
              <RefreshCw size={16} /> Refresh
            </button>
          </div>
        }
      />
      <PreviewNotice active={notifications.isOfflinePreview || unread.isOfflinePreview} />
      <ErrorBanner message={error ?? notifications.error ?? unread.error} onRetry={reloadAll} />

      <div className="notification-summary">
        <div className="notification-summary-icon">
          <Bell size={22} />
        </div>
        <div>
          <span>Unread notifications</span>
          <strong>{formatNumber(unread.data)}</strong>
        </div>
        <button
          type="button"
          className="primary-button"
          onClick={() => void markAllRead()}
          disabled={busyId !== null || unread.data === 0}
        >
          <CheckCheck size={16} /> Mark all read
        </button>
      </div>

      <Card title="Notification feed" subtitle={`${formatNumber(filtered.length)} messages`}>
        {filtered.length === 0 ? (
          <EmptyState title="No notifications" description="Operational alerts will appear here." />
        ) : (
          <ul className="notification-list">
            {filtered.map((notification) => (
              <li key={String(notification.id)} className={isRead(notification) ? 'notification-read' : 'notification-unread'}>
                <span className="notification-unread-dot" />
                <div className="notification-copy">
                  <div className="notification-title-row">
                    <strong>{notification.title}</strong>
                    <StatusBadge value={notification.status ?? notification.eventType} />
                  </div>
                  <p>{notification.message}</p>
                  <small>
                    {formatDate(notification.createdAt)}
                    {notification.channel ? ` · ${notification.channel}` : ''}
                    {notification.eventType ? ` · ${notification.eventType}` : ''}
                  </small>
                </div>
                {!isRead(notification) ? (
                  <button
                    type="button"
                    className="small-button"
                    disabled={busyId === String(notification.id)}
                    onClick={() => void markRead(notification)}
                  >
                    Mark read
                  </button>
                ) : null}
              </li>
            ))}
          </ul>
        )}
      </Card>
    </div>
  );
}
