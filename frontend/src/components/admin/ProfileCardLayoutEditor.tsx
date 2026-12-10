import type { ProfileCardLayout } from '../../types/forum';

export function LayoutEditor({ layout, onChange }: { layout: ProfileCardLayout; onChange: (layout: ProfileCardLayout) => void }) {
    const update = (key: keyof ProfileCardLayout, value: number | string) => onChange({ ...layout, [key]: value });
    return (
        <div className="grid gap-3 border border-[#242424] bg-[#101010] p-3">
            <div className="grid grid-cols-2 gap-2">
                <NumberField label="Photo X" value={layout.photoX} onChange={(value) => update('photoX', value)} />
                <NumberField label="Photo Y" value={layout.photoY} onChange={(value) => update('photoY', value)} />
                <NumberField label="Photo W" value={layout.photoW} onChange={(value) => update('photoW', value)} />
                <NumberField label="Photo H" value={layout.photoH} onChange={(value) => update('photoH', value)} />
                <NumberField label="Name X" value={layout.nameX} onChange={(value) => update('nameX', value)} />
                <NumberField label="Name Y" value={layout.nameY} onChange={(value) => update('nameY', value)} />
                <NumberField label="Name W" value={layout.nameW} onChange={(value) => update('nameW', value)} />
                <NumberField label="Name H" value={layout.nameH} onChange={(value) => update('nameH', value)} />
                <NumberField label="Designation X" value={layout.designationX} onChange={(value) => update('designationX', value)} />
                <NumberField label="Designation Y" value={layout.designationY} onChange={(value) => update('designationY', value)} />
                <NumberField label="Designation W" value={layout.designationW} onChange={(value) => update('designationW', value)} />
                <NumberField label="Designation H" value={layout.designationH} onChange={(value) => update('designationH', value)} />
            </div>
            <div className="grid grid-cols-2 gap-2">
                <NumberField label="Name Font" value={layout.nameFontSize ?? 0.9} min={0.4} max={4} step={0.05} onChange={(value) => update('nameFontSize', value)} />
                <NumberField label="Role Font" value={layout.designationFontSize ?? 0.9} min={0.4} max={4} step={0.05} onChange={(value) => update('designationFontSize', value)} />
            </div>
            <div className="grid grid-cols-2 gap-2">
                <label className="font-mono text-[9px] uppercase text-[#666]">Text Color<input id="card-layout-text-color" name="cardLayoutTextColor" aria-label="Card text color" type="color" value={layout.textColor} onChange={(event) => update('textColor', event.target.value)} className="mt-1 block h-8 w-full" /></label>
                <label className="font-mono text-[9px] uppercase text-[#666]">Accent Color<input id="card-layout-accent-color" name="cardLayoutAccentColor" aria-label="Card accent color" type="color" value={layout.accentColor} onChange={(event) => update('accentColor', event.target.value)} className="mt-1 block h-8 w-full" /></label>
            </div>
        </div>
    );
}

export function TemplateOverlay({ layout }: { layout: ProfileCardLayout }) {
    return (
        <>
            <div className="absolute border-2 border-[#ff1744]" style={{ left: `${layout.photoX}%`, top: `${layout.photoY}%`, width: `${layout.photoW}%`, height: `${layout.photoH}%` }} />
            <div className="absolute border border-[#38bdf8] bg-[#38bdf8]/20" style={{ left: `${layout.nameX}%`, top: `${layout.nameY}%`, width: `${layout.nameW}%`, height: `${layout.nameH}%` }} />
            <div className="absolute border border-[#22c55e] bg-[#22c55e]/20" style={{ left: `${layout.designationX}%`, top: `${layout.designationY}%`, width: `${layout.designationW}%`, height: `${layout.designationH}%` }} />
        </>
    );
}

function NumberField({
    label,
    value,
    min = 0,
    max = 100,
    step = 1,
    onChange,
}: {
    label: string;
    value: number;
    min?: number;
    max?: number;
    step?: number;
    onChange: (value: number) => void;
}) {
    const fieldId = `card-layout-${label.toLowerCase().replace(/[^a-z0-9]+/g, '-')}`;
    return (
        <label className="font-mono text-[9px] uppercase text-[#666]">
            {label}
            <input id={fieldId} name={fieldId} aria-label={label} type="number" min={min} max={max} step={step} value={value} onChange={(event) => onChange(Number(event.target.value))} className="mt-1 h-8 w-full border border-[#333] bg-[#0b0b0b] px-2 text-white outline-none focus:border-[#ff1744]" />
        </label>
    );
}
