import { useAuth } from "../../context/AuthContext";
import DashboardLayout from "../../components/layout/DashboardLayout";
import MesTachesHygiene from "./MesTachesHygiene";
import MonEmploiDuTemps from "../personnel/MonEmploiDuTemps";
import MessagesPanel from "../../components/messages/MessagesPanel";
import { useTab } from "../../lib/useTab";

export default function AideSoignantDashboard() {
  const { user } = useAuth();
  const [tab] = useTab("taches");

  return (
    <DashboardLayout>
      <div style={{ padding: "24px" }}>
        <div style={{ marginBottom: "24px" }}>
          <h1 style={{ fontSize: "22px", fontWeight: 700, color: "#1e293b", margin: 0 }}>Espace aide-soignant(e)</h1>
          <p style={{ color: "#64748b", fontSize: "14px", marginTop: "4px" }}>Bienvenue, {user?.prenom} {user?.nom}</p>
        </div>

        <div>
          {tab === "taches" && <MesTachesHygiene />}
          {tab === "planning" && <MonEmploiDuTemps />}
          {tab === "messages" && <MessagesPanel />}
        </div>
      </div>
    </DashboardLayout>
  );
}
