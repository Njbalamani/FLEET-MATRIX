import type { LucideIcon } from 'lucide-react';
import {
  BarChart3,
  Bell,
  LayoutDashboard,
  MapPinned,
  Package,
  Route as RouteIcon,
  ScrollText,
  ShieldCheck,
  Truck,
  Users,
  Wallet,
  Warehouse
} from 'lucide-react';

export interface NavItem {
  to: string;
  label: string;
  icon: LucideIcon;
  roles?: string[];
  keywords?: string[];
  end?: boolean;
}

export interface NavGroup {
  label: string;
  items: NavItem[];
}

export const navigation: NavGroup[] = [
  {
    label: 'Operations',
    items: [
      { to: '/', label: 'Dashboard', icon: LayoutDashboard, end: true, keywords: ['overview', 'kpi'] },
      {
        to: '/live-map',
        label: 'Live map',
        icon: MapPinned,
        roles: ['FLEET_MANAGER', 'DISPATCHER', 'DRIVER', 'ANALYST'],
        keywords: ['tracking', 'gps', 'telemetry']
      },
      {
        to: '/fleet',
        label: 'Fleet',
        icon: Truck,
        roles: ['FLEET_MANAGER', 'DISPATCHER', 'ANALYST', 'AUDITOR', 'TENANT_ADMIN', 'PLATFORM_ADMIN'],
        keywords: ['vehicles', 'maintenance', 'documents']
      },
      {
        to: '/drivers',
        label: 'Drivers',
        icon: Users,
        roles: ['FLEET_MANAGER', 'DISPATCHER', 'ANALYST', 'AUDITOR', 'TENANT_ADMIN', 'PLATFORM_ADMIN'],
        keywords: ['people', 'licenses']
      },
      {
        to: '/shipments',
        label: 'Shipments',
        icon: Package,
        roles: ['FLEET_MANAGER', 'DISPATCHER', 'DRIVER', 'ANALYST', 'AUDITOR', 'TENANT_ADMIN', 'PLATFORM_ADMIN'],
        keywords: ['orders', 'delivery', 'track']
      },
      {
        to: '/routes',
        label: 'Routes',
        icon: RouteIcon,
        roles: ['FLEET_MANAGER', 'DISPATCHER', 'DRIVER', 'ANALYST', 'AUDITOR', 'TENANT_ADMIN', 'PLATFORM_ADMIN'],
        keywords: ['optimize', 'planning']
      },
      {
        to: '/warehouses',
        label: 'Warehouses',
        icon: Warehouse,
        roles: ['WAREHOUSE_MANAGER', 'FLEET_MANAGER', 'DISPATCHER', 'ANALYST', 'AUDITOR', 'TENANT_ADMIN', 'PLATFORM_ADMIN'],
        keywords: ['inventory', 'facilities']
      }
    ]
  },
  {
    label: 'Intelligence',
    items: [
      {
        to: '/analytics',
        label: 'Analytics',
        icon: BarChart3,
        roles: ['FLEET_MANAGER', 'FINANCE_MANAGER', 'DISPATCHER', 'ANALYST', 'AUDITOR', 'TENANT_ADMIN', 'PLATFORM_ADMIN'],
        keywords: ['performance', 'reports']
      },
      {
        to: '/finance',
        label: 'Finance',
        icon: Wallet,
        roles: ['FINANCE_MANAGER', 'ANALYST', 'AUDITOR', 'TENANT_ADMIN', 'PLATFORM_ADMIN'],
        keywords: ['invoices', 'costs', 'revenue']
      }
    ]
  },
  {
    label: 'System',
    items: [
      { to: '/notifications', label: 'Notifications', icon: Bell, keywords: ['alerts', 'inbox'] },
      {
        to: '/audit',
        label: 'Audit log',
        icon: ScrollText,
        roles: ['AUDITOR', 'TENANT_ADMIN', 'PLATFORM_ADMIN'],
        keywords: ['governance', 'events']
      },
      {
        to: '/users',
        label: 'Users',
        icon: ShieldCheck,
        roles: ['TENANT_ADMIN', 'PLATFORM_ADMIN'],
        keywords: ['accounts', 'roles', 'access']
      }
    ]
  }
];
