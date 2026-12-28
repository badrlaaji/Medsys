import { useState, useEffect } from 'react'
import { rdvApi, patientApi } from '../../api/api'
import { Calendar, Clock, User, FileText, CheckCircle, AlertCircle, Search, ChevronLeft, ChevronRight } from 'lucide-react'
import { formatDateTime } from '../../lib/utils'

const isoLocal = (d) =>
  `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`

const lundi = (date) => {
  const d = new Date(date)
  d.setDate(d.getDate() - ((d.getDay() + 6) % 7))
  return d
}

const heure = (dt) => new Date(dt).toLocaleTimeString('fr-FR', { hour: '2-digit', minute: '2-digit' })

export default function GestionRDVSecretaire() {
  const [patients, setPatients] = useState([])
  const [medecin, setMedecin] = useState(null)
  const [semaine, setSemaine] = useState(lundi(new Date()))
  const [slots, setSlots] = useState([])
  const [rdvs, setRdvs] = useState([])
  const [recherche, setRecherche] = useState('')
  const [patientId, setPatientId] = useState(null)
  const [slotId, setSlotId] = useState(null)
  const [motif, setMotif] = useState('')
  const [loading, setLoading] = useState(false)
  const [message, setMessage] = useState(null)

  const chargerRdvs = () => rdvApi.mesRdv().then(r => setRdvs(r.data || [])).catch(() => {})
  const chargerSlots = () => {
    if (!medecin) return
    rdvApi.creneauxSemaine(medecin.id, isoLocal(semaine))
      .then(r => setSlots((r.data || []).filter(s => s.status === 'Available' && new Date(s.startTime) > new Date())))
      .catch(() => setSlots([]))
  }

  useEffect(() => {
    patientApi.getAll({ size: 100 }).then(r => setPatients(r.data?.content || [])).catch(() => {})
    rdvApi.medecinAssigne()
      .then(r => setMedecin(r.data))
      .catch(() => setMessage({ type: 'error', texte: "Aucun médecin ne vous est assigné. Contactez l'administrateur." }))
    chargerRdvs()
  }, [])
  useEffect(chargerSlots, [medecin, semaine])

  const patient = patients.find(p => p.id === patientId)
  const slot = slots.find(s => s.id === slotId)
  const filtres = patients.filter(p =>
    `${p.nom} ${p.prenom} ${p.cin || ''}`.toLowerCase().includes(recherche.toLowerCase()))
  const parJour = slots.reduce((acc, s) => {
    const jour = new Date(s.startTime).toLocaleDateString('fr-FR', { weekday: 'long', day: 'numeric', month: 'long' })
    ;(acc[jour] ||= []).push(s)
    return acc
  }, {})
  const aVenir = rdvs
    .filter(r => !r.status.startsWith('Cancelled') && new Date(r.startTime) > new Date())
    .sort((a, b) => a.startTime.localeCompare(b.startTime))

  const changerSemaine = (n) => {
    const d = new Date(semaine)
    d.setDate(d.getDate() + 7 * n)
    if (d >= lundi(new Date().setHours(0, 0, 0, 0))) { setSemaine(d); setSlotId(null) }
  }

  const reserver = async () => {
    if (!patient || !slot) {
      setMessage({ type: 'error', texte: 'Choisissez un patient et un créneau.' })
      return
    }
    if (!patient.email) {
      setMessage({ type: 'error', texte: "Ce patient n'a pas d'email : ajoutez-le dans l'onglet Patients." })
      return
    }
    setLoading(true)
    try {
      await rdvApi.reserver({
        timeSlotId: slot.id,
        reason: motif,
        patientName: `${patient.prenom} ${patient.nom}`,
        patientEmail: patient.email,
        patientPhone: patient.telephone,
      })
      setMessage({ type: 'success', texte: `Rendez-vous confirmé pour ${patient.prenom} ${patient.nom}, ${formatDateTime(slot.startTime)}.` })
      setPatientId(null); setSlotId(null); setMotif(''); setRecherche('')
      chargerRdvs()
    } catch (e) {
      setMessage({ type: 'error', texte: e.response?.data?.message || 'Erreur lors de la création du rendez-vous.' })
    } finally {
      chargerSlots()
      setLoading(false)
    }
  }

  const annuler = async (r) => {
    if (!confirm(`Annuler le rendez-vous de ${r.patientName} ?`)) return
    try {
      await rdvApi.annuler(r.id, 'Annulé par le secrétariat')
      chargerRdvs(); chargerSlots()
    } catch (e) {
      setMessage({ type: 'error', texte: e.response?.data?.message || "Erreur lors de l'annulation." })
    }
  }

  return (
    <div className="space-y-6">
      <div className="flex items-center gap-3">
        <div className="p-2 bg-blue-100 rounded-lg"><Calendar className="w-6 h-6 text-blue-600" /></div>
        <div>
          <h2 className="text-xl font-bold text-gray-800">Nouveau rendez-vous</h2>
          <p className="text-sm text-gray-500">
            {medecin ? `Agenda du Dr. ${medecin.fullName}` : 'Créer un rendez-vous pour un patient'}
          </p>
        </div>
      </div>

      {message && (
        <div className={`flex items-center gap-2 p-4 border rounded-xl font-medium ${message.type === 'success'
          ? 'bg-green-50 border-green-200 text-green-700' : 'bg-red-50 border-red-200 text-red-700'}`}>
          {message.type === 'success' ? <CheckCircle className="w-5 h-5" /> : <AlertCircle className="w-5 h-5" />}
          <span>{message.texte}</span>
        </div>
      )}

      <div className="grid lg:grid-cols-2 gap-6">
        <div className="bg-white border border-gray-200 rounded-2xl p-5 shadow-sm">
          <h3 className="flex items-center gap-2 mb-4 font-semibold text-gray-700">
            <User className="w-5 h-5 text-blue-500" /> Patient
          </h3>
          <div className="relative mb-3">
            <Search className="absolute left-3 top-1/2 -translate-y-1/2 w-4 h-4 text-gray-400" />
            <input value={recherche} onChange={e => setRecherche(e.target.value)} placeholder="Nom, prénom ou CIN"
              className="w-full pl-9 pr-4 py-2 border border-gray-200 rounded-lg text-sm focus:outline-none focus:ring-2 focus:ring-blue-300" />
          </div>
          <div className="max-h-56 overflow-y-auto space-y-1">
            {filtres.map(p => (
              <button key={p.id} onClick={() => setPatientId(p.id)}
                className={`w-full text-left px-3 py-2 rounded-lg text-sm transition-all ${
                  p.id === patientId ? 'bg-blue-600 text-white' : 'hover:bg-gray-50 text-gray-700'}`}>
                <span className="font-medium">{p.prenom} {p.nom}</span>
                {p.cin && <span className="ml-2 opacity-70 text-xs">CIN : {p.cin}</span>}
              </button>
            ))}
            {filtres.length === 0 && <p className="text-center text-gray-400 text-sm py-4">Aucun patient trouvé</p>}
          </div>
          <h3 className="flex items-center gap-2 mt-5 mb-3 font-semibold text-gray-700">
            <FileText className="w-5 h-5 text-orange-500" /> Motif
          </h3>
          <textarea value={motif} onChange={e => setMotif(e.target.value)} rows={2} placeholder="Motif de la consultation (optionnel)"
            className="w-full px-4 py-3 border border-gray-200 rounded-xl text-sm focus:outline-none focus:ring-2 focus:ring-orange-300 resize-none" />
        </div>

        <div className="bg-white border border-gray-200 rounded-2xl p-5 shadow-sm">
          <div className="flex items-center justify-between mb-4">
            <h3 className="flex items-center gap-2 font-semibold text-gray-700">
              <Clock className="w-5 h-5 text-purple-500" /> Créneaux libres
            </h3>
            <div className="flex items-center gap-2 text-sm text-gray-600">
              <button onClick={() => changerSemaine(-1)} aria-label="Semaine précédente" className="p-1 rounded hover:bg-gray-100"><ChevronLeft className="w-4 h-4" /></button>
              Semaine du {semaine.toLocaleDateString('fr-FR', { day: 'numeric', month: 'long' })}
              <button onClick={() => changerSemaine(1)} aria-label="Semaine suivante" className="p-1 rounded hover:bg-gray-100"><ChevronRight className="w-4 h-4" /></button>
            </div>
          </div>
          <div className="space-y-3 max-h-80 overflow-y-auto">
            {Object.entries(parJour).map(([jour, liste]) => (
              <div key={jour}>
                <div className="text-xs font-semibold text-gray-500 capitalize mb-1.5">{jour}</div>
                <div className="flex flex-wrap gap-2">
                  {liste.map(s => (
                    <button key={s.id} onClick={() => setSlotId(s.id)}
                      className={`px-3 py-1.5 rounded-lg text-sm border transition-all ${
                        s.id === slotId ? 'bg-purple-600 border-purple-600 text-white' : 'border-gray-200 hover:border-purple-400 text-gray-700'}`}>
                      {heure(s.startTime)}
                    </button>
                  ))}
                </div>
              </div>
            ))}
            {slots.length === 0 && <p className="text-center text-gray-400 text-sm py-8">Aucun créneau libre cette semaine.</p>}
          </div>
        </div>
      </div>

      <button onClick={reserver} disabled={loading || !patient || !slot}
        className="w-full py-4 bg-blue-600 hover:bg-blue-700 disabled:bg-blue-300 text-white font-semibold rounded-2xl transition-all flex items-center justify-center gap-2 shadow-md">
        <Calendar className="w-5 h-5" /> {loading ? 'Création en cours…' : 'Confirmer le rendez-vous'}
      </button>

      <div className="bg-white border border-gray-200 rounded-2xl p-5 shadow-sm">
        <h3 className="font-semibold text-gray-700 mb-2">Rendez-vous à venir ({aVenir.length})</h3>
        <div className="divide-y divide-gray-100">
          {aVenir.map(r => (
            <div key={r.id} className="py-3 flex items-center justify-between text-sm">
              <div>
                <span className="font-medium text-gray-800">{r.patientName}</span>
                <span className="ml-3 text-gray-500">{formatDateTime(r.startTime)}{r.reason && ` · ${r.reason}`}</span>
              </div>
              <button onClick={() => annuler(r)} className="text-red-600 hover:underline">Annuler</button>
            </div>
          ))}
          {aVenir.length === 0 && <p className="text-gray-400 text-sm py-3">Aucun rendez-vous à venir.</p>}
        </div>
      </div>
    </div>
  )
}
