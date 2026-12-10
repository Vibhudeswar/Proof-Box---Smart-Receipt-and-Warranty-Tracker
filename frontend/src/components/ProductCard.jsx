import { Link } from 'react-router-dom';
import { Calendar, FileText, Wrench, ArrowRight } from 'lucide-react';
import WarrantyBadge from './WarrantyBadge';
import { formatCurrency, formatDate } from '../utils/formatters';

export default function ProductCard({ product }) {
  return (
    <div className="group flex flex-col justify-between rounded-2xl border border-slate-200 bg-white p-5 shadow-sm transition-all hover:border-brand-300 hover:shadow-md">
      <div>
        <div className="flex items-start justify-between gap-3">
          <div className="min-w-0">
            <span className="inline-block rounded-md bg-slate-100 px-2 py-0.5 text-[11px] font-semibold uppercase tracking-wide text-slate-600">
              {product.category}
            </span>
            <h3 className="mt-2 truncate text-base font-semibold text-slate-900 group-hover:text-brand-700">
              {product.productName}
            </h3>
            <p className="text-sm text-slate-500">{product.brand}</p>
          </div>
          <WarrantyBadge status={product.warrantyStatus} daysRemaining={product.daysRemaining} />
        </div>

        <div className="mt-4 grid grid-cols-2 gap-3 rounded-xl bg-slate-50 p-3 text-xs">
          <div>
            <p className="text-slate-500">Purchased</p>
            <p className="mt-0.5 font-medium text-slate-800">{formatDate(product.purchaseDate)}</p>
          </div>
          <div>
            <p className="text-slate-500">Expires</p>
            <p className="mt-0.5 font-medium text-slate-800">{formatDate(product.expiryDate)}</p>
          </div>
          <div>
            <p className="text-slate-500">Warranty</p>
            <p className="mt-0.5 font-medium text-slate-800">{product.warrantyMonths} months</p>
          </div>
          <div>
            <p className="text-slate-500">Price</p>
            <p className="mt-0.5 font-medium text-slate-800">{formatCurrency(product.purchasePrice)}</p>
          </div>
        </div>
      </div>

      <div className="mt-4 flex items-center justify-between border-t border-slate-100 pt-3 text-xs text-slate-500">
        <div className="flex items-center gap-3">
          <span className="inline-flex items-center gap-1" title="Stored receipts">
            <FileText className="h-3.5 w-3.5 text-slate-400" />
            {product.receiptCount ?? 0}
          </span>
          <span className="inline-flex items-center gap-1" title="Service records">
            <Wrench className="h-3.5 w-3.5 text-slate-400" />
            {product.serviceCount ?? 0}
          </span>
          <span className="inline-flex items-center gap-1">
            <Calendar className="h-3.5 w-3.5 text-slate-400" />
            {product.daysRemaining >= 0 ? `${product.daysRemaining}d left` : 'Expired'}
          </span>
        </div>

        <Link
          to={`/products/${product.id}`}
          className="inline-flex items-center gap-1 font-semibold text-brand-600 hover:text-brand-700"
        >
          Details
          <ArrowRight className="h-3.5 w-3.5 transition-transform group-hover:translate-x-0.5" />
        </Link>
      </div>
    </div>
  );
}
