import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  Package,
  ShieldCheck,
  AlertTriangle,
  XCircle,
  Plus,
  Wrench,
  Bell,
  ArrowRight,
} from 'lucide-react';
import { dashboardService } from '../services/dashboardService';
import { notificationService } from '../services/notificationService';
import { extractErrorMessage } from '../services/api';
import WarrantyBadge from '../components/WarrantyBadge';
import NotificationCard from '../components/NotificationCard';
import { formatCurrency, formatDate } from '../utils/formatters';

export default function Dashboard() {
  const [data, setData] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const loadDashboard = async () => {
    setLoading(true);
    setError('');
    try {
      const summary = await dashboardService.getSummary();
      setData(summary);
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to load dashboard'));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadDashboard();
  }, []);

  const handleMarkNotificationRead = async (id) => {
    try {
      await notificationService.markAsRead(id);
      setData((prev) =>
        prev
          ? {
              ...prev,
              unreadNotifications: Math.max(0, prev.unreadNotifications - 1),
              upcomingReminders: prev.upcomingReminders.map((n) =>
                n.id === id ? { ...n, read: true } : n
              ),
            }
          : prev
      );
    } catch {
      // Non-blocking
    }
  };

  if (loading) {
    return (
      <div className="flex h-64 items-center justify-center">
        <div className="h-8 w-8 animate-spin rounded-full border-4 border-brand-600 border-t-transparent" />
      </div>
    );
  }

  if (error) {
    return (
      <div className="rounded-2xl border border-rose-200 bg-rose-50 p-6 text-sm text-rose-700">
        {error}
      </div>
    );
  }

  const statCards = [
    {
      label: 'Total Products',
      value: data.totalProducts,
      icon: Package,
      accent: 'bg-slate-900 text-white',
      sub: `Value: ${formatCurrency(data.totalPurchaseValue)}`,
    },
    {
      label: 'Active Warranties',
      value: data.activeWarranties,
      icon: ShieldCheck,
      accent: 'bg-emerald-600 text-white',
      sub: 'More than 30 days left',
    },
    {
      label: 'Expiring Soon',
      value: data.expiringSoonWarranties,
      icon: AlertTriangle,
      accent: 'bg-amber-500 text-white',
      sub: 'Within 30 days',
    },
    {
      label: 'Expired Warranties',
      value: data.expiredWarranties,
      icon: XCircle,
      accent: 'bg-rose-600 text-white',
      sub: `Repair spend: ${formatCurrency(data.totalServiceCost)}`,
    },
  ];

  return (
    <div className="space-y-6">
      <div className="flex flex-col gap-4 sm:flex-row sm:items-center sm:justify-between">
        <div>
          <h1 className="text-2xl font-bold tracking-tight text-slate-900">Dashboard</h1>
          <p className="text-sm text-slate-500">
            Overview of registered products, active warranties, reminders, and repairs.
          </p>
        </div>
        <Link
          to="/products/add"
          className="inline-flex items-center justify-center gap-2 rounded-xl bg-brand-600 px-4 py-2.5 text-sm font-semibold text-white shadow-sm hover:bg-brand-700"
        >
          <Plus className="h-4 w-4" />
          Upload Receipt &amp; Add Product
        </Link>
      </div>

      {/* KPI Summary Cards */}
      <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 xl:grid-cols-4">
        {statCards.map(({ label, value, icon: Icon, accent, sub }) => (
          <div
            key={label}
            className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm"
          >
            <div className="flex items-center justify-between">
              <div>
                <p className="text-xs font-semibold uppercase tracking-wide text-slate-500">
                  {label}
                </p>
                <p className="mt-2 text-3xl font-bold text-slate-900">{value}</p>
              </div>
              <div className={`flex h-11 w-11 items-center justify-center rounded-xl ${accent}`}>
                <Icon className="h-5 w-5" />
              </div>
            </div>
            <p className="mt-3 text-xs text-slate-500">{sub}</p>
          </div>
        ))}
      </div>

      <div className="grid grid-cols-1 gap-6 lg:grid-cols-3">
        {/* Recently Added Products */}
        <section className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm lg:col-span-2">
          <div className="flex items-center justify-between border-b border-slate-100 pb-3">
            <div>
              <h2 className="text-base font-semibold text-slate-900">Recently Added Products</h2>
              <p className="text-xs text-slate-500">Your latest registered purchases</p>
            </div>
            <Link
              to="/products"
              className="inline-flex items-center gap-1 text-xs font-semibold text-brand-600 hover:text-brand-700"
            >
              View all <ArrowRight className="h-3.5 w-3.5" />
            </Link>
          </div>

          {data.recentlyAddedProducts.length === 0 ? (
            <div className="py-10 text-center">
              <p className="text-sm text-slate-500">No products registered yet.</p>
              <Link
                to="/products/add"
                className="mt-3 inline-flex items-center gap-1.5 rounded-lg bg-brand-50 px-3 py-1.5 text-xs font-semibold text-brand-700 hover:bg-brand-100"
              >
                <Plus className="h-3.5 w-3.5" /> Register your first product
              </Link>
            </div>
          ) : (
            <div className="mt-3 divide-y divide-slate-100">
              {data.recentlyAddedProducts.map((product) => (
                <Link
                  key={product.id}
                  to={`/products/${product.id}`}
                  className="flex flex-col gap-2 py-3 transition hover:bg-slate-50/70 sm:flex-row sm:items-center sm:justify-between px-2 rounded-xl"
                >
                  <div className="min-w-0">
                    <p className="truncate text-sm font-semibold text-slate-900">
                      {product.productName}
                    </p>
                    <p className="text-xs text-slate-500">
                      {product.brand} · {product.category} · Purchased {formatDate(product.purchaseDate)}
                    </p>
                  </div>
                  <div className="flex items-center gap-3">
                    <span className="text-xs font-medium text-slate-600">
                      Exp: {formatDate(product.expiryDate)}
                    </span>
                    <WarrantyBadge status={product.warrantyStatus} />
                  </div>
                </Link>
              ))}
            </div>
          )}
        </section>

        {/* Upcoming Expiry Reminders */}
        <section className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
          <div className="flex items-center justify-between border-b border-slate-100 pb-3">
            <div className="flex items-center gap-2">
              <Bell className="h-4 w-4 text-amber-600" />
              <h2 className="text-base font-semibold text-slate-900">Expiry Reminders</h2>
            </div>
            {data.unreadNotifications > 0 && (
              <span className="rounded-full bg-rose-100 px-2 py-0.5 text-xs font-semibold text-rose-700">
                {data.unreadNotifications} unread
              </span>
            )}
          </div>

          <div className="mt-3 space-y-2.5">
            {data.upcomingReminders.length === 0 ? (
              <p className="py-8 text-center text-xs text-slate-500">
                All clear! No warranties expiring within the next 30 days.
              </p>
            ) : (
              data.upcomingReminders.map((reminder) => (
                <NotificationCard
                  key={reminder.id}
                  notification={reminder}
                  onMarkRead={handleMarkNotificationRead}
                />
              ))
            )}
          </div>
        </section>
      </div>

      {/* Recent Service History */}
      <section className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
        <div className="flex items-center justify-between border-b border-slate-100 pb-3">
          <div className="flex items-center gap-2">
            <Wrench className="h-4 w-4 text-slate-600" />
            <div>
              <h2 className="text-base font-semibold text-slate-900">Recent Service History</h2>
              <p className="text-xs text-slate-500">Latest maintenance and repair logs</p>
            </div>
          </div>
          <Link
            to="/service-history"
            className="inline-flex items-center gap-1 text-xs font-semibold text-brand-600 hover:text-brand-700"
          >
            All repairs <ArrowRight className="h-3.5 w-3.5" />
          </Link>
        </div>

        {data.recentServiceHistory.length === 0 ? (
          <p className="py-8 text-center text-xs text-slate-500">
            No repair or service records logged yet.
          </p>
        ) : (
          <div className="mt-3 overflow-x-auto">
            <table className="w-full text-left text-sm">
              <thead>
                <tr className="border-b border-slate-100 text-xs uppercase text-slate-500">
                  <th className="py-2.5 pr-4 font-semibold">Product</th>
                  <th className="py-2.5 pr-4 font-semibold">Service Date</th>
                  <th className="py-2.5 pr-4 font-semibold">Description</th>
                  <th className="py-2.5 text-right font-semibold">Expense</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {data.recentServiceHistory.map((item) => (
                  <tr key={item.id} className="hover:bg-slate-50/60">
                    <td className="py-3 pr-4 font-medium text-slate-900">
                      <Link to={`/products/${item.productId}`} className="hover:text-brand-700">
                        {item.productName}
                      </Link>
                    </td>
                    <td className="py-3 pr-4 text-xs text-slate-600">
                      {formatDate(item.serviceDate)}
                    </td>
                    <td className="py-3 pr-4 text-xs text-slate-600 max-w-md truncate">
                      {item.description}
                    </td>
                    <td className="py-3 text-right font-semibold text-slate-900">
                      <span className="inline-flex items-center gap-0.5">
                        {formatCurrency(item.serviceCost)}
                      </span>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </section>
    </div>
  );
}
