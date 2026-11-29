import { useEffect, useState } from 'react';
import { NavLink, Outlet, useNavigate } from 'react-router-dom';
import { Bell, ChevronRight, LogOut, Menu, Search, ShieldCheck, X } from 'lucide-react';
import { api } from '../api/client';
import { useAuth } from '../auth/AuthContext';
import { navigation } from '../config/navigation';
import { CommandPalette } from './CommandPalette';
import { useApiData } from '../hooks/useApiData';
import { initials } from '../utils/format';

export function AppShell() {
  const { user, logout, hasAnyRole } = useAuth();
  const navigate = useNavigate();
  const [sidebarOpen, setSidebarOpen] = useState(false);
  const [commandOpen, setCommandOpen] = useState(false);
  const { data: unreadCount } = useApiData<number>({
    fetcher: api.notifications.unreadCount,
    fallback: 0
  });

  useEffect(() => {
    function handleKeyDown(event: KeyboardEvent): void {
      if ((event.ctrlKey || event.metaKey) && event.key.toLowerCase() === 'k') {
        event.preventDefault();
        setCommandOpen(true);
      }
    }
    window.addEventListener('keydown', handleKeyDown);
    return () => window.removeEventListener('keydown', handleKeyDown);
  }, []);

  function handleLogout(): void {
    logout();
    navigate('/login', { replace: true });
  }

  return (
    <div className="app-shell">
      <aside className={`sidebar ${sidebarOpen ? 'sidebar-open' : ''}`}>
        <div className="sidebar-brand">
          <div className="brand-mark">
            <ShieldCheck size={20} />
          </div>
          <div>
            <span className="brand-name">FleetMatrix</span>
            <span className="brand-caption">Control Tower</span>
          </div>
          <button
            type="button"
            className="icon-button sidebar-close"
            aria-label="Close navigation"
            onClick={() => setSidebarOpen(false)}
          >
            <X size={18} />
          </button>
        </div>

        <nav className="sidebar-nav" aria-label="Main navigation">
          {navigation.map((group) => {
            const items = group.items.filter((item) => hasAnyRole(item.roles ?? []));
            if (items.length === 0) {
              return null;
            }
            return (
              <div className="nav-group" key={group.label}>
                <p className="nav-group-label">{group.label}</p>
                {items.map((item) => {
                  const Icon = item.icon;
                  return (
                    <NavLink
                      key={item.to}
                      to={item.to}
                      end={item.end}
                      className={({ isActive }) => `nav-link ${isActive ? 'nav-link-active' : ''}`}
                      onClick={() => setSidebarOpen(false)}
                    >
                      <Icon size={18} />
                      <span>{item.label}</span>
                      <ChevronRight className="nav-chevron" size={15} />
                    </NavLink>
                  );
                })}
              </div>
            );
          })}
        </nav>

        <div className="sidebar-footer">
          <div className="tenant-chip">
            <span className="tenant-dot" />
            <div>
              <small>Tenant</small>
              <strong>{user?.tenantName || 'FleetMatrix'}</strong>
            </div>
          </div>
        </div>
      </aside>

      {sidebarOpen ? (
        <button
          type="button"
          className="sidebar-backdrop"
          aria-label="Close navigation"
          onClick={() => setSidebarOpen(false)}
        />
      ) : null}

      <div className="app-main">
        <header className="topbar">
          <button
            type="button"
            className="icon-button mobile-menu"
            aria-label="Open navigation"
            onClick={() => setSidebarOpen(true)}
          >
            <Menu size={20} />
          </button>
          <div className="topbar-context">
            <span className="live-dot" />
            <span>Operations workspace</span>
          </div>
          <div className="topbar-actions">
            <button
              type="button"
              className="command-trigger"
              onClick={() => setCommandOpen(true)}
              aria-label="Open command palette"
            >
              <Search size={15} />
              <span>Search or jump to…</span>
              <kbd>Ctrl K</kbd>
            </button>
            <NavLink to="/notifications" className="notification-link" aria-label="Notifications">
              <Bell size={19} />
              {unreadCount > 0 ? <span className="notification-count">{unreadCount}</span> : null}
            </NavLink>
            <div className="user-chip">
              <span className="avatar">{initials(user?.fullName ?? user?.email)}</span>
              <div>
                <strong>{user?.fullName ?? user?.email ?? 'Operator'}</strong>
                <small>{user?.roles?.[0]?.replace(/^ROLE_/, '') ?? 'Authenticated'}</small>
              </div>
            </div>
            <button type="button" className="icon-button" aria-label="Sign out" onClick={handleLogout}>
              <LogOut size={18} />
            </button>
          </div>
        </header>

        <main className="content-area">
          <Outlet />
        </main>
      </div>
      <CommandPalette open={commandOpen} onClose={() => setCommandOpen(false)} />
    </div>
  );
}
