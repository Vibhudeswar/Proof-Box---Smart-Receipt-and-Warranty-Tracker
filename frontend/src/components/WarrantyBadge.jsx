import { CheckCircle2, AlertTriangle, XCircle } from 'lucide-react';

const STATUS_STYLES = {
  ACTIVE: {
    label: 'Active',
    classes: 'bg-emerald-50 text-emerald-700 border-emerald-200',
    Icon: CheckCircle2,
  },
  EXPIRING_SOON: {
    label: 'Expiring Soon',
    classes: 'bg-amber-50 text-amber-700 border-amber-200',
    Icon: AlertTriangle,
  },
  EXPIRED: {
    label: 'Expired',
    classes: 'bg-rose-50 text-rose-700 border-rose-200',
    Icon: XCircle,
  },
};

export default function WarrantyBadge({ status, daysRemaining, showDays = false }) {
  const config = STATUS_STYLES[status] || STATUS_STYLES.ACTIVE;
  const { Icon } = config;

  let text = config.label;
  if (showDays && daysRemaining !== undefined && daysRemaining !== null) {
    if (status === 'EXPIRED') {
      text = `Expired (${Math.abs(daysRemaining)}d ago)`;
    } else if (daysRemaining === 0) {
      text = 'Expires today';
    } else {
      text = `${config.label} · ${daysRemaining}d left`;
    }
  }

  return (
    <span className={`inline-flex items-center gap-1.5 rounded-full border px-2.5 py-0.5 text-xs font-medium ${config.classes}`}>
      <Icon className="h-3.5 w-3.5 shrink-0" />
      <span>{text}</span>
    </span>
  );
}
