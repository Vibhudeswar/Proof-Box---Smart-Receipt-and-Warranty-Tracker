import { Download, X } from 'lucide-react';

export default function ReceiptPreviewModal({ receipt, previewUrl, onClose, onDownload }) {
  if (!receipt || !previewUrl) return null;

  const isPdf = receipt.contentType === 'application/pdf';

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/70 p-4 backdrop-blur-sm">
      <div className="flex h-[85vh] w-full max-w-4xl flex-col overflow-hidden rounded-2xl bg-white shadow-2xl">
        <div className="flex items-center justify-between border-b border-slate-200 px-5 py-3.5">
          <div className="min-w-0">
            <h3 className="truncate text-sm font-semibold text-slate-900">{receipt.fileName}</h3>
            <p className="text-xs text-slate-500">{receipt.contentType}</p>
          </div>
          <div className="flex items-center gap-2">
            <button
              type="button"
              onClick={() => onDownload(receipt)}
              className="inline-flex items-center gap-1.5 rounded-lg bg-brand-600 px-3 py-1.5 text-xs font-semibold text-white hover:bg-brand-700"
            >
              <Download className="h-3.5 w-3.5" />
              Download
            </button>
            <button
              type="button"
              onClick={onClose}
              className="rounded-lg p-1.5 text-slate-500 hover:bg-slate-100 hover:text-slate-800"
              aria-label="Close preview"
            >
              <X className="h-5 w-5" />
            </button>
          </div>
        </div>

        <div className="flex-1 overflow-auto bg-slate-100 p-4 flex items-center justify-center">
          {isPdf ? (
            <iframe
              src={previewUrl}
              title={receipt.fileName}
              className="h-full w-full rounded-lg border border-slate-200 bg-white"
            />
          ) : (
            <img
              src={previewUrl}
              alt={receipt.fileName}
              className="max-h-full max-w-full rounded-lg object-contain shadow"
            />
          )}
        </div>
      </div>
    </div>
  );
}
