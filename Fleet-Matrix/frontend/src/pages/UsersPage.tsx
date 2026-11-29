import { useCallback, useState } from 'react';
import { RefreshCw } from 'lucide-react';
import { api } from '../api/client';
import { DataTable, type DataTableColumn } from '../components/DataTable';
import { Card, ErrorBanner, PageHeader, PreviewNotice, StatusBadge } from '../components/ui';
import { previewUsers } from '../data/previewData';
import { useApiData } from '../hooks/useApiData';
import type { UserResponse } from '../types';

const roleOptions = [
  'ROLE_PLATFORM_ADMIN',
  'ROLE_TENANT_ADMIN',
  'ROLE_FLEET_MANAGER',
  'ROLE_DISPATCHER',
  'ROLE_DRIVER',
  'ROLE_WAREHOUSE_MANAGER',
  'ROLE_FINANCE_MANAGER',
  'ROLE_ANALYST',
  'ROLE_AUDITOR'
];

export function UsersPage() {
  const users = useApiData({ fetcher: api.users.list, fallback: previewUsers });
  const [email, setEmail] = useState('');
  const [fullName, setFullName] = useState('');
  const [password, setPassword] = useState('');
  const [roles, setRoles] = useState<string[]>(['ROLE_DISPATCHER']);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const rows = Array.isArray(users.data) ? users.data : previewUsers;

  async function createUser(): Promise<void> {
    if (!email.trim() || !password || roles.length === 0) {
      setError('Enter an email and password and select at least one role.');
      return;
    }
    setError(null);
    setNotice(null);
    setBusy(true);
    try {
      await api.users.create({
        email: email.trim(),
        password,
        fullName: fullName.trim() || undefined,
        roles
      });
      setEmail('');
      setFullName('');
      setPassword('');
      setRoles(['ROLE_DISPATCHER']);
      setNotice('User created');
      await users.reload();
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Unable to create user');
    } finally {
      setBusy(false);
    }
  }

  const reload = useCallback(() => void users.reload(), [users.reload]);

  const columns: Array<DataTableColumn<UserResponse>> = [
    {
      key: 'user',
      header: 'User',
      render: (row) => (
        <div className="cell-stack">
          <strong>{row.fullName ?? row.email}</strong>
          <small>{row.email}</small>
        </div>
      )
    },
    {
      key: 'roles',
      header: 'Roles',
      render: (row) => (
        <div className="badge-cluster">
          {(row.roles ?? []).map((role) => (
            <span className="role-badge" key={role}>
              {role.replace(/^ROLE_/, '')}
            </span>
          ))}
        </div>
      )
    },
    {
      key: 'status',
      header: 'Status',
      render: (row) => <StatusBadge value={row.active ? 'ACTIVE' : 'SUSPENDED'} />
    },
    {
      key: 'tenant',
      header: 'Tenant',
      render: (row) => row.tenantId
    }
  ];

  return (
    <div className="page-stack">
      <PageHeader
        eyebrow="Administration"
        title="Users"
        description="Tenant user accounts and role assignments."
        actions={
          <button type="button" className="secondary-button" onClick={reload}>
            <RefreshCw size={16} /> Refresh
          </button>
        }
      />
      <PreviewNotice active={users.isOfflinePreview} />
      {(error || users.error) ? <ErrorBanner message={error ?? users.error} onRetry={reload} /> : null}
      {notice ? <div className="notice notice-success">{notice}</div> : null}

      <div className="two-column-layout users-layout">
        <Card title="User accounts" subtitle={`${rows.length} accounts`}>
          <DataTable
            columns={columns}
            rows={rows}
            rowKey={(row) => String(row.id)}
            exportName="users"
            pageSize={10}
          />
        </Card>

        <Card title="Create user" subtitle="Assign one or more roles">
          <div className="form-stack">
            <label className="field-label" htmlFor="user-email">Email</label>
            <input
              id="user-email"
              type="email"
              value={email}
              onChange={(event) => setEmail(event.target.value)}
              placeholder="name@company.com"
            />
            <label className="field-label" htmlFor="user-name">Full name</label>
            <input
              id="user-name"
              value={fullName}
              onChange={(event) => setFullName(event.target.value)}
              placeholder="Optional"
            />
            <label className="field-label" htmlFor="user-password">Temporary password</label>
            <input
              id="user-password"
              type="password"
              value={password}
              onChange={(event) => setPassword(event.target.value)}
            />
            <fieldset className="role-fieldset">
              <legend>Roles</legend>
              <div className="role-options">
                {roleOptions.map((role) => (
                  <label key={role} className="checkbox-row">
                    <input
                      type="checkbox"
                      checked={roles.includes(role)}
                      onChange={(event) =>
                        setRoles((current) =>
                          event.target.checked ? [...current, role] : current.filter((item) => item !== role)
                        )
                      }
                    />
                    <span>{role.replace(/^ROLE_/, '').replace(/_/g, ' ')}</span>
                  </label>
                ))}
              </div>
            </fieldset>
            <button type="button" className="primary-button" disabled={busy} onClick={() => void createUser()}>
              Create user
            </button>
          </div>
        </Card>
      </div>
    </div>
  );
}
