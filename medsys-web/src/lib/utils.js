import { clsx } from 'clsx'
import { twMerge } from 'tailwind-merge'

export function cn(...inputs) {
  return twMerge(clsx(inputs))
}

// Helpers de formatage
export function formatDate(dateStr) {
  if (!dateStr) return '—'
  return new Date(dateStr).toLocaleDateString('fr-FR', {
    day: '2-digit', month: 'short', year: 'numeric'
  })
}

export function formatDateTime(dateStr) {
  if (!dateStr) return '—'
  return new Date(dateStr).toLocaleString('fr-FR', {
    day: '2-digit', month: 'short', year: 'numeric',
    hour: '2-digit', minute: '2-digit'
  })
}

const RHESUS = { POSITIF: '+', NEGATIF: '-' }

/** A_POSITIF devient A+ */
export const libelleGroupe = (g) => g?.replace(/_(POSITIF|NEGATIF)$/, (_, r) => RHESUS[r])

export const libelleSexe = (s) => ({ MASCULIN: 'Masculin', FEMININ: 'Féminin' })[s] || s

export function initials(nom, prenom) {
  return `${(prenom || '')[0] || ''}${(nom || '')[0] || ''}`.toUpperCase()
}