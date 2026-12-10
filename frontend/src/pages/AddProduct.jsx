import { useEffect, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import {
  ArrowLeft,
  Calendar,
  CheckCircle2,
  ChevronDown,
  ChevronUp,
  FileText,
  Save,
  Sparkles,
  Upload,
} from 'lucide-react';
import { productService } from '../services/productService';
import { receiptService } from '../services/receiptService';
import { extractErrorMessage } from '../services/api';
import { extractTextFromReceipt } from '../utils/receiptExtractor';
import {
  PRODUCT_CATEGORIES,
  calculatePreviewExpiry,
  formatDate,
  formatFileSize,
} from '../utils/formatters';

function AutoBadge({ visible }) {
  if (!visible) return null;
  return (
    <span className="ml-2 inline-flex items-center gap-1 rounded-full bg-emerald-50 px-2 py-0.5 text-[10px] font-semibold normal-case text-emerald-700 ring-1 ring-emerald-200">
      <CheckCircle2 className="h-2.5 w-2.5" />
      Auto-filled
    </span>
  );
}

export default function AddProduct() {
  const { id } = useParams();
  const isEdit = Boolean(id);
  const navigate = useNavigate();

  const [form, setForm] = useState({
    productName: '',
    category: 'Electronics',
    brand: '',
    purchaseDate: new Date().toISOString().slice(0, 10),
    warrantyMonths: 12,
    purchasePrice: '',
  });
  const [receiptFile, setReceiptFile] = useState(null);
  const [createdProductId, setCreatedProductId] = useState(null);
  const [dragging, setDragging] = useState(false);

  const [scanning, setScanning] = useState(false);
  const [scanStatus, setScanStatus] = useState({ message: '', progress: 0 });
  const [classification, setClassification] = useState(null);
  const [showRawText, setShowRawText] = useState(false);

  const [loading, setLoading] = useState(isEdit);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState('');

  useEffect(() => {
    if (!isEdit) return;
    const load = async () => {
      try {
        const detail = await productService.getProductDetail(id);
        const p = detail.product;
        setForm({
          productName: p.productName,
          category: p.category,
          brand: p.brand,
          purchaseDate: p.purchaseDate,
          warrantyMonths: p.warrantyMonths,
          purchasePrice: String(p.purchasePrice),
        });
      } catch (err) {
        setError(extractErrorMessage(err, 'Unable to load product details'));
      } finally {
        setLoading(false);
      }
    };
    load();
  }, [id, isEdit]);

  const previewExpiry = calculatePreviewExpiry(form.purchaseDate, form.warrantyMonths);
  const detectedSet = new Set(classification?.detectedFields || []);

  const isAllowedReceiptFile = (file) => {
    const type = (file.type || '').toLowerCase().split(';')[0].trim();
    const name = (file.name || '').toLowerCase();
    const allowedTypes = new Set([
      'application/pdf',
      'application/x-pdf',
      'image/jpeg',
      'image/jpg',
      'image/pjpeg',
      'image/png',
      'image/x-png',
      'image/webp',
    ]);
    return allowedTypes.has(type) || /\.(pdf|jpe?g|jfif|png|webp)$/.test(name);
  };

  const processReceiptFile = async (file) => {
    if (!file) return;
    setError('');

    if (!isAllowedReceiptFile(file)) {
      setError('Unsupported file type. Please choose a PDF, JPG, JPEG, PNG, or WEBP receipt.');
      return;
    }
    if (file.size > 10 * 1024 * 1024) {
      setError('Receipt file exceeds the 10 MB size limit.');
      return;
    }

    setReceiptFile(file);
    setScanning(true);
    setClassification(null);
    setScanStatus({ message: 'Preparing receipt analysis...', progress: 5 });

    let extractedText = '';
    try {
      extractedText = await extractTextFromReceipt(file, (info) => {
        setScanStatus({
          message: info.message || 'Reading receipt...',
          progress: info.progress ?? 50,
        });
      });
    } catch {
      // Fall back to backend filename/PDF extraction if browser OCR hits an issue
      extractedText = '';
    }

    try {
      setScanStatus({ message: 'Classifying product, warranty, and price...', progress: 92 });
      const result = await receiptService.classifyFile(file, extractedText);
      setClassification(result);

      setForm((prev) => ({
        productName: result.productName || prev.productName,
        brand: result.brand && result.brand !== 'Generic' ? result.brand : prev.brand || result.brand || '',
        category: PRODUCT_CATEGORIES.includes(result.category) ? result.category : prev.category,
        purchaseDate: result.purchaseDate || prev.purchaseDate,
        warrantyMonths: result.warrantyMonths ?? prev.warrantyMonths,
        purchasePrice:
          result.purchasePrice !== null &&
          result.purchasePrice !== undefined &&
          Number(result.purchasePrice) > 0
            ? String(result.purchasePrice)
            : prev.purchasePrice,
      }));
      setScanStatus({ message: 'Receipt analyzed! Review the extracted details below.', progress: 100 });
    } catch (err) {
      setError(extractErrorMessage(err, 'Could not analyze receipt automatically. You can still fill details manually.'));
    } finally {
      setScanning(false);
    }
  };

  const handleFileChange = (e) => {
    const file = e.target.files?.[0];
    if (file) processReceiptFile(file);
  };

  const handleDrop = (e) => {
    e.preventDefault();
    setDragging(false);
    const file = e.dataTransfer?.files?.[0];
    if (file) processReceiptFile(file);
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setSubmitting(true);

    try {
      const payload = {
        productName: form.productName.trim(),
        category: form.category,
        brand: form.brand.trim(),
        purchaseDate: form.purchaseDate,
        warrantyMonths: Number(form.warrantyMonths),
        purchasePrice: Number(form.purchasePrice || 0),
      };

      let saved;
      if (isEdit) {
        saved = await productService.updateProduct(id, payload);
      } else {
        const targetProductId =
          createdProductId || (await productService.createProduct(payload)).id;
        setCreatedProductId(targetProductId);
        saved = { id: targetProductId };
        if (receiptFile) {
          await receiptService.uploadReceipt(targetProductId, receiptFile);
        }
      }

      navigate(`/products/${saved.id}`, { replace: true });
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to save product'));
    } finally {
      setSubmitting(false);
    }
  };

  if (loading) {
    return (
      <div className="flex h-64 items-center justify-center">
        <div className="h-8 w-8 animate-spin rounded-full border-4 border-brand-600 border-t-transparent" />
      </div>
    );
  }

  return (
    <div className="mx-auto max-w-3xl space-y-6">
      <div className="flex items-center gap-3">
        <Link
          to={isEdit ? `/products/${id}` : '/products'}
          className="rounded-xl border border-slate-200 bg-white p-2 text-slate-600 hover:bg-slate-50"
        >
          <ArrowLeft className="h-4 w-4" />
        </Link>
        <div>
          <h1 className="text-2xl font-bold tracking-tight text-slate-900">
            {isEdit ? 'Edit Product' : 'Upload Receipt & Register Product'}
          </h1>
          <p className="text-sm text-slate-500">
            {isEdit
              ? 'Update purchase details or warranty duration.'
              : 'Upload a receipt (PDF, JPG, PNG) to auto-classify the product, price, date, and warranty.'}
          </p>
        </div>
      </div>

      {/* Smart Receipt Auto-Classifier */}
      {!isEdit && (
        <section className="rounded-2xl border border-brand-200 bg-gradient-to-br from-brand-50/70 via-white to-slate-50 p-5 shadow-sm">
          <div className="flex items-start justify-between gap-3">
            <div className="flex items-center gap-2.5">
              <div className="flex h-9 w-9 items-center justify-center rounded-xl bg-brand-600 text-white shadow-sm">
                <Sparkles className="h-4.5 w-4.5" />
              </div>
              <div>
                <h2 className="text-sm font-semibold text-slate-900">
                  Smart Receipt Auto-Fill
                </h2>
                <p className="text-xs text-slate-500">
                  Extracts text from PDFs &amp; receipt photos to classify product details automatically
                </p>
              </div>
            </div>

            {classification && (
              <span
                className={`rounded-full px-2.5 py-0.5 text-[11px] font-semibold ${
                  classification.confidence === 'HIGH'
                    ? 'bg-emerald-100 text-emerald-700'
                    : classification.confidence === 'MEDIUM'
                      ? 'bg-amber-100 text-amber-700'
                      : 'bg-slate-100 text-slate-600'
                }`}
              >
                {classification.confidence} Confidence
              </span>
            )}
          </div>

          <label
            onDragOver={(e) => {
              e.preventDefault();
              setDragging(true);
            }}
            onDragLeave={() => setDragging(false)}
            onDrop={handleDrop}
            className={`mt-4 flex cursor-pointer flex-col items-center justify-center rounded-xl border-2 border-dashed px-4 py-6 text-center transition ${
              dragging
                ? 'border-brand-500 bg-brand-50'
                : 'border-slate-300 bg-white hover:border-brand-400 hover:bg-brand-50/20'
            }`}
          >
            <Upload className="h-7 w-7 text-brand-600" />
            <p className="mt-2 text-sm font-semibold text-slate-800">
              {receiptFile ? receiptFile.name : 'Drop your receipt here or click to browse'}
            </p>
            <p className="mt-0.5 text-xs text-slate-500">
              {receiptFile
                ? `${formatFileSize(receiptFile.size)} · Click to replace receipt`
                : 'Supports PDF, JPG, JPEG, PNG, and WEBP up to 10 MB'}
            </p>
            <input
              type="file"
              disabled={scanning}
              accept=".pdf,.jpg,.jpeg,.png,.webp,application/pdf,image/jpeg,image/png,image/webp"
              className="hidden"
              onChange={handleFileChange}
            />
          </label>

          {scanning && (
            <div className="mt-3 space-y-1.5">
              <div className="flex items-center justify-between text-xs font-medium text-brand-700">
                <span>{scanStatus.message}</span>
                <span>{scanStatus.progress}%</span>
              </div>
              <div className="h-2 w-full overflow-hidden rounded-full bg-brand-100">
                <div
                  className="h-full rounded-full bg-brand-600 transition-all duration-300"
                  style={{ width: `${scanStatus.progress}%` }}
                />
              </div>
            </div>
          )}

          {!scanning && classification && (
            <div className="mt-3 rounded-xl border border-emerald-200 bg-white px-4 py-3 text-xs text-slate-700">
              <div className="flex flex-wrap items-center justify-between gap-2">
                <span className="font-medium text-emerald-700">
                  Detected {classification.detectedFields.length} field(s):{' '}
                  {classification.detectedFields.length > 0
                    ? classification.detectedFields.join(', ')
                    : 'using category defaults'}
                </span>
                <div className="flex items-center gap-3">
                  {classification.extractedTextPreview && (
                    <button
                      type="button"
                      onClick={() => setShowRawText((v) => !v)}
                      className="inline-flex items-center gap-1 font-semibold text-slate-600 hover:text-slate-900"
                    >
                      <FileText className="h-3.5 w-3.5" />
                      {showRawText ? 'Hide text' : 'View extracted text'}
                      {showRawText ? <ChevronUp className="h-3 w-3" /> : <ChevronDown className="h-3 w-3" />}
                    </button>
                  )}
                  <button
                    type="button"
                    onClick={() => {
                      setReceiptFile(null);
                      setClassification(null);
                      setScanStatus({ message: '', progress: 0 });
                    }}
                    className="font-semibold text-rose-600 hover:text-rose-700"
                  >
                    Clear
                  </button>
                </div>
              </div>

              {showRawText && classification.extractedTextPreview && (
                <pre className="mt-2 max-h-36 overflow-y-auto whitespace-pre-wrap rounded-lg bg-slate-50 p-2.5 text-[11px] text-slate-600 border border-slate-200">
                  {classification.extractedTextPreview}
                </pre>
              )}
            </div>
          )}
        </section>
      )}

      <form
        onSubmit={handleSubmit}
        className="space-y-6 rounded-2xl border border-slate-200 bg-white p-6 shadow-sm"
      >
        {error && (
          <div className="rounded-xl border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-700">
            {error}
          </div>
        )}

        <div className="grid grid-cols-1 gap-5 sm:grid-cols-2">
          <div className="sm:col-span-2">
            <label className="block text-xs font-semibold uppercase tracking-wide text-slate-600">
              Product Name *
              <AutoBadge visible={detectedSet.has('productName')} />
            </label>
            <input
              type="text"
              required
              value={form.productName}
              onChange={(e) => setForm({ ...form, productName: e.target.value })}
              placeholder="e.g., MacBook Air M3, LG Washing Machine"
              className="mt-1.5 w-full rounded-xl border border-slate-200 px-3.5 py-2.5 text-sm text-slate-900 focus:border-brand-500 focus:outline-none focus:ring-2 focus:ring-brand-500/20"
            />
          </div>

          <div>
            <label className="block text-xs font-semibold uppercase tracking-wide text-slate-600">
              Brand *
              <AutoBadge visible={detectedSet.has('brand')} />
            </label>
            <input
              type="text"
              required
              value={form.brand}
              onChange={(e) => setForm({ ...form, brand: e.target.value })}
              placeholder="e.g., Apple, Samsung, Sony"
              className="mt-1.5 w-full rounded-xl border border-slate-200 px-3.5 py-2.5 text-sm text-slate-900 focus:border-brand-500 focus:outline-none focus:ring-2 focus:ring-brand-500/20"
            />
          </div>

          <div>
            <label className="block text-xs font-semibold uppercase tracking-wide text-slate-600">
              Category *
              <AutoBadge visible={detectedSet.has('category')} />
            </label>
            <select
              value={form.category}
              onChange={(e) => setForm({ ...form, category: e.target.value })}
              className="mt-1.5 w-full rounded-xl border border-slate-200 bg-white px-3.5 py-2.5 text-sm text-slate-900 focus:border-brand-500 focus:outline-none focus:ring-2 focus:ring-brand-500/20"
            >
              {PRODUCT_CATEGORIES.map((cat) => (
                <option key={cat} value={cat}>
                  {cat}
                </option>
              ))}
            </select>
          </div>

          <div>
            <label className="block text-xs font-semibold uppercase tracking-wide text-slate-600">
              Purchase Date *
              <AutoBadge visible={detectedSet.has('purchaseDate')} />
            </label>
            <input
              type="date"
              required
              value={form.purchaseDate}
              onChange={(e) => setForm({ ...form, purchaseDate: e.target.value })}
              className="mt-1.5 w-full rounded-xl border border-slate-200 px-3.5 py-2.5 text-sm text-slate-900 focus:border-brand-500 focus:outline-none focus:ring-2 focus:ring-brand-500/20"
            />
          </div>

          <div>
            <label className="block text-xs font-semibold uppercase tracking-wide text-slate-600">
              Warranty Duration (Months) *
              <AutoBadge visible={detectedSet.has('warrantyMonths')} />
            </label>
            <input
              type="number"
              required
              min={0}
              max={600}
              value={form.warrantyMonths}
              onChange={(e) => setForm({ ...form, warrantyMonths: e.target.value })}
              className="mt-1.5 w-full rounded-xl border border-slate-200 px-3.5 py-2.5 text-sm text-slate-900 focus:border-brand-500 focus:outline-none focus:ring-2 focus:ring-brand-500/20"
            />
          </div>

          <div>
            <label className="block text-xs font-semibold uppercase tracking-wide text-slate-600">
              Purchase Price (INR) *
              <AutoBadge visible={detectedSet.has('purchasePrice')} />
            </label>
            <input
              type="number"
              required
              min={0}
              step="0.01"
              value={form.purchasePrice}
              onChange={(e) => setForm({ ...form, purchasePrice: e.target.value })}
              placeholder="0.00"
              className="mt-1.5 w-full rounded-xl border border-slate-200 px-3.5 py-2.5 text-sm text-slate-900 focus:border-brand-500 focus:outline-none focus:ring-2 focus:ring-brand-500/20"
            />
          </div>

          <div className="flex flex-col justify-center rounded-xl border border-brand-200 bg-brand-50/60 px-4 py-3">
            <div className="flex items-center gap-2 text-xs font-semibold uppercase tracking-wide text-brand-800">
              <Calendar className="h-4 w-4" />
              Calculated Warranty Expiry
            </div>
            <p className="mt-1 text-base font-bold text-brand-900">
              {previewExpiry ? formatDate(previewExpiry) : 'Enter date & months'}
            </p>
          </div>
        </div>

        <div className="flex items-center justify-end gap-3 border-t border-slate-100 pt-5">
          <Link
            to={isEdit ? `/products/${id}` : '/products'}
            className="rounded-xl border border-slate-200 px-4 py-2.5 text-sm font-semibold text-slate-700 hover:bg-slate-50"
          >
            Cancel
          </Link>
          <button
            type="submit"
            disabled={submitting || scanning}
            className="inline-flex items-center gap-2 rounded-xl bg-brand-600 px-5 py-2.5 text-sm font-semibold text-white shadow-sm hover:bg-brand-700 disabled:opacity-60"
          >
            <Save className="h-4 w-4" />
            {submitting
              ? 'Saving...'
              : isEdit
                ? 'Update Product'
                : receiptFile
                  ? 'Save Product & Attach Receipt'
                  : 'Save Product'}
          </button>
        </div>
      </form>
    </div>
  );
}
