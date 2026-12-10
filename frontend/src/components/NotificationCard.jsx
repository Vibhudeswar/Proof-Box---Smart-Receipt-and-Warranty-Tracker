import { Link } from 'react-router-dom';
import { Bell, Check } from 'lucide-react';
import { formatDate } from '../utils/formatters';

export default function NotificationCard({ notification, onMarkRead }) {
  const tierStyles = {
    7: 'border-l-rose-500 bg-rose-50/40',
    15: 'border-l-amber-500 bg-amber-50/40',
    30: 'border-l-brand-500 bg-brand-50/30',
  };

  const badgeStyles = {
    7: 'bg-rose-100 text-rose-700',
    15: 'bg-amber-100 text-amber-700',
    30: 'bg-brand-100 text-brand-700',
  };

  return (
    <div
      className={`rounded-xl border border-slate-200 border-l-4 p-3.5 transition ${
        tierStyles[notification.reminderDays] || 'border-l-slate-400 bg-white'
      } ${notification.read ? 'opacity-75' : 'shadow-sm'}`}
    >
      <div className="flex items-start justify-between gap-3">
        <div className="flex items-start gap-2.5 min-w-0">
          <div className="mt-0.5 rounded-lg bg-white p-1.5 shadow-sm border border-slate-100">
            <Bell className="h-4 w-4 text-slate-700" />
          </div>
          <div className="min-w-0">
            <div className="flex flex-wrap items-center gap-2">
              <Link
                to={`/products/${notification.productId}`}
                className="text-sm font-semibold text-slate-900 hover:text-brand-700 truncate"
              >
                {notification.productName}
              </Link>
              <span
                className={`rounded-full px-2 py-0.5 text-[11px] font-semibold ${
                  badgeStyles[notification.reminderDays] || 'bg-slate-100 text-slate-700'
                }`}
              >
                {notification.reminderDays}-Day Reminder
              </span>
              {!notification.read && (
                <span className="h-2 w-2 rounded-full bg-brand-600" title="Unread" />
              )}
            </div>
            <p className="mt-1 text-xs text-slate-600">{notification.message}</p>
            <p className="mt-1 text-[11px] text-slate-400">
              Warranty ends: {formatDate(notification.expiryDate)}
            </p>
          </div>
        </div>

        {!notification.read && onMarkRead && (
          <button
            type="button"
            onClick={() => onMarkRead(notification.id)}
            className="shrink-0 inline-flex items-center gap-1 rounded-lg border border-slate-200 bg-white px-2 py-1 text-xs font-medium text-slate-600 hover:bg-slate-50 hover:text-slate-900"
            title="Mark as read"
          >
            <Check className="h-3.5 w-3.5" />
            <span className="hidden sm:inline">Mark read</span>
          </button>
        )}
      </div>
    </div>
  );
}
