import { useState } from "react";
import { Upload, Download } from "lucide-react";

export default function Datasets() {
  const [meta, setMeta] = useState({ name: "EdNet_KT1_1000users_clean.csv", records: 1427687, features: 7, missing: "0.0%", quality: "99.4%" });
  const [rows, setRows] = useState([
    { user_id: "u1024", user_history_acc: "0.72", question_difficulty: "0.41", rolling_acc_5: "0.80", elapsed_time: "21500", is_correct: "1" },
    { user_id: "u1024", user_history_acc: "0.73", question_difficulty: "0.68", rolling_acc_5: "0.60", elapsed_time: "14200", is_correct: "0" },
    { user_id: "u2081", user_history_acc: "0.51", question_difficulty: "0.55", rolling_acc_5: "0.40", elapsed_time: "9800", is_correct: "0" },
  ]);

  const handleUpload = (e) => {
    const file = e.target.files?.[0];
    if (!file) return;
    const reader = new FileReader();
    reader.onload = (ev) => {
      const lines = String(ev.target.result || "").trim().split(/\r?\n/);
      if (lines.length < 2) return alert("Tệp CSV không hợp lệ.");
      const headers = lines[0].split(",").map((h) => h.trim());
      const parsed = lines.slice(1, 11).map((l) => {
        const cols = l.split(",");
        const obj = {};
        headers.forEach((h, i) => { obj[h] = (cols[i] || "").trim(); });
        return obj;
      });
      setRows(parsed);
      setMeta({ name: file.name, records: lines.length - 1, features: headers.length, missing: "0.0%", quality: "98.5%" });
    };
    reader.readAsText(file);
  };

  const handleDownload = () => {
    const headers = Object.keys(rows[0] || {});
    const csv = [headers.join(","), ...rows.map((r) => headers.map((h) => r[h]).join(","))].join("\n");
    const blob = new Blob([csv], { type: "text/csv;charset=utf-8;" });
    const url = URL.createObjectURL(blob);
    const a = document.createElement("a");
    a.href = url;
    a.download = meta.name;
    a.click();
    URL.revokeObjectURL(url);
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <h1 className="text-[28px] font-extrabold text-[#0F172A]">Kho Dataset Huấn luyện AI</h1>
          <p className="text-sm text-[#64748B]">Quản lý tập dữ liệu EdNet KT1, tải lên CSV mới để xem trước và kiểm tra chất lượng dữ liệu.</p>
        </div>
        <div className="flex gap-2">
          <label className="cursor-pointer px-4 py-2.5 rounded-[10px] bg-[#2563EB] hover:bg-blue-700 text-white text-xs font-semibold flex items-center gap-1.5">
            <Upload size={15} /> Tải lên CSV
            <input type="file" accept=".csv" onChange={handleUpload} className="hidden" />
          </label>
          <button onClick={handleDownload} className="px-4 py-2.5 rounded-[10px] bg-white border border-[#E2E8F0] hover:bg-[#F8FAFC] text-[#0F172A] text-xs font-semibold flex items-center gap-1.5">
            <Download size={15} /> Tải CSV mẫu
          </button>
        </div>
      </div>

      <div className="grid grid-cols-2 lg:grid-cols-4 gap-4">
        {[
          { label: "Tổng bản ghi", val: meta.records.toLocaleString() },
          { label: "Số đặc trưng", val: String(meta.features) },
          { label: "Giá trị khuyết", val: meta.missing },
          { label: "Điểm chất lượng", val: meta.quality },
        ].map((c) => (
          <div key={c.label} className="soft-card p-5">
            <div className="text-xs text-[#64748B]">{c.label}</div>
            <div className="text-2xl font-extrabold text-[#0F172A] mt-1">{c.val}</div>
          </div>
        ))}
      </div>

      <div className="soft-card overflow-hidden">
        <div className="p-5 border-b border-[#E2E8F0] flex items-center justify-between">
          <h2 className="text-[18px] font-bold text-[#0F172A]">Xem trước Dataset ({meta.name})</h2>
          <span className="text-xs text-[#64748B]">{rows.length} dòng mẫu</span>
        </div>
        <div className="overflow-x-auto">
          <table className="w-full text-left border-collapse text-xs">
            <thead>
              <tr className="bg-[#F8FAFC] text-[#64748B] uppercase border-b border-[#E2E8F0]">
                {Object.keys(rows[0] || {}).map((k) => <th key={k} className="py-3 px-4 font-semibold">{k}</th>)}
              </tr>
            </thead>
            <tbody className="divide-y divide-[#E2E8F0]">
              {rows.map((r, i) => (
                <tr key={i} className="hover:bg-[#EFF6FF]/40">
                  {Object.values(r).map((v, j) => <td key={j} className="py-3 px-4 font-medium text-[#0F172A]">{v}</td>)}
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  );
}
