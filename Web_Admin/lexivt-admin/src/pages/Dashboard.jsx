import { useState, useEffect } from "react";
import { useNavigate } from "react-router-dom";
import { Users, BookOpen, CheckCircle2, AlertTriangle, BrainCircuit, Sparkles, Award, Cpu, ArrowRight } from "lucide-react";
import { adminFetch } from "../utils/adminApi";

export default function Dashboard() {
  const navigate = useNavigate();
  const [data, setData] = useState({
    totalVocab: 0,
    totalUsers: 0,
    totalQuizzes: 0,
    avgRecentAccuracy: 0,
    quizActivity7Days: [],
    vocabByCategory: [],
    topStudents: [],
  });
  const [xai, setXai] = useState({
    serviceOnline: false,
    atRiskCount: 0,
    avgPredictedAccuracy: 0,
    students: [],
  });
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    fetchDashboardData();
  }, []);

  const fetchDashboardData = async () => {
    setLoading(true);
    try {
      const [dashRes, xaiRes] = await Promise.all([
        adminFetch("/api/stats/dashboard"),
        adminFetch("/api/stats/xai-analytics").catch(() => null),
      ]);
      if (dashRes.ok) {
        const d = await dashRes.json();
        setData({
          totalVocab: d.totalVocab || 0,
          totalUsers: d.totalUsers || 0,
          totalQuizzes: d.totalQuizzes || 0,
          avgRecentAccuracy: d.avgRecentAccuracy || 0,
          quizActivity7Days: d.quizActivity7Days || [],
          vocabByCategory: d.vocabByCategory || [],
          topStudents: d.topStudents || [],
        });
      }
      if (xaiRes && xaiRes.ok) {
        const x = await xaiRes.json();
        setXai({
          serviceOnline: Boolean(x?.serviceOnline),
          atRiskCount: x?.summary?.atRiskCount || 0,
          avgPredictedAccuracy: x?.summary?.avgPredictedAccuracy || 0,
          students: x?.atRiskStudents || [],
        });
      }
    } catch (e) {
      console.error("Lỗi tải Dashboard:", e);
    } finally {
      setLoading(false);
    }
  };

  const days = data.quizActivity7Days.length
    ? data.quizActivity7Days
    : ["T2", "T3", "T4", "T5", "T6", "T7", "CN"].map((label) => ({ label, count: 0 }));
  const maxQuiz = Math.max(1, ...days.map((d) => d.count));

  const highCount = xai.students.filter((s) => s.risk_level === "Cao").length;
  const medCount = xai.students.filter((s) => s.risk_level === "Trung bình").length;
  const lowCount = Math.max(0, xai.students.length - highCount - medCount);
  const donutTotal = Math.max(1, highCount + medCount + lowCount);
  const lowPct = (lowCount / donutTotal) * 100;
  const medPct = (medCount / donutTotal) * 100;
  const highPct = (highCount / donutTotal) * 100;

  const svgW = 560, svgH = 190, padX = 28, padY = 22;
  const pts = days.map((d, i) => ({
    x: padX + (i * (svgW - padX * 2)) / Math.max(1, days.length - 1),
    y: svgH - padY - (d.count / maxQuiz) * (svgH - padY * 2),
    ...d,
  }));
  const linePath = pts.map((p, i) => `${i === 0 ? "M" : "L"} ${p.x} ${p.y}`).join(" ");
  const areaPath = pts.length ? `${linePath} L ${pts[pts.length - 1].x} ${svgH - padY} L ${pts[0].x} ${svgH - padY} Z` : "";

  const kpis = [
    { label: "Tổng học viên", value: data.totalUsers.toLocaleString(), delta: "Đang học", sub: "MongoDB", icon: Users, iconCls: "bg-[#EFF6FF] text-[#2563EB]", deltaCls: "text-[#10B981]" },
    { label: "Kho từ vựng", value: data.totalVocab.toLocaleString(), delta: `${data.vocabByCategory.length || 5} chủ đề`, sub: "TOEIC", icon: BookOpen, iconCls: "bg-[#EFF6FF] text-[#2563EB]", deltaCls: "text-[#2563EB]" },
    { label: "Lượt làm Quiz", value: data.totalQuizzes.toLocaleString(), delta: "Toàn hệ thống", sub: "History", icon: CheckCircle2, iconCls: "bg-[#EFF6FF] text-[#2563EB]", deltaCls: "text-[#10B981]" },
    { label: "Độ chính xác 7 ngày", value: `${data.avgRecentAccuracy}%`, delta: "TB Quiz", sub: "Thực tế", icon: Award, iconCls: "bg-[#EFF6FF] text-[#2563EB]", deltaCls: "text-[#10B981]" },
    { label: "Học viên rủi ro cao", value: String(xai.atRiskCount), delta: "Cần chú ý", sub: "<45% dự kiến", icon: AlertTriangle, iconCls: "bg-red-50 text-[#EF4444]", deltaCls: "text-[#EF4444]" },
    { label: "ROC-AUC Model AI", value: "0.7523", delta: xai.serviceOnline ? "Online" : "Fallback", sub: "XGBoost v2", icon: Cpu, iconCls: "bg-[#EFF6FF] text-[#2563EB]", deltaCls: xai.serviceOnline ? "text-[#10B981]" : "text-[#F59E0B]" },
  ];

  return (
    <div className="space-y-6">
      {/* Welcome Banner (Exact EduInsight Top-to-Bottom Blue Gradient) */}
      <div className="primary-gradient rounded-[16px] p-6 lg:p-7 text-white shadow-[0_12px_30px_-8px_rgba(37,99,235,0.32)] relative overflow-hidden flex flex-col md:flex-row md:items-center md:justify-between gap-4">
        <div className="relative z-10">
          <div className="inline-flex items-center gap-1.5 text-[11px] font-semibold tracking-wider uppercase bg-white/15 px-3 py-1 rounded-full mb-2.5 border border-white/20">
            <Sparkles size={13} />
            Tổng quan học vụ · LexiVT EdTech XAI
          </div>
          <h1 className="text-[28px] lg:text-[32px] font-extrabold tracking-tight leading-tight">
            Chào mừng trở lại, Admin!
          </h1>
          <p className="text-sm text-blue-100 mt-1 max-w-xl">
            Theo dõi kết quả học tập và khám phá các phân tích minh bạch từ Explainable AI trên toàn hệ thống.
          </p>
        </div>
        <button
          onClick={() => navigate("/xai-analytics")}
          className="relative z-10 self-start md:self-center px-4 py-2.5 rounded-[10px] bg-white text-[#2563EB] hover:bg-blue-50 font-semibold text-xs shadow-sm flex items-center gap-2 transition-transform hover:-translate-y-0.5"
        >
          <BrainCircuit size={16} />
          Khám phá Dashboard XAI
        </button>
        <svg className="hidden md:block absolute right-6 top-1/2 -translate-y-1/2 w-36 h-36 opacity-20 pointer-events-none" viewBox="0 0 120 120" fill="none">
          <circle cx="60" cy="60" r="46" stroke="white" strokeWidth="1.5" />
          <circle cx="60" cy="60" r="32" stroke="white" strokeWidth="1" strokeDasharray="4 4" />
          <path d="M26 74 L44 58 L60 66 L78 42 L94 50" stroke="white" strokeWidth="3" strokeLinecap="round" strokeLinejoin="round" />
        </svg>
      </div>

      {/* 6 Overview KPI Cards */}
      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-6 gap-4">
        {kpis.map((c) => {
          const Icon = c.icon;
          return (
            <div key={c.label} className="soft-card soft-card-hover p-4 flex flex-col justify-between">
              <div className="flex items-center justify-between mb-3">
                <span className="text-xs font-medium text-[#64748B]">{c.label}</span>
                <div className={`w-8 h-8 rounded-lg flex items-center justify-center ${c.iconCls}`}>
                  <Icon size={16} />
                </div>
              </div>
              <div className="text-[28px] font-extrabold text-[#0F172A] leading-none tracking-tight">
                {loading ? "—" : c.value}
              </div>
              <div className="mt-2.5 flex items-center justify-between text-[11px]">
                <span className={`font-semibold ${c.deltaCls}`}>{c.delta}</span>
                <span className="text-[#64748B]">{c.sub}</span>
              </div>
            </div>
          );
        })}
      </div>

      {/* Charts Row: Area Line + Donut Risk */}
      <div className="grid grid-cols-1 lg:grid-cols-12 gap-6">
        <div className="lg:col-span-8 soft-card p-6">
          <div className="flex items-center justify-between mb-4">
            <div>
              <h2 className="text-[18px] font-bold text-[#0F172A]">Tổng quan hoạt động Quiz 7 ngày</h2>
              <p className="text-xs text-[#64748B] mt-0.5">Số lượt hoàn thành bài luyện tập trên toàn hệ thống</p>
            </div>
            <span className="text-[11px] font-semibold text-[#2563EB] bg-[#EFF6FF] px-2.5 py-1 rounded-full">
              Dữ liệu thực MongoDB
            </span>
          </div>
          <svg viewBox={`0 0 ${svgW} ${svgH + 24}`} className="w-full h-56">
            <defs>
              <linearGradient id="dashArea" x1="0" y1="0" x2="0" y2="1">
                <stop offset="0%" stopColor="#2563EB" stopOpacity="0.22" />
                <stop offset="100%" stopColor="#2563EB" stopOpacity="0.0" />
              </linearGradient>
            </defs>
            {[0, 0.25, 0.5, 0.75, 1].map((r) => (
              <line key={r} x1={padX} y1={padY + r * (svgH - padY * 2)} x2={svgW - padX} y2={padY + r * (svgH - padY * 2)} stroke="#F1F5F9" strokeWidth="1" />
            ))}
            {areaPath && <path d={areaPath} fill="url(#dashArea)" />}
            {linePath && <path d={linePath} fill="none" stroke="#2563EB" strokeWidth="2.8" strokeLinecap="round" strokeLinejoin="round" />}
            {pts.map((p) => (
              <g key={p.label}>
                <circle cx={p.x} cy={p.y} r="4.5" fill="#FFFFFF" stroke="#2563EB" strokeWidth="2.5" />
                {p.count > 0 && <text x={p.x} y={p.y - 10} textAnchor="middle" fontSize="11" fontWeight="700" fill="#2563EB">{p.count}</text>}
                <text x={p.x} y={svgH + 10} textAnchor="middle" fontSize="11" fill="#64748B">{p.label}</text>
              </g>
            ))}
          </svg>
        </div>

        <div className="lg:col-span-4 soft-card p-6 flex flex-col justify-between">
          <div>
            <h2 className="text-[18px] font-bold text-[#0F172A]">Phân bố rủi ro học viên</h2>
            <p className="text-xs text-[#64748B] mt-0.5">Phân nhóm rủi ro học tập theo XGBoost</p>
          </div>
          <div className="relative flex items-center justify-center my-4">
            <svg viewBox="0 0 120 120" className="w-44 h-44 -rotate-90">
              <circle cx="60" cy="60" r="44" fill="none" stroke="#F1F5F9" strokeWidth="14" />
              {xai.students.length > 0 && (
                <>
                  <circle cx="60" cy="60" r="44" fill="none" stroke="#2563EB" strokeWidth="14" strokeDasharray={`${lowPct * 2.765} 276.5`} />
                  <circle cx="60" cy="60" r="44" fill="none" stroke="#F59E0B" strokeWidth="14" strokeDasharray={`${medPct * 2.765} 276.5`} strokeDashoffset={`${-lowPct * 2.765}`} />
                  <circle cx="60" cy="60" r="44" fill="none" stroke="#EF4444" strokeWidth="14" strokeDasharray={`${highPct * 2.765} 276.5`} strokeDashoffset={`${-(lowPct + medPct) * 2.765}`} />
                </>
              )}
            </svg>
            <div className="absolute inset-0 flex flex-col items-center justify-center">
              <span className="text-2xl font-extrabold text-[#0F172A]">{data.totalUsers}</span>
              <span className="text-[11px] text-[#64748B]">Học viên</span>
            </div>
          </div>
          <div className="flex items-center justify-center gap-4 text-xs text-[#64748B]">
            <span className="flex items-center gap-1.5"><span className="w-2.5 h-2.5 rounded-full bg-[#2563EB]" />Thấp ({lowCount})</span>
            <span className="flex items-center gap-1.5"><span className="w-2.5 h-2.5 rounded-full bg-[#F59E0B]" />TB ({medCount})</span>
            <span className="flex items-center gap-1.5"><span className="w-2.5 h-2.5 rounded-full bg-[#EF4444]" />Cao ({highCount})</span>
          </div>
        </div>
      </div>

      {/* AI-Powered Insights Glow Card */}
      <div className="ai-glow-card rounded-[16px] p-6 flex flex-col lg:flex-row lg:items-center justify-between gap-5">
        <div className="flex items-start gap-4">
          <div className="w-11 h-11 rounded-xl primary-gradient text-white flex items-center justify-center shrink-0 shadow-[0_8px_20px_-4px_rgba(37,99,235,0.4)]">
            <Sparkles size={20} />
          </div>
          <div>
            <div className="flex items-center gap-2">
              <h3 className="text-base font-bold text-[#2563EB]">AI-Powered Insights (SHAP)</h3>
              <span className="text-[11px] font-semibold px-2 py-0.5 rounded-full bg-white text-[#2563EB] border border-blue-200">
                {xai.serviceOnline ? "Realtime XGBoost" : "Chế độ dự phòng"}
              </span>
            </div>
            <p className="text-sm text-[#0F172A] mt-1">
              {xai.serviceOnline
                ? `Hệ thống XAI đang theo dõi ${xai.students.length} học viên (xác suất làm đúng TB ${xai.avgPredictedAccuracy}%). Hiện phát hiện ${xai.atRiskCount} học viên nhóm Rủi ro Cao cần hỗ trợ sớm.`
                : "Dịch vụ Predictive AI (FastAPI cổng 8000) chưa chạy. Hãy khởi động Docker/Uvicorn để nạp dự đoán SHAP realtime."}
            </p>
            <p className="text-[11px] text-[#64748B] mt-1">
              Lưu ý Responsible AI: Gợi ý từ AI hỗ trợ giảng viên ra quyết định dựa trên tương quan thống kê, không thay thế đánh giá con người.
            </p>
          </div>
        </div>
        <button
          onClick={() => navigate("/xai-analytics")}
          className="shrink-0 px-5 py-2.5 rounded-[10px] bg-[#2563EB] hover:bg-blue-700 text-white text-xs font-semibold flex items-center gap-2 shadow-[0_8px_18px_-4px_rgba(37,99,235,0.4)]"
        >
          Xem giải thích XAI <ArrowRight size={14} />
        </button>
      </div>

      {/* Students Requiring Attention Table */}
      <div className="soft-card overflow-hidden">
        <div className="p-5 border-b border-[#E2E8F0] flex items-center justify-between">
          <div>
            <h2 className="text-[18px] font-bold text-[#0F172A]">Học viên cần hỗ trợ sớm</h2>
            <p className="text-xs text-[#64748B] mt-0.5">Ưu tiên theo xác suất làm đúng dự kiến từ XGBoost</p>
          </div>
          <button onClick={() => navigate("/xai-analytics")} className="text-xs font-semibold text-[#2563EB] hover:underline">
            Xem bảng XAI đầy đủ →
          </button>
        </div>
        <div className="overflow-x-auto">
          <table className="w-full text-left border-collapse text-sm">
            <thead>
              <tr className="bg-[#F8FAFC] text-[#64748B] text-[11px] uppercase tracking-wider border-b border-[#E2E8F0]">
                <th className="py-3 px-4 font-semibold">Học viên</th>
                <th className="py-3 px-4 font-semibold">Xác suất dự kiến</th>
                <th className="py-3 px-4 font-semibold">Mức rủi ro</th>
                <th className="py-3 px-4 font-semibold">Nguyên nhân SHAP hàng đầu</th>
                <th className="py-3 px-4 font-semibold text-right">Thao tác</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-[#E2E8F0]">
              {xai.students.length > 0 ? (
                xai.students.slice(0, 5).map((st) => (
                  <tr key={st.user_id} className="hover:bg-[#EFF6FF]/40 transition-colors">
                    <td className="py-3.5 px-4">
                      <div className="font-semibold text-[#0F172A]">{st.name}</div>
                      <div className="text-xs text-[#64748B]">{st.email}</div>
                    </td>
                    <td className="py-3.5 px-4 font-bold text-[#0F172A]">{st.predicted_accuracy}%</td>
                    <td className="py-3.5 px-4">
                      <span className={`inline-flex items-center gap-1.5 px-2.5 py-1 rounded-full text-xs font-semibold border ${
                        st.risk_level === "Cao" ? "bg-red-50 text-[#EF4444] border-red-200" : st.risk_level === "Trung bình" ? "bg-amber-50 text-amber-700 border-amber-200" : "bg-emerald-50 text-emerald-700 border-emerald-200"
                      }`}>
                        {st.risk_level}
                      </span>
                    </td>
                    <td className="py-3.5 px-4 text-xs text-[#64748B]">{st.top_risk_driver}</td>
                    <td className="py-3.5 px-4 text-right">
                      <button
                        onClick={() => navigate(`/xai-analytics?student=${st.user_id}`)}
                        className="px-3 py-1.5 rounded-[10px] bg-[#EFF6FF] hover:bg-[#2563EB] text-[#2563EB] hover:text-white text-xs font-semibold transition-colors"
                      >
                        Xem phân tích
                      </button>
                    </td>
                  </tr>
                ))
              ) : (
                <tr>
                  <td colSpan="5" className="p-8 text-center text-xs text-[#64748B]">
                    Chưa có dữ liệu rủi ro realtime — hãy bật Predictive AI (cổng 8000) để tự động chấm điểm học viên.
                  </td>
                </tr>
              )}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  );
}
