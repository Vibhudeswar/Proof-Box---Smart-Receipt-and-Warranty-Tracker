import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Plus, Trash2, Wrench } from 'lucide-react';
import { serviceHistoryService } from '../services/serviceHistoryService';
import { productService } from '../services/productService';
import { extractErrorMessage } from '../services/api';
import { formatCurrency, formatDate } from '../utils/formatters';

export default function ServiceHistory() {
  const [records, setRecords] = useState([]);
  const [products, setProducts] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [form, setForm] = useState({
    productId: '',
    serviceDate: new Date().toISOString().slice(0, 10),
    description: '',
    serviceCost: '',
  });
  const [submitting, setSubmitting] = useState(false);

  const loadData = async () => {
    setLoading(true);
    setError('');
    try {
      const [historyList, productList] = await Promise.all([
        serviceHistoryService.getAll(),
        productService.getProducts(),
      ]);
      setRecords(historyList);
      setProducts(productList);
      if (productList.length > 0) {
        setForm((prev) => ({ ...prev, productId: prev.productId || String(productList[0].id) }));
      }
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to load service history'));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadData();
  }, []);

  const handleCreate = async (e) => {
    e.preventDefault();
    if (!form.productId) return;
    setError('');
    setSubmitting(true);
    try {
      await serviceHistoryService.create(form.productId, {
        serviceDate: form.serviceDate,
        description: form.description.trim(),
        serviceCost: Number(form.serviceCost || 0),
      });
      setForm((prev) => ({ ...prev, description: '', serviceCost: '' }));
      await loadData();
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to log service record'));
    } finally {
      setSubmitting(false);
    }
  };

  const handleDelete = async (id) => {
    if (!window.confirm('Delete this repair record?')) return;
    try {
      await serviceHistoryService.remove(id);
      setRecords((prev) => prev.filter((r) => r.id !== id));
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to delete record'));
    }
  };

  const totalExpense = records.reduce((acc, r) => acc + Number(r.serviceCost || 0), 0);

  return (
    <div className="space-y-6">
      <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
        <div>
          <h1 className="text-2xl font-bold tracking-tight text-slate-900">Service History</h1>
          <p className="text-sm text-slate-500">
            Track repair logs and maintenance expenses across all registered products.
          </p>
        </div>
        <div className="rounded-xl border border-slate-200 bg-white px-4 py-2.5 text-right shadow-sm">
          <p className="text-[11px] font-semibold uppercase tracking-wide text-slate-500">
            Total Service Spend
          </p>
          <p className="text-lg font-bold text-slate-900">{formatCurrency(totalExpense)}</p>
        </div>
      </div>

      {error && (
        <div className="rounded-xl border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-700">
          {error}
        </div>
      )}

      {/* Quick Add Service Record */}
      <form
        onSubmit={handleCreate}
        className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm space-y-4"
      >
        <div className="flex items-center gap-2">
          <Wrench className="h-4 w-4 text-brand-600" />
          <h2 className="text-base font-semibold text-slate-900">Log a New Repair / Service</h2>
        </div>

        {products.length === 0 ? (
          <p className="text-sm text-slate-500">
            Register a product first before adding repair records.{' '}
            <Link to="/products/add" className="font-semibold text-brand-600 hover:text-brand-700">
              Add a product
            </Link>
          </p>
        ) : (
          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-4">
            <div>
              <label className="block text-xs font-semibold uppercase tracking-wide text-slate-600">
                Product *
              </label>
              <select
                required
                value={form.productId}
                onChange={(e) => setForm({ ...form, productId: e.target.value })}
                className="mt-1.5 w-full rounded-xl border border-slate-200 bg-white px-3 py-2 text-sm text-slate-900 focus:border-brand-500 focus:outline-none"
              >
                {products.map((p) => (
                  <option key={p.id} value={p.id}>
                    {p.productName} ({p.brand})
                  </option>
                ))}
              </select>
            </div>

            <div>
              <label className="block text-xs font-semibold uppercase tracking-wide text-slate-600">
                Service Date *
              </label>
              <input
                type="date"
                required
                value={form.serviceDate}
                onChange={(e) => setForm({ ...form, serviceDate: e.target.value })}
                className="mt-1.5 w-full rounded-xl border border-slate-200 px-3 py-2 text-sm text-slate-900 focus:border-brand-500 focus:outline-none"
              />
            </div>

            <div>
              <label className="block text-xs font-semibold uppercase tracking-wide text-slate-600">
                Expense (INR) *
              </label>
              <input
                type="number"
                required
                min={0}
                step="0.01"
                placeholder="0.00"
                value={form.serviceCost}
                onChange={(e) => setForm({ ...form, serviceCost: e.target.value })}
                className="mt-1.5 w-full rounded-xl border border-slate-200 px-3 py-2 text-sm text-slate-900 focus:border-brand-500 focus:outline-none"
              />
            </div>

            <div className="flex items-end">
              <button
                type="submit"
                disabled={submitting}
                className="flex w-full items-center justify-center gap-1.5 rounded-xl bg-brand-600 px-4 py-2 text-sm font-semibold text-white hover:bg-brand-700 disabled:opacity-60"
              >
                <Plus className="h-4 w-4" />
                {submitting ? 'Saving...' : 'Add Record'}
              </button>
            </div>

            <div className="sm:col-span-2 lg:col-span-4">
              <label className="block text-xs font-semibold uppercase tracking-wide text-slate-600">
                Repair Details *
              </label>
              <input
                type="text"
                required
                placeholder="e.g., Screen replacement at authorized service center"
                value={form.description}
                onChange={(e) => setForm({ ...form, description: e.target.value })}
                className="mt-1.5 w-full rounded-xl border border-slate-200 px-3.5 py-2 text-sm text-slate-900 focus:border-brand-500 focus:outline-none"
              />
            </div>
          </div>
        )}
      </form>

      {/* Records Table */}
      <div className="rounded-2xl border border-slate-200 bg-white shadow-sm overflow-hidden">
        {loading ? (
          <div className="flex h-48 items-center justify-center">
            <div className="h-8 w-8 animate-spin rounded-full border-4 border-brand-600 border-t-transparent" />
          </div>
        ) : records.length === 0 ? (
          <div className="py-12 text-center text-sm text-slate-500">
            No service or repair history records yet.
          </div>
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full text-left text-sm">
              <thead className="bg-slate-50 border-b border-slate-200">
                <tr className="text-xs uppercase text-slate-500">
                  <th className="px-5 py-3 font-semibold">Product</th>
                  <th className="px-5 py-3 font-semibold">Date</th>
                  <th className="px-5 py-3 font-semibold">Description</th>
                  <th className="px-5 py-3 text-right font-semibold">Cost</th>
                  <th className="px-5 py-3 text-right font-semibold">Action</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {records.map((rec) => (
                  <tr key={rec.id} className="hover:bg-slate-50/60">
                    <td className="px-5 py-3.5 font-medium text-slate-900">
                      <Link to={`/products/${rec.productId}`} className="hover:text-brand-700">
                        {rec.productName}
                      </Link>
                      <p className="text-xs text-slate-400">{rec.brand}</p>
                    </td>
                    <td className="px-5 py-3.5 text-xs text-slate-600">
                      {formatDate(rec.serviceDate)}
                    </td>
                    <td className="px-5 py-3.5 text-xs text-slate-700 max-w-md">
                      {rec.description}
                    </td>
                    <td className="px-5 py-3.5 text-right font-semibold text-slate-900">
                      {formatCurrency(rec.serviceCost)}
                    </td>
                    <td className="px-5 py-3.5 text-right">
                      <button
                        type="button"
                        onClick={() => handleDelete(rec.id)}
                        className="rounded-lg p-1.5 text-slate-400 hover:bg-rose-50 hover:text-rose-600"
                        title="Delete repair record"
                      >
                        <Trash2 className="h-4 w-4" />
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </div>
  );
}
