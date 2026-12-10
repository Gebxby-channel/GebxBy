import type { ProfileCardLayout } from '../../types/forum';

export type ProfileCardFormState = {
    editingId: string;
    name: string;
    description: string;
    backgroundImage: string;
    orientation: 'HORIZONTAL' | 'VERTICAL';
    layout: ProfileCardLayout;
};

export function initialProfileCardForm(): ProfileCardFormState {
    return {
        editingId: '',
        name: '',
        description: '',
        backgroundImage: '',
        orientation: 'HORIZONTAL',
        layout: {
            photoX: 68, photoY: 16, photoW: 22, photoH: 28,
            nameX: 36, nameY: 62, nameW: 50, nameH: 10,
            designationX: 36, designationY: 72, designationW: 50, designationH: 8,
            statsX: 5, statsY: 78, statsW: 30, statsH: 12,
            nameFontSize: 0.9, designationFontSize: 0.9, statsFontSize: 1.05,
            textColor: '#111111', accentColor: '#ff1744',
        },
    };
}
