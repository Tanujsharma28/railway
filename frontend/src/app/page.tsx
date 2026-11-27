"use client";

import React, { useEffect, useState, useCallback } from "react";
import {
  Activity,
  AlertTriangle,
  BarChart3,
  Bell,
  CheckCircle2,
  Clock,
  GitBranch,
  Layers,
  Pause,
  Play,
  Radio,
  RotateCcw,
  ShieldAlert,
  Train as TrainIcon,
  Zap,
} from "lucide-react";

const API_BASE = process.env.NEXT_PUBLIC_API_URL || "http://localhost:8080";

interface Station {
  id: number;
  code: string;
  name: string;
  totalPlatforms: number;
  availablePlatforms: number;
  mapX: number;
  mapY: number;
}

interface Track {
  id: number;
  sourceCode: string;
  destinationCode: string;
  distanceKm: number;
  travelTimeMinutes: number;
  capacity: number;
  status: "OPERATIONAL" | "BLOCKED" | "CONGESTED" | "MAINTENANCE";
}

interface Train {
  id: number;
  trainNumber: string;
  trainName: string;
  category: string;
  priority: number;
  routeStations: string[];
  currentRouteIndex: number;
  segmentProgress: number;
  delayMinutes: number;
  assignedPlatform: number;
  status: string;
}

interface Incident {
  id: number;
  type: string;
  severity: string;
  status: string;
  sourceStationCode: string;
  destinationStationCode: string;
  description: string;
  estimatedClearanceMinutes: number;
}

interface RecoveryPlan {
  id: number;
  incidentId: number;
  planCode: string;
  title: string;
  strategyType: string;
  estimatedDelayMinutes: number;
  affectedTrainsCount: number;
  extraDistanceKm: number;
  optimizationScore: number;
  recommended: boolean;
  status: string;
  explanation: string;
  newRouteStations: string[];
  targetTrainNumber: string;
}

interface ConflictAlert {
  id: string;
  type: string;
  severity: string;
  location: string;
  involvedTrains: string[];
  description: string;
  suggestedAction: string;
}

interface AnalyticsSummary {
  totalTrains: number;
  onTimeCount: number;
  onTimePercentage: number;
  maxDelayMinutes: number;
  avgDelayMinutes: number;
  activeConflicts: number;
}

