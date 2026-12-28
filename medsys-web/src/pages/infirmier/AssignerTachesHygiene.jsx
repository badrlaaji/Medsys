import { useState, useEffect } from "react";
import { useAuth } from "../../context/AuthContext";
import { patientApi, tachesApi, colleguesParRole } from "../../api/api";

const CATEGORIES = ["Hygiène", "Repas", "Mobilisation", "Confort", "Autre"];

const STATUTS = { EN_ATTENTE: "En attente", EN_COURS: "En cours", VALIDEE: "Terminée" };

export default function AssignerTachesHygiene() {
  const { user } = useAuth();
  const moi = user?.personnelId || user?.id;

  const [aidesSoignants, setAidesSoignants] = useState([]);
  const [patients, setPatients] = useState([]);
  const [taches, setTaches] = useState([]);
  const [form, setForm] = useState({ titre: "", description: "", categorie: "Hygiène", aideSoignantId: "", patientId: "" });
  const [msg, setMsg] = useState("");

  useEffect(() => {
    colleguesParRole("AIDE_SOIGNANT").then(setAidesSoignants).catch(() => {});
    patientApi.getAll({ size: 100 }).then(r => setPatients(r.data?.content || [])).catch(() => {});
    charger();
  }, []);

  const charger = () => {
    tachesApi.hygieneDeLInfirmier(moi).then(r => setTaches(r.data)).catch(() => {});
  };

  const handleSubmit = async () => {
    if (!form.titre || !form.aideSoignantId) { setMsg("Titre et aide-soignant(e) obligatoires."); return; }
    try {
      await tachesApi.creerHygiene({
        ...form,
        infirmierId: moi,
        aideSoignantId: Number(form.aideSoignantId),
        patientId: form.patientId ? Number(form.patientId) : null,
      });
      setMsg("Tâche assignée !");
      setForm({ titre: "", description: "", categorie: "Hygiène", aideSoignantId: "", patientId: "" });
      charger();
    } catch { setMsg("Erreur."); }
  };

  const couleurStatut = s => s === "VALIDEE" ? "#22c55e" : s === "EN_COURS" ? "#3b82f6" : "#94a3b8";

  return (
    <div style={{ padding: "24px", maxWidth: "900px", margin: "0 auto" }}>
      <h2 style={{ fontSize: "22px", fontWeight: 700, marginBottom: "24px", color: "#1e293b" }}>🧹 Assigner des tâches d'hygiène</h2>
      <div style={{ background: "#fff", borderRadius: "12px", padding: "24px", boxShadow: "0 1px 4px rgba(0,0,0,0.08)", marginBottom: "32px" }}>
        <h3 style={{ fontSize: "16px", fontWeight: 600, marginBottom: "16px" }}>Nouvelle tâche</h3>
        <div style={{ display: "grid", gridTemplateColumns: "1fr 1fr", gap: "12px" }}>
          <input placeholder="Titre *" value={form.titre} onChange={e => setForm({ ...form, titre: e.target.value })} style={inp} />
          <select value={form.categorie} onChange={e => setForm({ ...form, categorie: e.target.value })} style={inp}>
            {CATEGORIES.map(c => <option key={c} value={c}>{c}</option>)}
          </select>
          <select value={form.aideSoignantId} onChange={e => setForm({ ...form, aideSoignantId: e.target.value })} style={inp}>
            <option value="">-- Aide-soignant(e) *</option>
            {aidesSoignants.map(a => <option key={a.userId} value={a.personnelId}>{a.prenom} {a.nom}</option>)}
          </select>
          <select value={form.patientId} onChange={e => setForm({ ...form, patientId: e.target.value })} style={inp}>
            <option value="">-- Patient (optionnel)</option>
            {patients.map(p => <option key={p.id} value={p.id}>{p.prenom} {p.nom}</option>)}
          </select>
          <textarea placeholder="Description" value={form.description} onChange={e => setForm({ ...form, description: e.target.value })} style={{ ...inp, gridColumn: "1 / -1", height: "70px" }} />
        </div>
        {msg && <p style={{ marginTop: "10px", color: msg.includes("!") ? "#16a34a" : "#dc2626", fontSize: "14px" }}>{msg}</p>}
        <button onClick={handleSubmit} style={{ marginTop: "16px", background: "#3b82f6", color: "#fff", border: "none", borderRadius: "8px", padding: "10px 24px", fontSize: "14px", fontWeight: 600, cursor: "pointer" }}>Assigner</button>
      </div>
      <h3 style={{ fontSize: "16px", fontWeight: 600, marginBottom: "12px" }}>Tâches assignées</h3>
      {taches.length === 0 ? <p style={{ color: "#94a3b8", textAlign: "center", padding: "40px" }}>Aucune tâche.</p> : (
        <div style={{ display: "flex", flexDirection: "column", gap: "10px" }}>
          {taches.map(t => (
            <div key={t.id} style={{ background: "#fff", borderRadius: "10px", padding: "14px", boxShadow: "0 1px 4px rgba(0,0,0,0.06)", display: "flex", justifyContent: "space-between", alignItems: "center" }}>
              <div>
                <p style={{ fontWeight: 600, color: "#1e293b", margin: 0 }}>{t.titre}</p>
                <p style={{ color: "#64748b", fontSize: "12px", margin: "2px 0 0" }}>{t.categorie}</p>
              </div>
              <span style={{ background: couleurStatut(t.statut), color: "#fff", borderRadius: "20px", padding: "2px 12px", fontSize: "12px" }}>{STATUTS[t.statut] || t.statut}</span>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
const inp = { padding: "10px 12px", borderRadius: "8px", border: "1px solid #e2e8f0", fontSize: "14px", width: "100%", boxSizing: "border-box" };
