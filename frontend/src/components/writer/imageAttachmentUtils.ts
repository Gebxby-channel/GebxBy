export const MAX_IMAGE_ATTACHMENTS = 6;
const MAX_SOURCE_IMAGE_BYTES = 10 * 1024 * 1024;
const TARGET_IMAGE_DATA_URL_LENGTH = 380_000;
const MAX_IMAGE_DATA_URL_LENGTH = 480_000;
const SUPPORTED_IMAGE_TYPES = new Set(['image/jpeg', 'image/png', 'image/webp']);

export type AttachedImage = {
    id: string;
    data: string;
    thumbnail: string;
    alt: string;
    size: number;
    originalSize: number;
    width: number;
    height: number;
};

export async function compressImageForUpload(file: File): Promise<AttachedImage> {
    if (!SUPPORTED_IMAGE_TYPES.has(file.type)) {
        throw new Error('Format gambar harus PNG, JPG, atau WebP.');
    }
    if (file.size > MAX_SOURCE_IMAGE_BYTES) {
        throw new Error(`Gambar ${file.name} terlalu besar. Maksimal sumber ${formatBytes(MAX_SOURCE_IMAGE_BYTES)}.`);
    }

    const sourceUrl = URL.createObjectURL(file);
    try {
        const sourceImage = await loadImage(sourceUrl);
        const attempts = [
            { maxDimension: 1280, quality: 0.82 },
            { maxDimension: 1120, quality: 0.76 },
            { maxDimension: 980, quality: 0.7 },
            { maxDimension: 840, quality: 0.66 },
            { maxDimension: 720, quality: 0.62 },
        ];
        const thumbnailBlob = await canvasToBlob(renderImageToCanvas(sourceImage, 360), 'image/webp', 0.68);
        const thumbnail = await blobToDataUrl(thumbnailBlob);
        let fallback: AttachedImage | null = null;

        for (const attempt of attempts) {
            const canvas = renderImageToCanvas(sourceImage, attempt.maxDimension);
            const blob = await canvasToBlob(canvas, 'image/webp', attempt.quality);
            const data = await blobToDataUrl(blob);
            const compressed: AttachedImage = {
                id: createClientId(),
                data,
                thumbnail,
                alt: cleanImageName(file.name),
                size: blob.size,
                originalSize: file.size,
                width: canvas.width,
                height: canvas.height,
            };

            if (data.length <= TARGET_IMAGE_DATA_URL_LENGTH) return compressed;
            fallback = compressed;
        }

        if (fallback && fallback.data.length <= MAX_IMAGE_DATA_URL_LENGTH) return fallback;
        throw new Error(`Gambar ${file.name} masih terlalu besar setelah kompresi.`);
    } finally {
        URL.revokeObjectURL(sourceUrl);
    }
}

export function createClientId() {
    return crypto.randomUUID?.() ?? `${Date.now()}-${Math.random().toString(16).slice(2)}`;
}

function loadImage(sourceUrl: string) {
    return new Promise<HTMLImageElement>((resolve, reject) => {
        const image = new Image();
        image.onload = () => resolve(image);
        image.onerror = () => reject(new Error('Gambar gagal dibaca.'));
        image.src = sourceUrl;
    });
}

function renderImageToCanvas(image: HTMLImageElement, maxDimension: number) {
    const width = image.naturalWidth || image.width;
    const height = image.naturalHeight || image.height;
    const scale = Math.min(1, maxDimension / Math.max(width, height));
    const canvas = document.createElement('canvas');
    canvas.width = Math.max(1, Math.round(width * scale));
    canvas.height = Math.max(1, Math.round(height * scale));
    const context = canvas.getContext('2d');
    if (!context) throw new Error('Browser tidak bisa memproses gambar ini.');
    context.drawImage(image, 0, 0, canvas.width, canvas.height);
    return canvas;
}

function canvasToBlob(canvas: HTMLCanvasElement, type: string, quality: number) {
    return new Promise<Blob>((resolve, reject) => {
        canvas.toBlob(blob => blob ? resolve(blob) : reject(new Error('Gambar gagal dikompresi.')), type, quality);
    });
}

function blobToDataUrl(blob: Blob) {
    return new Promise<string>((resolve, reject) => {
        const reader = new FileReader();
        reader.onload = () => resolve(String(reader.result));
        reader.onerror = () => reject(new Error('Gambar gagal dipaketkan.'));
        reader.readAsDataURL(blob);
    });
}

function cleanImageName(name: string) {
    const baseName = name.replace(/\.[^.]+$/, '').replace(/[_-]+/g, ' ').trim();
    return (baseName || 'Attached image').slice(0, 120);
}

export function formatBytes(bytes: number) {
    if (bytes < 1024) return `${bytes} B`;
    if (bytes < 1024 * 1024) return `${Math.round(bytes / 1024)} KB`;
    return `${(bytes / (1024 * 1024)).toFixed(1)} MB`;
}