export default function ControlCenterPage() {
  const [activeTab, setActiveTab] = useState<"operations" | "conflicts" | "passengers" | "analytics">("operations");
  const [stations, setStations] = useState<Station[]>([]);
  const [tracks, setTracks] = useState<Track[]>([]);
  const [trains, setTrains] = useState<Train[]>([]);
  const [incidents, setIncidents] = useState<Incident[]>([]);
  const [plans, setPlans] = useState<RecoveryPlan[]>([]);
  const [conflicts, setConflicts] = useState<ConflictAlert[]>([]);
  const [analytics, setAnalytics] = useState<AnalyticsSummary | null>(null);
  const [hoveredPlanRoute, setHoveredPlanRoute] = useState<string[] | null>(null);

  const [simRunning, setSimRunning] = useState(true);
  const [simSpeed, setSimSpeed] = useState(1);
  const [backendOnline, setBackendOnline] = useState(false);

  const [blockSource, setBlockSource] = useState("HPU");
  const [blockDest, setBlockDest] = useState("MB");
  const [incidentType, setIncidentType] = useState("TRACK_BLOCKAGE");
  const [loadingAction, setLoadingAction] = useState(false);

  const fetchState = useCallback(async () => {
    try {
      const [netRes, trainsRes, incRes, confRes, anaRes] = await Promise.all([
        fetch(`${API_BASE}/api/network`),
        fetch(`${API_BASE}/api/trains`),
        fetch(`${API_BASE}/api/incidents`),
        fetch(`${API_BASE}/api/conflicts`),
        fetch(`${API_BASE}/api/analytics`),
      ]);
      if (netRes.ok && trainsRes.ok && incRes.ok) {
        const netData = await netRes.json();
        setStations(netData.stations || []);
        setTracks(netData.tracks || []);
        setTrains(await trainsRes.json());
        const incList: Incident[] = await incRes.json();
        setIncidents(incList);
        if (confRes.ok) setConflicts(await confRes.json());
        if (anaRes.ok) setAnalytics(await anaRes.json());
        setBackendOnline(true);

        const openInc = incList.find((i) => i.status !== "RESOLVED");
        if (openInc) {
          const planRes = await fetch(`${API_BASE}/api/recovery/${openInc.id}/plans`);
          if (planRes.ok) {
            setPlans(await planRes.json());
          }
        }
      }
    } catch {
      setBackendOnline(false);
    }
  }, []);

  useEffect(() => {
    fetchState();
    const interval = setInterval(fetchState, 2000);
    return () => clearInterval(interval);
  }, [fetchState]);

  const handleToggleSim = async (running?: boolean, speed?: number) => {
    try {
      const res = await fetch(`${API_BASE}/api/simulation/toggle`, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          running: running ?? !simRunning,
          speed: speed ?? simSpeed,
        }),
      });
      if (res.ok) {
        const data = await res.json();
        setSimRunning(data.running);
        setSimSpeed(data.speed);
      }
    } catch {}
  };

  const handleReset = async () => {
    setLoadingAction(true);
    try {
      await fetch(`${API_BASE}/api/simulation/reset`, { method: "POST" });
      setPlans([]);
      setHoveredPlanRoute(null);
      await fetchState();
    } finally {
      setLoadingAction(false);
    }
  };

  const handleInjectDisruption = async () => {
    setLoadingAction(true);
    try {
      const res = await fetch(`${API_BASE}/api/incidents/inject`, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          sourceStationCode: blockSource,
          destinationStationCode: blockDest,
          type: incidentType,
          severity: "CRITICAL",
          estimatedClearanceMinutes: 85,
        }),
      });
      if (res.ok) {
        const data = await res.json();
        setPlans(data.recoveryPlans || []);
        await fetchState();
      }
    } finally {
      setLoadingAction(false);
    }
  };

  const handleApprovePlan = async (planId: number) => {
    setLoadingAction(true);
    try {
      const res = await fetch(`${API_BASE}/api/recovery/plans/${planId}/approve`, {
        method: "POST",
      });
      if (res.ok) {
        setHoveredPlanRoute(null);
        await fetchState();
      }
    } finally {
      setLoadingAction(false);
    }
  };

  const handleReassignPlatform = async (trainNumber: string) => {
    setLoadingAction(true);
    try {
      await fetch(`${API_BASE}/api/trains/${trainNumber}/reassign-platform`, { method: "POST" });
      await fetchState();
    } finally {
      setLoadingAction(false);
    }
  };

  const getStationCoords = (code: string) => {
    return stations.find((s) => s.code === code) || { mapX: 100, mapY: 250 };
  };

  const isEdgeInHoveredRoute = (src: string, dest: string) => {
    if (!hoveredPlanRoute || hoveredPlanRoute.length < 2) return false;
    for (let i = 0; i < hoveredPlanRoute.length - 1; i++) {
      const a = hoveredPlanRoute[i];
      const b = hoveredPlanRoute[i + 1];
      if ((a === src && b === dest) || (a === dest && b === src)) return true;
    }
    return false;
  };

  const activeIncidents = incidents.filter((i) => i.status !== "RESOLVED");
  const avgDelay = analytics?.avgDelayMinutes ?? 0;

  return (
    <div className="min-h-screen bg-slate-950 text-slate-100 flex flex-col">
      {/* Top Command Bar */}
      <header className="border-b border-slate-800 bg-slate-900/90 backdrop-blur px-6 py-3 flex flex-wrap items-center justify-between gap-4">
        <div className="flex items-center gap-3">
          <div className="h-9 w-9 rounded-lg bg-cyan-500/15 border border-cyan-500/40 flex items-center justify-center text-cyan-400">
            <TrainIcon className="h-5 w-5" />
          </div>
          <div>
            <h1 className="text-lg font-bold tracking-tight text-white flex items-center gap-2">
              ResolveRail{" "}
              <span className="text-xs font-mono px-2 py-0.5 rounded bg-cyan-500/20 text-cyan-300 border border-cyan-500/30">
                CONTROL CENTER
              </span>
            </h1>
            <p className="text-xs text-slate-400">AI-Assisted Railway Disruption Management &amp; Digital Twin</p>
          </div>
        </div>

        {/* Navigation Tabs */}
        <nav className="flex items-center gap-1 bg-slate-950 p-1 rounded-lg border border-slate-800">
          {[
            { id: "operations", label: "Digital Twin", icon: Radio },
            { id: "conflicts", label: `Conflicts (${conflicts.length})`, icon: Layers },
            { id: "passengers", label: "Passenger Alerts", icon: Bell },
            { id: "analytics", label: "Analytics", icon: BarChart3 },
          ].map((tab) => {
            const Icon = tab.icon;
            const active = activeTab === tab.id;
            return (
              <button
                key={tab.id}
                onClick={() => setActiveTab(tab.id as typeof activeTab)}
                className={`flex items-center gap-1.5 px-3 py-1.5 rounded-md text-xs font-medium transition ${
                  active
                    ? "bg-cyan-500/20 text-cyan-300 border border-cyan-500/40"
                    : "text-slate-400 hover:text-slate-200 hover:bg-slate-900"
                }`}
              >
                <Icon className="h-3.5 w-3.5" />
                {tab.label}
              </button>
            );
          })}
        </nav>

        <div className="flex items-center gap-3">
          <div className="flex items-center gap-2 px-3 py-1.5 rounded-md bg-slate-950 border border-slate-800 text-xs">
            <span className={`h-2 w-2 rounded-full ${backendOnline ? "bg-emerald-400 animate-pulse" : "bg-rose-500"}`} />
            <span className="text-slate-300">{backendOnline ? "Digital Twin Live" : "Backend Offline"}</span>
          </div>

          <button
            onClick={() => handleToggleSim(!simRunning, simSpeed)}
            className={`flex items-center gap-1.5 px-3 py-1.5 rounded-md text-xs font-medium border transition ${
              simRunning
                ? "bg-amber-500/10 border-amber-500/40 text-amber-300 hover:bg-amber-500/20"
                : "bg-emerald-500/10 border-emerald-500/40 text-emerald-300 hover:bg-emerald-500/20"
            }`}
          >
            {simRunning ? <Pause className="h-3.5 w-3.5" /> : <Play className="h-3.5 w-3.5" />}
            {simRunning ? "Pause" : "Resume"}
          </button>

          <select
            value={simSpeed}
            onChange={(e) => handleToggleSim(simRunning, Number(e.target.value))}
            className="bg-slate-950 border border-slate-800 rounded-md px-2 py-1.5 text-xs text-slate-200"
          >
            <option value={1}>1x</option>
            <option value={2}>2x</option>
            <option value={4}>4x</option>
          </select>

          <button
            onClick={handleReset}
            disabled={loadingAction}
            className="flex items-center gap-1.5 px-3 py-1.5 rounded-md text-xs font-medium bg-slate-800 hover:bg-slate-700 text-slate-200 border border-slate-700 transition"
          >
            <RotateCcw className="h-3.5 w-3.5" />
            Reset
          </button>
        </div>
      </header>

      {/* KPI Strip */}
      <div className="grid grid-cols-2 md:grid-cols-5 gap-4 px-6 py-4">
        <div className="bg-slate-900/70 border border-slate-800 rounded-xl p-4 flex items-center justify-between">
          <div>
            <p className="text-xs text-slate-400">Active Trains</p>
            <p className="text-2xl font-bold text-white mt-0.5">{trains.length}</p>
          </div>
          <Activity className="h-6 w-6 text-cyan-400/80" />
        </div>
        <div className="bg-slate-900/70 border border-slate-800 rounded-xl p-4 flex items-center justify-between">
          <div>
            <p className="text-xs text-slate-400">On-Time Rate</p>
            <p className="text-2xl font-bold text-emerald-400 mt-0.5">{analytics?.onTimePercentage ?? 100}%</p>
          </div>
          <CheckCircle2 className="h-6 w-6 text-emerald-400/80" />
        </div>
        <div className="bg-slate-900/70 border border-slate-800 rounded-xl p-4 flex items-center justify-between">
          <div>
            <p className="text-xs text-slate-400">Active Incidents</p>
            <p className={`text-2xl font-bold mt-0.5 ${activeIncidents.length > 0 ? "text-rose-400" : "text-emerald-400"}`}>
              {activeIncidents.length}
            </p>
          </div>
          <ShieldAlert className={`h-6 w-6 ${activeIncidents.length > 0 ? "text-rose-400" : "text-emerald-400/70"}`} />
        </div>
        <div className="bg-slate-900/70 border border-slate-800 rounded-xl p-4 flex items-center justify-between">
          <div>
            <p className="text-xs text-slate-400">Avg Delay</p>
            <p className="text-2xl font-bold text-amber-300 mt-0.5">{avgDelay} min</p>
          </div>
          <Clock className="h-6 w-6 text-amber-400/80" />
        </div>
        <div className="bg-slate-900/70 border border-slate-800 rounded-xl p-4 flex items-center justify-between">
          <div>
            <p className="text-xs text-slate-400">Conflicts Detected</p>
            <p className={`text-2xl font-bold mt-0.5 ${conflicts.length > 0 ? "text-amber-400" : "text-cyan-300"}`}>
              {conflicts.length}
            </p>
          </div>
          <GitBranch className="h-6 w-6 text-cyan-400/80" />
        </div>
      </div>

      {/* Main Content */}
      {activeTab === "operations" && (
        <main className="flex-1 px-6 pb-6 grid grid-cols-1 lg:grid-cols-12 gap-6">
          {/* Left: Interactive Railway Schematic Map (8 cols) */}
          <div className="lg:col-span-8 flex flex-col gap-6">
            <div className="bg-slate-900/80 border border-slate-800 rounded-xl p-4 flex flex-col">
              <div className="flex items-center justify-between mb-3">
                <h2 className="text-sm font-semibold text-slate-200 flex items-center gap-2">
                  <span className="h-2 w-2 rounded-full bg-cyan-400" />
                  Northern Railway Corridor — Live Digital Twin Schematic
                </h2>
                <div className="flex items-center gap-4 text-[11px] text-slate-400">
                  <span className="flex items-center gap-1.5"><span className="h-2 w-4 bg-emerald-500/70 rounded-sm" /> Operational</span>
                  <span className="flex items-center gap-1.5"><span className="h-2 w-4 bg-rose-500 rounded-sm" /> Blocked</span>
                  <span className="flex items-center gap-1.5"><span className="h-2 w-4 bg-purple-400 rounded-sm" /> Alternate Preview</span>
                </div>
              </div>

              <div className="relative w-full bg-slate-950 rounded-lg border border-slate-800/80 overflow-hidden">
                <svg viewBox="0 0 1000 480" className="w-full h-auto">
                  <defs>
                    <pattern id="grid" width="40" height="40" patternUnits="userSpaceOnUse">
                      <path d="M 40 0 L 0 0 0 40" fill="none" stroke="rgba(148,163,184,0.06)" strokeWidth="1" />
                    </pattern>
                  </defs>
                  <rect width="1000" height="480" fill="url(#grid)" />

                  {/* Tracks */}
                  {tracks.map((track) => {
                    const s = getStationCoords(track.sourceCode);
                    const d = getStationCoords(track.destinationCode);
                    const isBlocked = track.status === "BLOCKED";
                    const isHighlighted = !isBlocked && isEdgeInHoveredRoute(track.sourceCode, track.destinationCode);
                    return (
                      <g key={track.id}>
                        <line
                          x1={s.mapX}
                          y1={s.mapY}
                          x2={d.mapX}
                          y2={d.mapY}
                          stroke={isBlocked ? "#f43f5e" : isHighlighted ? "#c084fc" : "#10b981"}
                          strokeWidth={isBlocked ? 5 : isHighlighted ? 5 : 3}
                          strokeOpacity={isBlocked || isHighlighted ? 0.95 : 0.45}
                          strokeDasharray={isBlocked ? "8 6" : undefined}
                          className={isBlocked ? "animate-pulse-glow" : ""}
                        />
                        {isBlocked && (
                          <text
                            x={(s.mapX + d.mapX) / 2}
                            y={(s.mapY + d.mapY) / 2 - 10}
                            fill="#fda4af"
                            fontSize="11"
                            fontWeight="bold"
                            textAnchor="middle"
                          >
                            BLOCKED
                          </text>
                        )}
                      </g>
                    );
                  })}

                  {/* Stations */}
                  {stations.map((st) => (
                    <g key={st.code}>
                      <circle cx={st.mapX} cy={st.mapY} r={7} fill="#0f172a" stroke="#38bdf8" strokeWidth={2.5} />
                      <text x={st.mapX} y={st.mapY + 20} fill="#e2e8f0" fontSize="11" fontWeight="600" textAnchor="middle">
                        {st.code}
                      </text>
                      <text x={st.mapX} y={st.mapY + 32} fill="#64748b" fontSize="9" textAnchor="middle">
                        {st.name}
                      </text>
                    </g>
                  ))}

                  {/* Live Moving Trains */}
                  {trains.map((train) => {
                    if (!train.routeStations || train.routeStations.length === 0) return null;
                    const currCode = train.routeStations[Math.min(train.currentRouteIndex, train.routeStations.length - 1)];
                    const nextCode = train.routeStations[Math.min(train.currentRouteIndex + 1, train.routeStations.length - 1)];
                    const s = getStationCoords(currCode);
                    const d = getStationCoords(nextCode);
                    const x = s.mapX + (d.mapX - s.mapX) * train.segmentProgress;
                    const y = s.mapY + (d.mapY - s.mapY) * train.segmentProgress;

                    const color =
                      train.status === "HELD" ? "#f43f5e" : train.status === "REROUTED" ? "#a855f7" : "#22d3ee";

                    return (
                      <g key={train.trainNumber} className="transition-all duration-700 ease-linear">
                        <circle cx={x} cy={y} r={10} fill={color} fillOpacity={0.25} />
                        <circle cx={x} cy={y} r={5.5} fill={color} stroke="#0f172a" strokeWidth={1.5} />
                        <rect x={x - 22} y={y - 24} width={44} height={15} rx={4} fill="#0f172a" stroke={color} strokeWidth={1} />
                        <text x={x} y={y - 13} fill="#f8fafc" fontSize="9" fontWeight="bold" textAnchor="middle">
                          {train.trainNumber}
                        </text>
                      </g>
                    );
                  })}
                </svg>
              </div>
            </div>

            {/* Live Train Telemetry Table */}
            <div className="bg-slate-900/80 border border-slate-800 rounded-xl p-4 overflow-x-auto">
              <h3 className="text-sm font-semibold text-slate-200 mb-3">Live Train Telemetry &amp; Platform Allocation</h3>
              <table className="w-full text-left text-xs">
                <thead>
                  <tr className="border-b border-slate-800 text-slate-400">
                    <th className="pb-2 font-medium">Train</th>
                    <th className="pb-2 font-medium">Category</th>
                    <th className="pb-2 font-medium">Current Route</th>
                    <th className="pb-2 font-medium">Platform</th>
                    <th className="pb-2 font-medium">Delay</th>
                    <th className="pb-2 font-medium">Status</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-800/60">
                  {trains.map((t) => (
                    <tr key={t.trainNumber} className="hover:bg-slate-800/30">
                      <td className="py-2.5 font-medium text-white">
                        {t.trainNumber} <span className="text-slate-400 font-normal ml-1">{t.trainName}</span>
                      </td>
                      <td className="py-2.5 text-slate-300">{t.category}</td>
                      <td className="py-2.5 text-slate-400 font-mono text-[11px]">{t.routeStations?.join(" → ")}</td>
                      <td className="py-2.5 text-slate-300">PF-{t.assignedPlatform}</td>
                      <td className="py-2.5 font-mono text-amber-300">{t.delayMinutes}m</td>
                      <td className="py-2.5">
                        <span
                          className={`px-2 py-0.5 rounded-full text-[10px] font-semibold ${
                            t.status === "HELD"
                              ? "bg-rose-500/20 text-rose-300 border border-rose-500/40"
                              : t.status === "REROUTED"
                              ? "bg-purple-500/20 text-purple-300 border border-purple-500/40"
                              : "bg-emerald-500/20 text-emerald-300 border border-emerald-500/40"
                          }`}
                        >
                          {t.status}
                        </span>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>

          {/* Right: Disruption Injector & Explainable Recovery Engine (4 cols) */}
          <div className="lg:col-span-4 flex flex-col gap-6">
            <div className="bg-slate-900/80 border border-slate-800 rounded-xl p-4">
              <h2 className="text-sm font-semibold text-white flex items-center gap-2 mb-3">
                <AlertTriangle className="h-4 w-4 text-rose-400" />
                What-If Disruption Simulator
              </h2>
              <div className="space-y-3 text-xs">
                <div className="grid grid-cols-2 gap-2">
                  <div>
                    <label className="block text-slate-400 mb-1">From Station</label>
                    <select
                      value={blockSource}
                      onChange={(e) => setBlockSource(e.target.value)}
                      className="w-full bg-slate-950 border border-slate-700 rounded-md px-2.5 py-1.5 text-slate-200"
                    >
                      {stations.map((s) => (
                        <option key={s.code} value={s.code}>
                          {s.code} - {s.name}
                        </option>
                      ))}
                    </select>
                  </div>
                  <div>
                    <label className="block text-slate-400 mb-1">To Station</label>
                    <select
                      value={blockDest}
                      onChange={(e) => setBlockDest(e.target.value)}
                      className="w-full bg-slate-950 border border-slate-700 rounded-md px-2.5 py-1.5 text-slate-200"
                    >
                      {stations.map((s) => (
                        <option key={s.code} value={s.code}>
                          {s.code} - {s.name}
                        </option>
                      ))}
                    </select>
                  </div>
                </div>

                <div>
                  <label className="block text-slate-400 mb-1">Incident Type</label>
                  <select
                    value={incidentType}
                    onChange={(e) => setIncidentType(e.target.value)}
                    className="w-full bg-slate-950 border border-slate-700 rounded-md px-2.5 py-1.5 text-slate-200"
                  >
                    <option value="TRACK_BLOCKAGE">Track Blockage (Critical)</option>
                    <option value="SIGNAL_FAILURE">Signal Failure</option>
                    <option value="TRAIN_BREAKDOWN">Train Breakdown</option>
                    <option value="WEATHER_DISRUPTION">Heavy Weather Disruption</option>
                  </select>
                </div>

                <button
                  onClick={handleInjectDisruption}
                  disabled={loadingAction}
                  className="w-full py-2 px-4 rounded-lg bg-rose-600 hover:bg-rose-500 text-white font-semibold flex items-center justify-center gap-2 transition shadow-lg shadow-rose-900/30"
                >
                  <Zap className="h-4 w-4" />
                  Inject Disruption &amp; Analyze
                </button>
              </div>
            </div>

            <div className="bg-slate-900/80 border border-slate-800 rounded-xl p-4 flex-1 flex flex-col">
              <h2 className="text-sm font-semibold text-white flex items-center gap-2 mb-3">
                <GitBranch className="h-4 w-4 text-cyan-400" />
                Automatic Recovery Engine
              </h2>

              {plans.length === 0 ? (
                <div className="flex-1 flex flex-col items-center justify-center text-center py-8 text-slate-500 text-xs">
                  <CheckCircle2 className="h-8 w-8 text-emerald-500/40 mb-2" />
                  <p>All corridors operational.</p>
                  <p className="mt-1">Inject a disruption to generate Dijkstra &amp; multi-objective recovery plans.</p>
                </div>
              ) : (
                <div className="space-y-3">
                  {plans.map((plan) => (
                    <div
                      key={plan.id}
                      onMouseEnter={() => setHoveredPlanRoute(plan.newRouteStations)}
                      onMouseLeave={() => setHoveredPlanRoute(null)}
                      className={`rounded-lg p-3.5 border transition cursor-pointer ${
                        plan.recommended
                          ? "bg-cyan-950/30 border-cyan-500/50 hover:border-cyan-400"
                          : "bg-slate-950/70 border-slate-800 hover:border-slate-600"
                      }`}
                    >
                      <div className="flex items-start justify-between gap-2">
                        <div>
                          <div className="flex items-center gap-2">
                            <span className="text-xs font-mono font-bold text-cyan-300">{plan.planCode}</span>
                            {plan.recommended && (
                              <span className="text-[10px] px-2 py-0.5 rounded-full bg-cyan-500/20 text-cyan-300 border border-cyan-500/40 font-semibold">
                                RECOMMENDED
                              </span>
                            )}
                            {plan.status === "EXECUTED" && (
                              <span className="text-[10px] px-2 py-0.5 rounded-full bg-emerald-500/20 text-emerald-300 border border-emerald-500/40 font-semibold">
                                EXECUTED
                              </span>
                            )}
                          </div>
                          <h3 className="text-sm font-semibold text-white mt-1">{plan.title}</h3>
                        </div>
                        <span className="text-xs font-mono font-bold text-amber-300">
                          {plan.estimatedDelayMinutes}m delay
                        </span>
                      </div>

                      <p className="text-xs text-slate-300 mt-2 leading-relaxed">{plan.explanation}</p>

                      <div className="flex items-center justify-between mt-3 pt-2.5 border-t border-slate-800/80">
                        <span className="text-[11px] text-slate-400">
                          Score: <strong className="text-slate-200">{plan.optimizationScore}/100</strong> · Affected: {plan.affectedTrainsCount}
                        </span>
                        {plan.status !== "EXECUTED" && (
                          <button
                            onClick={() => handleApprovePlan(plan.id)}
                            disabled={loadingAction}
                            className="px-3 py-1 rounded bg-cyan-600 hover:bg-cyan-500 text-white text-xs font-medium transition"
                          >
                            Approve &amp; Execute
                          </button>
                        )}
                      </div>
                    </div>
                  ))}
                </div>
              )}
            </div>
          </div>
        </main>
      )}

      {/* Conflicts & Platform Monitor Tab */}
      {activeTab === "conflicts" && (
        <main className="flex-1 px-6 pb-6">
          <div className="bg-slate-900/80 border border-slate-800 rounded-xl p-6">
            <h2 className="text-base font-semibold text-white mb-4 flex items-center gap-2">
              <Layers className="h-5 w-5 text-amber-400" />
              Smart Platform Allocation &amp; Cascading Conflict Monitor
            </h2>
            {conflicts.length === 0 ? (
              <div className="text-center py-12 text-slate-400 text-sm">
                <CheckCircle2 className="h-10 w-10 text-emerald-400/60 mx-auto mb-2" />
                No platform convergence or cascading headway conflicts detected.
              </div>
            ) : (
              <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
                {conflicts.map((c) => (
                  <div key={c.id} className="bg-slate-950 border border-slate-800 rounded-lg p-4 flex flex-col justify-between">
                    <div>
                      <div className="flex items-center justify-between">
                        <span className="text-xs font-mono font-bold text-amber-300">{c.type}</span>
                        <span className="text-[10px] px-2 py-0.5 rounded bg-rose-500/20 text-rose-300 border border-rose-500/40">
                          {c.severity}
                        </span>
                      </div>
                      <h3 className="text-sm font-semibold text-white mt-2">{c.location}</h3>
                      <p className="text-xs text-slate-300 mt-1">{c.description}</p>
                      <p className="text-xs text-cyan-300 mt-2">Suggested: {c.suggestedAction}</p>
                    </div>
                    {c.involvedTrains.length > 0 && (
                      <div className="mt-4 pt-3 border-t border-slate-800 flex justify-end">
                        <button
                          onClick={() => handleReassignPlatform(c.involvedTrains[0])}
                          className="px-3 py-1.5 rounded bg-amber-600 hover:bg-amber-500 text-white text-xs font-medium transition"
                        >
                          Reassign Platform for {c.involvedTrains[0]}
                        </button>
                      </div>
                    )}
                  </div>
                ))}
              </div>
            )}
          </div>
        </main>
      )}

      {/* Passenger Alerts & Portal Tab */}
      {activeTab === "passengers" && (
        <main className="flex-1 px-6 pb-6">
          <div className="bg-slate-900/80 border border-slate-800 rounded-xl p-6">
            <h2 className="text-base font-semibold text-white mb-4 flex items-center gap-2">
              <Bell className="h-5 w-5 text-cyan-400" />
              Live Passenger Notification &amp; Station Display Feed
            </h2>
            <div className="space-y-3">
              {trains.map((t) => (
                <div key={t.trainNumber} className="bg-slate-950 border border-slate-800 rounded-lg p-4 flex items-center justify-between">
                  <div>
                    <div className="flex items-center gap-2">
                      <span className="font-mono font-bold text-cyan-300 text-sm">{t.trainNumber}</span>
                      <span className="font-semibold text-white text-sm">{t.trainName}</span>
                    </div>
                    <p className="text-xs text-slate-400 mt-1">
                      Route: {t.routeStations?.join(" → ")} · Expected Platform: PF-{t.assignedPlatform}
                    </p>
                  </div>
                  <div className="text-right">
                    <span
                      className={`px-2.5 py-1 rounded-full text-xs font-semibold ${
                        t.status === "HELD"
                          ? "bg-rose-500/20 text-rose-300"
                          : t.status === "REROUTED"
                          ? "bg-purple-500/20 text-purple-300"
                          : "bg-emerald-500/20 text-emerald-300"
                      }`}
                    >
                      {t.status === "REROUTED"
                        ? "DIVERTED VIA ALTERNATE CORRIDOR"
                        : t.status === "HELD"
                        ? `DELAYED (${t.delayMinutes}m) - TRACK CLEARANCE PENDING`
                        : "RUNNING ON SCHEDULE"}
                    </span>
                  </div>
                </div>
              ))}
            </div>
          </div>
        </main>
      )}

      {/* Analytics Tab */}
      {activeTab === "analytics" && (
        <main className="flex-1 px-6 pb-6">
          <div className="bg-slate-900/80 border border-slate-800 rounded-xl p-6">
            <h2 className="text-base font-semibold text-white mb-4 flex items-center gap-2">
              <BarChart3 className="h-5 w-5 text-cyan-400" />
              Corridor Performance &amp; Delay Analytics
            </h2>
            <div className="grid grid-cols-1 md:grid-cols-3 gap-6">
              <div className="bg-slate-950 border border-slate-800 rounded-lg p-5">
                <p className="text-xs text-slate-400">Network Punctuality</p>
                <p className="text-3xl font-bold text-emerald-400 mt-2">{analytics?.onTimePercentage ?? 100}%</p>
                <p className="text-xs text-slate-500 mt-1">{analytics?.onTimeCount ?? 0} of {analytics?.totalTrains ?? 0} trains on time</p>
              </div>
              <div className="bg-slate-950 border border-slate-800 rounded-lg p-5">
                <p className="text-xs text-slate-400">Peak Train Delay</p>
                <p className="text-3xl font-bold text-rose-400 mt-2">{analytics?.maxDelayMinutes ?? 0} min</p>
                <p className="text-xs text-slate-500 mt-1">Average delay: {analytics?.avgDelayMinutes ?? 0} min</p>
              </div>
              <div className="bg-slate-950 border border-slate-800 rounded-lg p-5">
                <p className="text-xs text-slate-400">Total Incidents Logged</p>
                <p className="text-3xl font-bold text-cyan-300 mt-2">{incidents.length}</p>
                <p className="text-xs text-slate-500 mt-1">Resolved: {incidents.filter((i) => i.status === "RESOLVED").length}</p>
              </div>
            </div>
          </div>
        </main>
      )}
    </div>
  );
}
