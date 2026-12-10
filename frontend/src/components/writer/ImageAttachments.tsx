import { ImagePlus, LoaderCircle, X } from 'lucide-react';
import { formatBytes, MAX_IMAGE_ATTACHMENTS, type AttachedImage } from './imageAttachmentUtils';

export function ImageAttachmentPanel({
    images,
    notice,
    compressing,
    onSelect,
    onRemove,
    onAltChange,
}: {
    images: AttachedImage[];
    notice: string | null;
    compressing: boolean;
    onSelect: (files: FileList | null) => Promise<void>;
    onRemove: (id: string) => void;
    onAltChange: (id: string, alt: string) => void;
}) {
    return (
        <section className="border border-[#333] bg-[#0d0d0d] p-4">
            <div className="mb-4 flex flex-col gap-3 md:flex-row md:items-center md:justify-between">
                <div>
                    <p className="m-0 text-xs font-black uppercase tracking-widest text-white">Image Attachments</p>
                    <p className="m-0 mt-1 text-[10px] uppercase tracking-widest text-[#666]">
                        {images.length}/{MAX_IMAGE_ATTACHMENTS} files // auto-compressed before upload
                    </p>
                </div>
                <input
                    id="imageAttachments"
                    name="imageAttachments"
                    aria-label="Attach writing images"
                    type="file"
                    className="hidden"
                    accept="image/png,image/jpeg,image/webp"
                    multiple
                    onChange={(event) => {
                        void onSelect(event.target.files);
                        event.currentTarget.value = '';
                    }}
                />
                <label
                    htmlFor="imageAttachments"
                    className="inline-flex cursor-pointer items-center justify-center gap-2 border border-[#ff1744] px-4 py-2 text-[10px] font-black uppercase text-[#ff1744] transition-all hover:bg-[#ff1744] hover:text-white"
                >
                    {compressing ? <LoaderCircle size={14} className="animate-spin" /> : <ImagePlus size={14} />}
                    {compressing ? 'Compressing' : 'Attach Image'}
                </label>
            </div>

            {notice && (
                <div className="mb-4 border border-[#333] bg-[#111] px-3 py-2 text-[10px] font-bold uppercase tracking-widest text-[#999]">
                    {notice}
                </div>
            )}

            {images.length > 0 && (
                <div className="grid grid-cols-2 gap-3 md:grid-cols-3">
                    {images.map(image => (
                        <figure key={image.id} className="relative m-0 border border-[#333] bg-black">
                            <img src={image.data} alt={image.alt} width={image.width} height={image.height} className="h-32 w-full object-cover" />
                            <figcaption className="border-t border-[#222] px-2 py-2 text-[9px] uppercase text-[#777]">
                                <input
                                    id={`image-caption-${image.id}`}
                                    name={`imageCaption-${image.id}`}
                                    aria-label="Image caption"
                                    value={image.alt}
                                    onChange={(event) => onAltChange(image.id, event.target.value)}
                                    className="mb-2 w-full border border-[#222] bg-[#0b0b0b] px-2 py-1 font-mono text-[9px] uppercase text-white outline-none focus:border-[#ff1744]"
                                    placeholder="Image caption"
                                    maxLength={120}
                                />
                                <div className="flex items-center justify-between gap-2">
                                    <span>{image.width}x{image.height}</span>
                                    <span>{formatBytes(image.size)}</span>
                                </div>
                            </figcaption>
                            <button
                                type="button"
                                onClick={() => onRemove(image.id)}
                                className="absolute right-2 top-2 flex h-7 w-7 items-center justify-center border border-[#ff1744] bg-[#111] text-[#ff1744] transition-all hover:bg-[#ff1744] hover:text-white"
                                title="Remove image"
                            >
                                <X size={14} />
                            </button>
                        </figure>
                    ))}
                </div>
            )}
        </section>
    );
}
