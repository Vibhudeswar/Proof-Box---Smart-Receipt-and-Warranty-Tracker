import { useEffect, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import {
  ArrowLeft,
  Download,
  Edit3,
  Eye,
  FileText,
  Plus,
  Trash2,
  Upload,
  Wrench,
} from 'lucide-react';
import { productService } from '../services/productService';
import { receiptService } from '../services/receiptService';
import { serviceHistoryService } from '../services/serviceHistoryService';
import { extractErrorMessage } from '../services/api';
import WarrantyBadge from '../components/WarrantyBadge';
import ReceiptPreviewModal from '../components/ReceiptPreviewModal';
import { formatCurrency, formatDate, formatFileSize } from '../utils/formatters';

export default function ProductDetails() {
  const { id } = useParams();
  const navigate = useNavigate();

  const [detail, setDetail] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [actionError, setActionError] = useState('');

  const [uploading, setUploading] = useState(false);
  const [previewState, setPreviewState] = useState({ receipt: null, url: null });

  const [serviceForm, setServiceForm] = useState({
    serviceDate: new Date().toISOString().slice(0, 10),
    description: '',
    serviceCost: '',
  });
  const [savingService, setSavingService] = useState(false);

  const loadDetail = async () => {
    setLoading(true);
    setError('');
    try {
      const data = await productService.getProductDetail(id);
      setDetail(data);
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to load product details'));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadDetail();
  }, [id]);

  useEffect(() => {
    return () => {
      if (previewState.url) URL.revokeObjectURL(previewState.url);
    };
  }, [previewState.url]);

  const handleDeleteProduct = async () => {
    if (!window.confirm('Delete this product along with its receipts and repair history?')) {
      return;
    }
    try {
      await productService.deleteProduct(id);
      navigate('/products', { replace: true });
    } catch (err) {
      setActionError(extractErrorMessage(err, 'Could not delete product'));
    }
  };

  const handleReceiptUpload = async (e) => {
    const file = e.target.files?.[0];
    e.target.value = '';
    if (!file) return;

    const type = (file.type || '').toLowerCase().split(';')[0].trim();
    const name = (file.name || '').toLowerCase();
    const allowed = new Set([
      'application/pdf',
      'application/x-pdf',
      'image/jpeg',
      'image/jpg',
      'image/pjpeg',
      'image/png',
      'image/x-png',
      'image/webp',
    ]);
    if (!allowed.has(type) && !/\.(pdf|jpe?g|jfif|png|webp)$/.test(name)) {
      setActionError('Unsupported file format. Please upload a PDF, JPG, JPEG, PNG, or WEBP receipt.');
      return;
    }
    if (file.size > 10 * 1024 * 1024) {
      setActionError('Receipt file exceeds the 10 MB size limit.');
      return;
    }

    setActionError('');
    setUploading(true);
    try {
      await receiptService.uploadReceipt(id, file);
      await loadDetail();
    } catch (err) {
      setActionError(extractErrorMessage(err, 'Receipt upload failed'));
    } finally {
      setUploading(false);
    }
  };

  const handleViewReceipt = async (receipt) => {
    setActionError('');
    try {
      const rawBlob = await receiptService.fetchReceiptBlob(receipt.id, false);
      const typedBlob =
        rawBlob.type && rawBlob.type !== 'application/octet-stream'
          ? rawBlob
          : new Blob([rawBlob], { type: receipt.contentType || 'application/octet-stream' });
      const url = URL.createObjectURL(typedBlob);
      if (previewState.url) URL.revokeObjectURL(previewState.url);
      setPreviewState({ receipt, url });
    } catch (err) {
      setActionError(extractErrorMessage(err, 'Unable to open receipt'));
    }
  };

  const handleDownloadReceipt = async (receipt) => {
    setActionError('');
    try {
      const blob = await receiptService.fetchReceiptBlob(receipt.id, true);
      const url = URL.createObjectURL(blob);
      const a = document.createElement('a');
      a.href = url;
      a.download = receipt.fileName;
      document.body.appendChild(a);
      a.click();
      a.remove();
      URL.revokeObjectURL(url);
    } catch (err) {
      setActionError(extractErrorMessage(err, 'Unable to download receipt'));
    }
  };

  const handleDeleteReceipt = async (receiptId) => {
    if (!window.confirm('Delete this receipt?')) return;
    setActionError('');
    try {
      await receiptService.deleteReceipt(receiptId);
      await loadDetail();
    } catch (err) {
      setActionError(extractErrorMessage(err, 'Failed to delete receipt'));
    }
  };

  const handleAddService = async (e) => {
    e.preventDefault();
    setActionError('');
    setSavingService(true);
    try {
      await serviceHistoryService.create(id, {
        serviceDate: serviceForm.serviceDate,
        description: serviceForm.description.trim(),
        serviceCost: Number(serviceForm.serviceCost || 0),
      });
      setServiceForm({
        serviceDate: new Date().toISOString().slice(0, 10),
        description: '',
        serviceCost: '',
      });
      await loadDetail();
    } catch (err) {
      setActionError(extractErrorMessage(err, 'Failed to save repair record'));
    } finally {
      setSavingService(false);
    }
  };

  const handleDeleteService = async (recordId) => {
    if (!window.confirm('Delete this repair record?')) return;
    setActionError('');
    try {
      await serviceHistoryService.remove(recordId);
      await loadDetail();
    } catch (err) {
      setActionError(extractErrorMessage(err, 'Failed to delete repair record'));
    }
  };

  const closePreview = () => {
    if (previewState.url) URL.revokeObjectURL(previewState.url);
    setPreviewState({ receipt: null, url: null });
  };

  if (loading) {
    return (
      <div className="flex h-64 items-center justify-center">
        <div className="h-8 w-8 animate-spin rounded-full border-4 border-brand-600 border-t-transparent" />
      </div>
    );
  }

  if (error || !detail) {
    return (
      <div className="space-y-4">
        <Link to="/products" className="inline-flex items-center gap-2 text-sm font-semibold text-brand-600">
          <ArrowLeft className="h-4 w-4" /> Back to products
        </Link>
        <div className="rounded-2xl border border-rose-200 bg-rose-50 p-6 text-sm text-rose-700">
          {error || 'Product not found'}
        </div>
      </div>
    );
  }

  const { product, receipts, serviceHistory, totalServiceCost } = detail;

  return (
    <div className="space-y-6">
      <div className="flex flex-col gap-4 sm:flex-row sm:items-center sm:justify-between">
        <div className="flex items-center gap-3">
          <Link
            to="/products"
            className="rounded-xl border border-slate-200 bg-white p-2 text-slate-600 hover:bg-slate-50"
          >
            <ArrowLeft className="h-4 w-4" />
          </Link>
          <div>
            <div className="flex flex-wrap items-center gap-2.5">
              <h1 className="text-2xl font-bold tracking-tight text-slate-900">
                {product.productName}
              </h1>
              <WarrantyBadge
                status={product.warrantyStatus}
                daysRemaining={product.daysRemaining}
                showDays
              />
            </div>
            <p className="text-sm text-slate-500">
              {product.brand} · {product.category}
            </p>
          </div>
        </div>

        <div className="flex items-center gap-2.5">
          <Link
            to={`/products/${product.id}/edit`}
            className="inline-flex items-center gap-1.5 rounded-xl border border-slate-200 bg-white px-3.5 py-2 text-xs font-semibold text-slate-700 hover:bg-slate-50"
          >
            <Edit3 className="h-3.5 w-3.5" />
            Edit
          </Link>
          <button
            type="button"
            onClick={handleDeleteProduct}
            className="inline-flex items-center gap-1.5 rounded-xl border border-rose-200 bg-rose-50 px-3.5 py-2 text-xs font-semibold text-rose-700 hover:bg-rose-100"
          >
            <Trash2 className="h-3.5 w-3.5" />
            Delete
          </button>
        </div>
      </div>

      {actionError && (
        <div className="rounded-xl border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-700">
          {actionError}
        </div>
      )}

      {/* Product Summary Grid */}
      <div className="grid grid-cols-2 gap-4 rounded-2xl border border-slate-200 bg-white p-5 shadow-sm sm:grid-cols-3 lg:grid-cols-5">
        <div>
          <p className="text-xs font-semibold uppercase tracking-wide text-slate-500">Purchase Date</p>
          <p className="mt-1 text-sm font-semibold text-slate-900">{formatDate(product.purchaseDate)}</p>
        </div>
        <div>
          <p className="text-xs font-semibold uppercase tracking-wide text-slate-500">Warranty Duration</p>
          <p className="mt-1 text-sm font-semibold text-slate-900">{product.warrantyMonths} Months</p>
        </div>
        <div>
          <p className="text-xs font-semibold uppercase tracking-wide text-slate-500">Expiry Date</p>
          <p className="mt-1 text-sm font-semibold text-slate-900">{formatDate(product.expiryDate)}</p>
        </div>
        <div>
          <p className="text-xs font-semibold uppercase tracking-wide text-slate-500">Purchase Price</p>
          <p className="mt-1 text-sm font-semibold text-slate-900">{formatCurrency(product.purchasePrice)}</p>
        </div>
        <div>
          <p className="text-xs font-semibold uppercase tracking-wide text-slate-500">Total Service Cost</p>
          <p className="mt-1 text-sm font-semibold text-slate-900">{formatCurrency(totalServiceCost)}</p>
        </div>
      </div>

      <div className="grid grid-cols-1 gap-6 lg:grid-cols-2">
        {/* Digital Receipts Section */}
        <section className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
          <div className="flex items-center justify-between border-b border-slate-100 pb-3">
            <div>
              <h2 className="text-base font-semibold text-slate-900">Digital Receipts</h2>
              <p className="text-xs text-slate-500">PDF, JPG, JPEG, PNG, or WEBP files up to 10 MB</p>
            </div>
            <label className="inline-flex cursor-pointer items-center gap-1.5 rounded-xl bg-brand-600 px-3.5 py-2 text-xs font-semibold text-white hover:bg-brand-700">
              <Upload className="h-3.5 w-3.5" />
              {uploading ? 'Uploading...' : 'Upload Receipt'}
              <input
                type="file"
                disabled={uploading}
                accept=".pdf,.jpg,.jpeg,.png,.webp,application/pdf,image/jpeg,image/png,image/webp"
                className="hidden"
                onChange={handleReceiptUpload}
              />
            </label>
          </div>

          <div className="mt-4 space-y-2.5">
            {receipts.length === 0 ? (
              <div className="rounded-xl border border-dashed border-slate-200 py-8 text-center">
                <FileText className="mx-auto h-8 w-8 text-slate-300" />
                <p className="mt-2 text-xs text-slate-500">
                  No receipts uploaded for this product yet.
                </p>
              </div>
            ) : (
              receipts.map((receipt) => (
                <div
                  key={receipt.id}
                  className="flex items-center justify-between gap-3 rounded-xl border border-slate-200 bg-slate-50/70 p-3"
                >
                  <div className="flex items-center gap-3 min-w-0">
                    <div className="rounded-lg bg-white p-2 border border-slate-200 text-brand-600">
                      <FileText className="h-4 w-4" />
                    </div>
                    <div className="min-w-0">
                      <p className="truncate text-sm font-medium text-slate-900">{receipt.fileName}</p>
                      <p className="text-[11px] text-slate-500">
                        {formatFileSize(receipt.fileSize)} · Uploaded {formatDate(receipt.uploadedAt)}
                      </p>
                    </div>
                  </div>
                  <div className="flex items-center gap-1.5 shrink-0">
                    <button
                      type="button"
                      onClick={() => handleViewReceipt(receipt)}
                      className="rounded-lg border border-slate-200 bg-white p-1.5 text-slate-600 hover:text-brand-700"
                      title="View receipt"
                    >
                      <Eye className="h-4 w-4" />
                    </button>
                    <button
                      type="button"
                      onClick={() => handleDownloadReceipt(receipt)}
                      className="rounded-lg border border-slate-200 bg-white p-1.5 text-slate-600 hover:text-brand-700"
                      title="Download receipt"
                    >
                      <Download className="h-4 w-4" />
                    </button>
                    <button
                      type="button"
                      onClick={() => handleDeleteReceipt(receipt.id)}
                      className="rounded-lg border border-slate-200 bg-white p-1.5 text-slate-600 hover:text-rose-600"
                      title="Delete receipt"
                    >
                      <Trash2 className="h-4 w-4" />
                    </button>
                  </div>
                </div>
              ))
            )}
          </div>
        </section>

        {/* Service & Repair History Section */}
        <section className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
          <div className="flex items-center gap-2 border-b border-slate-100 pb-3">
            <Wrench className="h-4 w-4 text-slate-600" />
            <div>
              <h2 className="text-base font-semibold text-slate-900">Service &amp; Repair History</h2>
              <p className="text-xs text-slate-500">Log maintenance visits and repair expenses</p>
            </div>
          </div>

          <form onSubmit={handleAddService} className="mt-4 space-y-3 rounded-xl bg-slate-50 p-4 border border-slate-200/70">
            <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
              <div>
                <label className="block text-[11px] font-semibold uppercase tracking-wide text-slate-600">
                  Service Date *
                </label>
                <input
                  type="date"
                  required
                  value={serviceForm.serviceDate}
                  onChange={(e) => setServiceForm({ ...serviceForm, serviceDate: e.target.value })}
                  className="mt-1 w-full rounded-lg border border-slate-200 bg-white px-3 py-2 text-xs text-slate-900 focus:border-brand-500 focus:outline-none"
                />
              </div>
              <div>
                <label className="block text-[11px] font-semibold uppercase tracking-wide text-slate-600">
                  Service Cost (INR) *
                </label>
                <input
                  type="number"
                  required
                  min={0}
                  step="0.01"
                  placeholder="0.00"
                  value={serviceForm.serviceCost}
                  onChange={(e) => setServiceForm({ ...serviceForm, serviceCost: e.target.value })}
                  className="mt-1 w-full rounded-lg border border-slate-200 bg-white px-3 py-2 text-xs text-slate-900 focus:border-brand-500 focus:outline-none"
                />
              </div>
            </div>
            <div>
              <label className="block text-[11px] font-semibold uppercase tracking-wide text-slate-600">
                Repair Description *
              </label>
              <textarea
                rows={2}
                required
                placeholder="Describe the repair, replaced parts, or service center notes..."
                value={serviceForm.description}
                onChange={(e) => setServiceForm({ ...serviceForm, description: e.target.value })}
                className="mt-1 w-full rounded-lg border border-slate-200 bg-white px-3 py-2 text-xs text-slate-900 focus:border-brand-500 focus:outline-none"
              />
            </div>
            <button
              type="submit"
              disabled={savingService}
              className="inline-flex items-center gap-1.5 rounded-lg bg-slate-900 px-3.5 py-2 text-xs font-semibold text-white hover:bg-slate-800 disabled:opacity-60"
            >
              <Plus className="h-3.5 w-3.5" />
              {savingService ? 'Saving...' : 'Add Repair Record'}
            </button>
          </form>

          <div className="mt-4 space-y-2.5">
            {serviceHistory.length === 0 ? (
              <p className="py-6 text-center text-xs text-slate-500">
                No repair records recorded for this product.
              </p>
            ) : (
              serviceHistory.map((item) => (
                <div
                  key={item.id}
                  className="flex items-start justify-between gap-3 rounded-xl border border-slate-200 p-3.5"
                >
                  <div className="min-w-0">
                    <div className="flex flex-wrap items-center gap-2">
                      <span className="text-xs font-semibold text-slate-900">
                        {formatDate(item.serviceDate)}
                      </span>
                      <span className="rounded-md bg-slate-100 px-2 py-0.5 text-xs font-semibold text-slate-700">
                        {formatCurrency(item.serviceCost)}
                      </span>
                    </div>
                    <p className="mt-1 text-xs leading-relaxed text-slate-600">{item.description}</p>
                  </div>
                  <button
                    type="button"
                    onClick={() => handleDeleteService(item.id)}
                    className="rounded-lg p-1.5 text-slate-400 hover:bg-rose-50 hover:text-rose-600"
                    title="Delete record"
                  >
                    <Trash2 className="h-4 w-4" />
                  </button>
                </div>
              ))
            )}
          </div>
        </section>
      </div>

      <ReceiptPreviewModal
        receipt={previewState.receipt}
        previewUrl={previewState.url}
        onClose={closePreview}
        onDownload={handleDownloadReceipt}
      />
    </div>
  );
}
