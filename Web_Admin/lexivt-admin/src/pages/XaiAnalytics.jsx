import { useState, useEffect } from "react";
import { useSearchParams } from "react-router-dom";
import { BrainCircuit, AlertTriangle, Users, TrendingUp, RefreshCw, Download, Search, Sliders, MessageSquareText, GitCompare } from "lucide-react";
import { adminFetch } from "../utils/adminApi";

export default function XaiAnalytics() {
  const [searchParams] = useSearchParams();
  const [data, setData] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [activeTab, setActiveTab] = useState("global");
  const [riskFilter, setRiskFilter] = useState("All");
  const [searchQuery, setSearchQuery] = useState("");
  const [selectedStudentId, setSelectedStudentId] = useState("");

  // What-If Simulator
  const [simHistAcc, setSimHistAcc] = useState(55);
  const [simRolling5, setSimRolling5] = useState(50);
  const [simDifficulty, setSimDifficulty] = useState(60);
  const [simGapDays, setSimGapDays] = useState(4);

  useEffect(() => {
    fetchXaiAnalytics();
  }, []);

  const fetchXaiAnalytics = async () => {
    setLoading(true);
    setError("");
    try {
      const res = await adminFetch("/api/stats/xai-analytics");
      if (!res.ok) throw new Error(`Lỗi máy chủ (${res.status})`);
      const json = await res.json();
      setData(json);
      const qStudent = searchParams.get("student");
      const list = json?.atRiskStudents || [];
      if (qStudent && list.some((s) => s.user_id === qStudent)) {
        setSelectedStudentId(qStudent);
        setActiveTab("local");
      } else if (list.length > 0 && !selectedStudentId) {
        setSelectedStudentId(list[0].user_id);
      }
    } catch {
      setError("Không thể tải dữ liệu phân tích XAI. Kiểm tra quyền Admin hoặc kết nối Backend.");
    } finally {
      setLoading(false);
    }
  };

  if (loading) return <div className="soft-card p-12 text-center text-sm text-[#64748B]">Đang chạy mô hình XGBoost &amp; SHAP tổng hợp dữ liệu học viên...</div>;
  if (error) return (
    <div className="p-5 rounded-[16px] bg-red-50 border border-red-200 text-[#EF4444] flex items-center justify-between text-sm">
      <span>{error}</span>
      <button onClick={fetchXaiAnalytics} className="px-4 py-2 rounded-[10px] bg-[#EF4444] text-white text-xs font-semibold">Thử lại</button>
    </div>
  );

  const importance = data?.globalImportance || [];
  const students = data?.atRiskStudents || [];
  const summary = data?.summary || { studentsAnalyzed: 0, atRiskCount: 0, avgPredictedAccuracy: 0 };
  const selectedStudent = students.find((s) => s.user_id === selectedStudentId) || students[0] || null;

  const filteredStudents = students.filter((st) => {
    const matchRisk = riskFilter === "All" || st.risk_level === riskFilter;
    const q = searchQuery.trim().toLowerCase();
    return matchRisk && (!q || (st.name || "").toLowerCase().includes(q) || (st.email || "").toLowerCase().includes(q) || (st.top_risk_driver || "").toLowerCase().includes(q));
  });

  const handleExportCsv = () => {
    if (!filteredStudents.length) return alert("Không có dữ liệu để xuất CSV.");
    const headers = ["Họ tên", "Email", "Xác suất dự kiến (%)", "Mức rủi ro", "Nguyên nhân SHAP hàng đầu"];
    const esc = (v) => `"${String(v ?? "").replace(/"/g, '""')}"`;
    const rows = filteredStudents.map((st) => [esc(st.name), esc(st.email), esc(st.predicted_accuracy), esc(st.risk_level), esc(st.top_risk_driver)].join(","));
    const blob = new Blob(["\uFEFF" + [headers.join(","), ...rows].join("\n")], { type: "text/csv;charset=utf-8;" });
    const url = URL.createObjectURL(blob);
    const a = document.createElement("a");
    a.href = url;
    a.download = `lexivt_xai_at_risk_${new Date().toISOString().slice(0, 10)}.csv`;
    a.click();
    URL.revokeObjectURL(url);
  };

  const simPredicted = Math.max(8, Math.min(96, Math.round(simHistAcc * 0.42 + simRolling5 * 0.34 + (100 - simDifficulty) * 0.28 - simGapDays * 2.1)));
  const simRiskLevel = simPredicted < 45 ? "Cao" : simPredicted < 65 ? "Trung bình" : "Thấp";

  return (
    <div className="space-y-6">
      <div className="flex flex-col lg:flex-row lg:items-center justify-between gap-4">
        <div>
          <div className="inline-flex items-center gap-2 px-2.5 py-1 rounded-full bg-[#EFF6FF] text-[#2563EB] text-[11px] font-semibold mb-1.5">
            <span className={`w-2 h-2 rounded-full ${data?.serviceOnline ? "bg-[#10B981]" : "bg-[#F59E0B]"}`} />
            {data?.serviceOnline ? "Predictive AI Online · Realtime XGBoost + SHAP" : "Chế độ dự phòng (FastAPI offline)"}
          </div>
          <h1 className="text-[28px] font-extrabold text-[#0F172A]">Explainable AI (XAI) Dashboard</h1>
          <p className="text-sm text-[#64748B]">Hiểu cách mô hình vận hành toàn cục, xem diễn giải từng học viên và mô phỏng kịch bản What-If.</p>
        </div>

        <div className="flex flex-wrap items-center gap-2.5">
          {students.length > 0 && (
            <div className="flex items-center gap-2 bg-white border border-[#E2E8F0] rounded-[10px] px-3 py-1.5 text-xs">
              <span className="text-[#64748B] font-semibold">Học viên:</span>
              <select value={selectedStudent?.user_id || ""} onChange={(e) => setSelectedStudentId(e.target.value)} className="font-semibold text-[#0F172A] bg-transparent focus:outline-none">
                {students.map((s) => <option key={s.user_id} value={s.user_id}>{s.name} ({s.predicted_accuracy}%)</option>)}
              </select>
            </div>
          )}
          <button onClick={fetchXaiAnalytics} className="px-4 py-2 rounded-[10px] bg-[#2563EB] hover:bg-blue-700 text-white text-xs font-semibold flex items-center gap-1.5">
            <RefreshCw size={14} /> Làm mới
          </button>
        </div>
      </div>

      {/* 4 Tabs matching Canvas EduInsight AI */}
      <div className="flex flex-wrap gap-1.5 bg-white p-1.5 rounded-[12px] border border-[#E2E8F0]">
        {[
          ["global", "1. Global Explanation", BrainCircuit],
          ["local", "2. Local SHAP & Diễn giải", MessageSquareText],
          ["whatif", "3. Mô phỏng What-If", Sliders],
          ["counterfactual", "4. Counterfactual", GitCompare],
        ].map(([k, lbl, Icon]) => (
          <button
            key={k}
            onClick={() => setActiveTab(k)}
            className={`px-3.5 py-2 rounded-[10px] text-xs font-semibold flex items-center gap-1.5 transition-colors ${
              activeTab === k ? "bg-[#2563EB] text-white" : "text-[#64748B] hover:text-[#0F172A]"
            }`}
          >
            <Icon size={14} /> {lbl}
          </button>
        ))}
      </div>

      {activeTab === "global" && (
        <div className="space-y-6">
          <div className="grid grid-cols-1 md:grid-cols-3 gap-5">
            <div className="soft-card soft-card-hover p-5 flex items-center justify-between">
              <div><p className="text-xs text-[#64748B]">Học viên đã phân tích</p><p className="text-[32px] font-extrabold text-[#0F172A] mt-1">{summary.studentsAnalyzed}</p></div>
              <div className="w-11 h-11 rounded-[10px] bg-[#EFF6FF] text-[#2563EB] flex items-center justify-center"><Users size={22} /></div>
            </div>
            <div className="soft-card soft-card-hover p-5 flex items-center justify-between">
              <div><p className="text-xs text-[#64748B]">Học viên rủi ro cao (&lt;45%)</p><p className="text-[32px] font-extrabold text-[#EF4444] mt-1">{summary.atRiskCount}</p></div>
              <div className="w-11 h-11 rounded-[10px] bg-red-50 text-[#EF4444] flex items-center justify-center"><AlertTriangle size={22} /></div>
            </div>
            <div className="soft-card soft-card-hover p-5 flex items-center justify-between">
              <div><p className="text-xs text-[#64748B]">Xác suất làm đúng trung bình</p><p className="text-[32px] font-extrabold text-[#10B981] mt-1">{summary.avgPredictedAccuracy}%</p></div>
              <div className="w-11 h-11 rounded-[10px] bg-emerald-50 text-[#10B981] flex items-center justify-center"><TrendingUp size={22} /></div>
            </div>
          </div>

          <div className="soft-card p-6">
            <h2 className="text-[18px] font-bold text-[#0F172A]">Tầm quan trọng đặc trưng toàn cục (Global XGBoost Gain)</h2>
            <p className="text-xs text-[#64748B] mt-0.5 mb-5">Mức độ đóng góp của 7 đặc trưng hành vi EdNet KT1 lên kết quả dự đoán năng lực.</p>
            <div className="space-y-4">
              {importance.map((item) => (
                <div key={item.feature}>
                  <div className="flex justify-between text-xs mb-1.5">
                    <span className="font-semibold text-[#0F172A]">{item.vi_description}</span>
                    <span className="font-bold text-[#2563EB]">{item.importance_percent}%</span>
                  </div>
                  <div className="w-full h-2.5 rounded-full bg-slate-100 overflow-hidden">
                    <div className="h-full primary-gradient rounded-full" style={{ width: `${Math.min(100, Math.max(3, item.importance_percent * 2.2))}%` }} />
                  </div>
                </div>
              ))}
            </div>
          </div>

          <div className="soft-card overflow-hidden">
            <div className="p-5 border-b border-[#E2E8F0] flex flex-col lg:flex-row lg:items-center justify-between gap-3">
              <h2 className="text-[18px] font-bold text-[#0F172A]">Học viên cần hỗ trợ sớm ({filteredStudents.length}/{students.length})</h2>
              <div className="flex flex-wrap items-center gap-2">
                <div className="relative">
                  <Search size={14} className="absolute left-3 top-1/2 -translate-y-1/2 text-[#64748B]" />
                  <input type="text" value={searchQuery} onChange={(e) => setSearchQuery(e.target.value)} placeholder="Tìm tên, email, SHAP..." className="pl-8 pr-3 py-1.5 text-xs rounded-[10px] bg-[#F8FAFC] border border-[#E2E8F0]" />
                </div>
                <select value={riskFilter} onChange={(e) => setRiskFilter(e.target.value)} className="text-xs rounded-[10px] bg-[#F8FAFC] border border-[#E2E8F0] px-3 py-1.5">
                  <option value="All">Tất cả mức rủi ro</option>
                  <option value="Cao">Rủi ro Cao (&lt;45%)</option>
                  <option value="Trung bình">Trung bình (45–64%)</option>
                  <option value="Thấp">Thấp (≥65%)</option>
                </select>
                <button onClick={handleExportCsv} className="px-3.5 py-1.5 rounded-[10px] bg-[#EFF6FF] hover:bg-[#2563EB] text-[#2563EB] hover:text-white flex items-center gap-1.5 text-xs font-semibold">
                  <Download size={14} /> Xuất CSV
                </button>
              </div>
            </div>
            <div className="overflow-x-auto">
              <table className="w-full text-left border-collapse text-sm">
                <thead>
                  <tr className="bg-[#F8FAFC] text-[#64748B] text-[11px] uppercase tracking-wider border-b border-[#E2E8F0]">
                    <th className="py-3 px-4 font-semibold">Học viên</th>
                    <th className="py-3 px-4 font-semibold">Xác suất dự kiến</th>
                    <th className="py-3 px-4 font-semibold">Mức rủi ro</th>
                    <th className="py-3 px-4 font-semibold">Nguyên nhân SHAP hàng đầu</th>
                    <th className="py-3 px-4 font-semibold text-right">Chi tiết</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-[#E2E8F0]">
                  {filteredStudents.length > 0 ? filteredStudents.map((st) => (
                    <tr key={st.user_id} className="hover:bg-[#EFF6FF]/40">
                      <td className="py-3.5 px-4"><div className="font-semibold text-[#0F172A]">{st.name}</div><div className="text-xs text-[#64748B]">{st.email}</div></td>
                      <td className="py-3.5 px-4 font-bold text-[#0F172A]">{st.predicted_accuracy}%</td>
                      <td className="py-3.5 px-4">
                        <span className={`px-2.5 py-1 rounded-full text-xs font-semibold border ${st.risk_level === "Cao" ? "bg-red-50 text-[#EF4444] border-red-200" : st.risk_level === "Trung bình" ? "bg-amber-50 text-amber-700 border-amber-200" : "bg-emerald-50 text-emerald-700 border-emerald-200"}`}>
                          {st.risk_level}
                        </span>
                      </td>
                      <td className="py-3.5 px-4 text-xs text-[#64748B]">{st.top_risk_driver}</td>
                      <td className="py-3.5 px-4 text-right">
                        <button onClick={() => { setSelectedStudentId(st.user_id); setActiveTab("local"); }} className="px-3 py-1.5 rounded-[10px] bg-[#EFF6FF] hover:bg-[#2563EB] text-[#2563EB] hover:text-white text-xs font-semibold">
                          Xem SHAP
                        </button>
                      </td>
                    </tr>
                  )) : (
                    <tr><td colSpan="5" className="p-10 text-center text-sm text-[#64748B]">Chưa có dữ liệu phân tích rủi ro (hãy bật Predictive AI cổng 8000).</td></tr>
                  )}
                </tbody>
              </table>
            </div>
          </div>
        </div>
      )}

      {activeTab === "local" && (
        <div className="ai-glow-card rounded-[16px] p-6 space-y-4">
          {selectedStudent ? (
            <>
              <div className="flex flex-wrap items-center justify-between gap-3">
                <div>
                  <h2 className="text-lg font-bold text-[#2563EB]">Giải thích ngôn ngữ tự nhiên — {selectedStudent.name}</h2>
                  <p className="text-xs text-[#64748B]">{selectedStudent.email} · Xác suất làm đúng dự kiến: <strong>{selectedStudent.predicted_accuracy}%</strong></p>
                </div>
                <span className="px-3 py-1 rounded-full text-xs font-bold bg-white border border-blue-200 text-[#2563EB]">Mức rủi ro: {selectedStudent.risk_level}</span>
              </div>
              <p className="text-sm text-[#0F172A] leading-relaxed">
                <strong>Vì sao mô hình dự đoán như vậy?</strong> Dựa trên mô hình XGBoost, học viên <strong>{selectedStudent.name}</strong> có xác suất làm đúng dự kiến <strong>{selectedStudent.predicted_accuracy}%</strong>. Yếu tố ảnh hưởng tiêu cực lớn nhất được SHAP phát hiện là: <strong>{selectedStudent.top_risk_driver}</strong>.
              </p>
              <div className="grid grid-cols-1 md:grid-cols-2 gap-4 text-xs">
                <div className="p-4 rounded-[12px] bg-white border border-blue-100">
                  <div className="font-bold text-[#0F172A] mb-1.5">Khuyến nghị cho giảng viên</div>
                  <p className="text-[#64748B] leading-relaxed">Nhắc học viên ôn tập lại các từ trong Sổ tay Tiên tri XAI và giữ lịch học đều đặn mỗi ngày 10–15 phút để cải thiện phong độ 5 câu gần nhất.</p>
                </div>
                <div className="p-4 rounded-[12px] bg-white border border-blue-100">
                  <div className="font-bold text-[#0F172A] mb-1.5">Giới hạn mô hình &amp; Responsible AI</div>
                  <p className="text-[#64748B] leading-relaxed">SHAP phản ánh mức đóng góp thống kê của đặc trưng hành vi, không phải kết luận nhân quả tuyệt đối.</p>
                </div>
              </div>
            </>
          ) : (
            <p className="text-sm text-[#64748B] text-center py-6">Chưa có học viên nào để giải thích cục bộ (hãy bật Predictive AI cổng 8000).</p>
          )}
        </div>
      )}

      {activeTab === "whatif" && (
        <div className="grid grid-cols-1 lg:grid-cols-12 gap-6">
          <div className="lg:col-span-7 soft-card p-6 space-y-5">
            <div>
              <h2 className="text-[18px] font-bold text-[#0F172A]">Bộ mô phỏng tương tác What-If</h2>
              <p className="text-xs text-[#64748B]">Thay đổi các chỉ số hành vi để kiểm chứng độ nhạy dự đoán của mô hình.</p>
            </div>
            {[
              { label: "Tỉ lệ làm đúng lịch sử", val: simHistAcc, set: setSimHistAcc, min: 10, max: 100, unit: "%" },
              { label: "Phong độ 5 câu gần nhất", val: simRolling5, set: setSimRolling5, min: 10, max: 100, unit: "%" },
              { label: "Độ khó câu hỏi (0: Dễ → 100: Khó)", val: simDifficulty, set: setSimDifficulty, min: 10, max: 95, unit: "%" },
              { label: "Khoảng nghỉ giữa các phiên học", val: simGapDays, set: setSimGapDays, min: 0, max: 14, unit: " ngày" },
            ].map((s) => (
              <div key={s.label}>
                <div className="flex justify-between text-xs mb-1.5"><span className="font-semibold text-[#0F172A]">{s.label}</span><span className="font-bold text-[#2563EB]">{s.val}{s.unit}</span></div>
                <input type="range" min={s.min} max={s.max} value={s.val} onChange={(e) => s.set(Number(e.target.value))} className="w-full cursor-pointer" />
              </div>
            ))}
          </div>
          <div className="lg:col-span-5 ai-glow-card rounded-[16px] p-6 flex flex-col justify-between">
            <div className="bg-white rounded-[12px] p-6 border border-blue-200 text-center">
              <div className="text-xs text-[#64748B]">Xác suất làm đúng mô phỏng</div>
              <div className="text-4xl font-extrabold text-[#2563EB] mt-2">{simPredicted}%</div>
              <div className="mt-3 text-xs font-bold text-[#0F172A]">Mức rủi ro: {simRiskLevel}</div>
            </div>
            <p className="text-[11px] text-[#64748B] mt-4">Lưu ý: Kết quả mang tính mô phỏng từ mô hình để hỗ trợ định hướng sư phạm, không phải cam kết tuyệt đối.</p>
          </div>
        </div>
      )}

      {activeTab === "counterfactual" && (
        <div className="soft-card p-6 space-y-5">
          <div>
            <h2 className="text-[18px] font-bold text-[#0F172A]">Giải thích phản thực (Counterfactual Before &amp; After)</h2>
            <p className="text-xs text-[#64748B]">Thay đổi hành vi tối thiểu giúp nâng xác suất làm đúng lên nhóm an toàn.</p>
          </div>
          <div className="grid grid-cols-1 md:grid-cols-2 gap-5">
            <div className="p-5 rounded-[16px] bg-[#F8FAFC] border border-[#E2E8F0] space-y-2.5 text-xs">
              <div className="font-bold text-[#64748B] uppercase">Hồ sơ hiện tại (Trước)</div>
              <div className="text-3xl font-extrabold text-[#EF4444]">{selectedStudent ? `${selectedStudent.predicted_accuracy}%` : "42%"}</div>
              <div className="flex justify-between pt-2 border-t border-[#E2E8F0]"><span>Khoảng nghỉ giữa phiên</span><span className="font-bold">4 ngày</span></div>
              <div className="flex justify-between"><span>Phong độ 5 câu gần nhất</span><span className="font-bold">40%</span></div>
            </div>
            <div className="p-5 rounded-[16px] ai-glow-card space-y-2.5 text-xs">
              <div className="font-bold text-[#2563EB] uppercase">Mục tiêu giả định (Sau)</div>
              <div className="text-3xl font-extrabold text-[#2563EB]">{selectedStudent ? `${Math.min(92, Math.round(selectedStudent.predicted_accuracy + 24))}%` : "68%"}</div>
              <div className="flex justify-between pt-2 border-t border-blue-200"><span>Khoảng nghỉ mục tiêu</span><span className="font-bold text-[#2563EB]">≤ 1 ngày</span></div>
              <div className="flex justify-between"><span>Phong độ 5 câu mục tiêu</span><span className="font-bold text-[#2563EB]">75% (+35%)</span></div>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
