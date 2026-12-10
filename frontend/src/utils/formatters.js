export const formatCurrency = (amount) => {
  const num = Number(amount ?? 0);
  return new Intl.NumberFormat('en-IN', {
    style: 'currency',
    currency: 'INR',
    maximumFractionDigits: 2,
  }).format(num);
};

export const formatDate = (dateString) => {
  if (!dateString) return '—';
  const date = new Date(dateString + (dateString.length === 10 ? 'T00:00:00' : ''));
  if (Number.isNaN(date.getTime())) return dateString;
  return date.toLocaleDateString('en-IN', {
    day: '2-digit',
    month: 'short',
    year: 'numeric',
  });
};

export const formatFileSize = (bytes) => {
  if (!bytes && bytes !== 0) return '0 B';
  if (bytes < 1024) return `${bytes} B`;
  if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`;
  return `${(bytes / (1024 * 1024)).toFixed(2)} MB`;
};

export const calculatePreviewExpiry = (purchaseDate, warrantyMonths) => {
  if (!purchaseDate || warrantyMonths === '' || warrantyMonths === null || warrantyMonths === undefined) {
    return null;
  }
  const months = parseInt(warrantyMonths, 10);
  if (Number.isNaN(months) || months < 0) return null;
  const [y, m, d] = purchaseDate.split('-').map(Number);
  if (!y || !m || !d) return null;

  const targetMonthIndex = (m - 1) + months;
  const targetYear = y + Math.floor(targetMonthIndex / 12);
  const targetMonth = targetMonthIndex % 12;
  const lastDayOfTargetMonth = new Date(targetYear, targetMonth + 1, 0).getDate();
  const clampedDay = Math.min(d, lastDayOfTargetMonth);

  const yyyy = String(targetYear).padStart(4, '0');
  const mm = String(targetMonth + 1).padStart(2, '0');
  const dd = String(clampedDay).padStart(2, '0');
  return `${yyyy}-${mm}-${dd}`;
};

export const PRODUCT_CATEGORIES = [
  'Electronics',
  'Home Appliances',
  'Computers & Laptops',
  'Mobile & Tablets',
  'Audio & Accessories',
  'Furniture',
  'Tools & Hardware',
  'Automotive',
  'Other',
];
