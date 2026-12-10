export const FORMAT_ATLAS = 1;
export const plierRecherche = s => s.toLowerCase().normalize('NFD').replace(/\p{M}/gu, '').replace(/œ/gu, 'oe').replace(/[^\p{L}\p{N}]+/gu, ' ').trim();
