import * as pdfjsLib from 'pdfjs-dist';
import { createWorker } from 'tesseract.js';

pdfjsLib.GlobalWorkerOptions.workerSrc = new URL(
  'pdfjs-dist/build/pdf.worker.min.mjs',
  import.meta.url
).toString();

async function convertImageFileToCanvasIfNeeded(file) {
  const type = (file.type || '').toLowerCase();
  const name = (file.name || '').toLowerCase();
  if (type !== 'image/webp' && !name.endsWith('.webp')) {
    return file;
  }

  const bitmap = await createImageBitmap(file);
  const canvas = document.createElement('canvas');
  canvas.width = bitmap.width;
  canvas.height = bitmap.height;
  const ctx = canvas.getContext('2d');
  ctx.drawImage(bitmap, 0, 0);
  bitmap.close?.();
  return canvas;
}

async function runImageOcr(imageSource, onProgress) {
  const worker = await createWorker('eng', 1, {
    logger: (info) => {
      if (info.status === 'recognizing text' && typeof info.progress === 'number') {
        onProgress?.({
          stage: 'ocr',
          progress: Math.round(info.progress * 100),
          message: `Reading receipt text (${Math.round(info.progress * 100)}%)...`,
        });
      }
    },
  });

  try {
    const { data } = await worker.recognize(imageSource);
    return (data?.text || '').trim();
  } finally {
    await worker.terminate();
  }
}

async function extractPdfText(file, onProgress) {
  onProgress?.({ stage: 'pdf', progress: 20, message: 'Reading PDF receipt...' });
  const arrayBuffer = await file.arrayBuffer();
  const pdf = await pdfjsLib.getDocument({ data: arrayBuffer }).promise;

  const maxPages = Math.min(pdf.numPages, 3);
  const pageTexts = [];

  for (let i = 1; i <= maxPages; i++) {
    const page = await pdf.getPage(i);
    const textContent = await page.getTextContent();
    const lines = textContent.items.map((item) => item.str).filter(Boolean);
    pageTexts.push(lines.join(' '));
  }

  const combinedText = pageTexts.join('\n').trim();
  if (combinedText.length >= 25) {
    return combinedText;
  }

  // Scanned image-only PDF fallback: render page 1 to canvas and OCR it
  onProgress?.({ stage: 'ocr', progress: 10, message: 'Scanned PDF detected, running OCR...' });
  const firstPage = await pdf.getPage(1);
  const viewport = firstPage.getViewport({ scale: 2.0 });
  const canvas = document.createElement('canvas');
  canvas.width = viewport.width;
  canvas.height = viewport.height;
  const ctx = canvas.getContext('2d');
  await firstPage.render({ canvasContext: ctx, viewport }).promise;

  return await runImageOcr(canvas, onProgress);
}

export async function extractTextFromReceipt(file, onProgress) {
  if (!file) return '';
  const type = (file.type || '').toLowerCase();
  const name = (file.name || '').toLowerCase();

  if (type === 'application/pdf' || name.endsWith('.pdf')) {
    return await extractPdfText(file, onProgress);
  }

  if (type.startsWith('image/') || /\.(png|jpe?g|webp)$/.test(name)) {
    onProgress?.({ stage: 'ocr', progress: 5, message: 'Initializing receipt OCR...' });
    const source = await convertImageFileToCanvasIfNeeded(file);
    return await runImageOcr(source, onProgress);
  }

  return '';
}
