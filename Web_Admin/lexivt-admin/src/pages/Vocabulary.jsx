import { useState, useEffect } from "react";
import { Plus, Search, Edit, Trash2, X, Languages, Loader2 } from "lucide-react";
import { adminFetch } from "../utils/adminApi";

const CATEGORIES = [
  "Hợp đồng & Kinh doanh",
  "Môi trường văn phòng",
  "Hệ thống thông tin & Công nghệ",
  "Kế toán & Tài chính",
  "Dịch vụ & Khách hàng",
];

export default function Vocabulary() {
  const [words, setWords] = useState([]);
  const [isModalOpen, setIsModalOpen] = useState(false);
  const [editingId, setEditingId] = useState(null);
  const [selectedCategory, setSelectedCategory] = useState("Tất cả");
  const [searchTerm, setSearchTerm] = useState("");
  const [formData, setFormData] = useState({ word: "", phonetic: "", meaning: "", category: CATEGORIES[0] });
  const [saving, setSaving] = useState(false);
  const [fixingBatch, setFixingBatch] = useState(false);

  useEffect(() => {
    fetchVocabularies();
  }, []);

  const fetchVocabularies = async () => {
    try {
      const res = await adminFetch("/api/vocabularies");
      if (res.ok) {
        const data = await res.json();
        setWords(Array.isArray(data) ? data : []);
      }
    } catch (error) {
      console.error("Lỗi tải từ vựng:", error);
    }
  };

  const filteredWords = words.filter((item) => {
    const q = searchTerm.toLowerCase();
    const matchQ =
      (item.word || "").toLowerCase().includes(q) ||
      (item.meaning || "").toLowerCase().includes(q) ||
      (item.phonetic || "").toLowerCase().includes(q);
    return matchQ && (selectedCategory === "Tất cả" || item.category === selectedCategory);
  });

  const handleOpenAdd = () => {
    setEditingId(null);
    setFormData({ word: "", phonetic: "", meaning: "", category: CATEGORIES[0] });
    setIsModalOpen(true);
  };

  const handleOpenEdit = (item) => {
    setEditingId(item._id);
    setFormData({
      word: item.word || "",
      phonetic: item.phonetic || "",
      meaning: item.meaning || "",
      category: item.category || CATEGORIES[0],
    });
    setIsModalOpen(true);
  };

  const handleDeleteWord = async (id) => {
    if (!window.confirm("Bạn có chắc chắn muốn xóa từ vựng này?")) return;
    try {
      const res = await adminFetch(`/api/vocabularies/${id}`, { method: "DELETE" });
      if (res.ok) setWords((prev) => prev.filter((w) => w._id !== id));
      else alert("Lỗi khi xóa từ vựng!");
    } catch {
      alert("Không thể kết nối máy chủ.");
    }
  };

  const handleFixMissingMeanings = async () => {
    if (!window.confirm("Hệ thống sẽ quét toàn bộ từ vựng đang thiếu nghĩa hoặc thiếu IPA và tự động dịch sang tiếng Việt. Tiếp tục?")) {
      return;
    }
    setFixingBatch(true);
    try {
      const res = await adminFetch("/api/vocabularies/fix-missing-meanings", { method: "POST" });
      const data = await res.json().catch(() => ({}));
      if (!res.ok) {
        alert(data.message || `Không thể dịch hàng loạt (${res.status})`);
        return;
      }
      alert(data.message || `Đã cập nhật ${data.updatedCount || 0} từ vựng!`);
      await fetchVocabularies();
    } catch {
      alert("Không thể kết nối máy chủ khi dịch hàng loạt.");
    } finally {
      setFixingBatch(false);
    }
  };

  const handleSaveWord = async (e) => {
    e.preventDefault();
    setSaving(true);
    try {
      const url = editingId ? `/api/vocabularies/${editingId}` : "/api/vocabularies";
      const res = await adminFetch(url, {
        method: editingId ? "PUT" : "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(formData),
      });
      if (!res.ok) {
        const err = await res.json().catch(() => ({}));
        alert(err.message || err.error || `Không thể lưu từ vựng (${res.status})`);
        return;
      }
      const saved = await res.json();
      if (editingId) setWords((prev) => prev.map((w) => (w._id === editingId ? { ...w, ...saved } : w)));
      else setWords((prev) => [saved, ...prev]);
      setIsModalOpen(false);
    } catch {
      alert("Đã xảy ra lỗi khi lưu dữ liệu!");
    } finally {
      setSaving(false);
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <h1 className="text-[28px] font-extrabold text-[#0F172A]">Kho Từ vựng</h1>
          <p className="text-sm text-[#64748B]">Quản lý danh mục từ vựng TOEIC, phiên âm IPA và nghĩa tiếng Việt.</p>
        </div>
        <div className="flex flex-wrap items-center gap-2 self-start">
          <button
            onClick={handleFixMissingMeanings}
            disabled={fixingBatch}
            className="px-4 py-2.5 rounded-[10px] bg-emerald-600 hover:bg-emerald-700 disabled:opacity-60 text-white text-xs font-semibold flex items-center gap-2 shadow-sm transition-colors"
          >
            {fixingBatch ? <Loader2 size={15} className="animate-spin" /> : <Languages size={15} />}
            {fixingBatch ? "Đang tự dịch..." : "Tự dịch từ thiếu nghĩa"}
          </button>
          <button
            onClick={handleOpenAdd}
            className="px-4 py-2.5 rounded-[10px] bg-[#2563EB] hover:bg-blue-700 text-white text-xs font-semibold flex items-center gap-2 shadow-sm transition-colors"
          >
            <Plus size={16} />
            Thêm từ mới
          </button>
        </div>
      </div>

      <div className="soft-card p-4 space-y-3.5">
        <div className="relative">
          <Search className="absolute left-3.5 top-1/2 -translate-y-1/2 text-[#64748B]" size={16} />
          <input
            type="text"
            placeholder="Tìm từ tiếng Anh, nghĩa tiếng Việt, phiên âm..."
            value={searchTerm}
            onChange={(e) => setSearchTerm(e.target.value)}
            className="w-full pl-10 pr-4 py-2 text-sm rounded-[10px] bg-[#F8FAFC] border border-[#E2E8F0] focus:bg-white focus:outline-none focus:border-[#2563EB]"
          />
        </div>

        <div className="flex flex-wrap gap-2">
          {["Tất cả", ...CATEGORIES].map((cat) => {
            const count = cat === "Tất cả" ? words.length : words.filter((w) => w.category === cat).length;
            const active = selectedCategory === cat;
            return (
              <button
                key={cat}
                onClick={() => setSelectedCategory(cat)}
                className={`px-3 py-1.5 rounded-[10px] text-xs font-semibold transition-colors border ${
                  active
                    ? "bg-[#2563EB] text-white border-[#2563EB]"
                    : "bg-[#F8FAFC] text-[#64748B] border-[#E2E8F0] hover:bg-[#EFF6FF] hover:text-[#2563EB]"
                }`}
              >
                {cat} ({count})
              </button>
            );
          })}
        </div>
      </div>

      <div className="soft-card overflow-hidden">
        <div className="overflow-x-auto">
          <table className="w-full text-left border-collapse text-sm">
            <thead>
              <tr className="bg-[#F8FAFC] text-[#64748B] text-[11px] uppercase tracking-wider border-b border-[#E2E8F0]">
                <th className="py-3.5 px-4 font-semibold">Từ vựng</th>
                <th className="py-3.5 px-4 font-semibold">Phiên âm</th>
                <th className="py-3.5 px-4 font-semibold">Nghĩa tiếng Việt</th>
                <th className="py-3.5 px-4 font-semibold">Chủ đề</th>
                <th className="py-3.5 px-4 font-semibold text-right">Thao tác</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-[#E2E8F0]">
              {filteredWords.length > 0 ? (
                filteredWords.map((item) => (
                  <tr key={item._id} className="hover:bg-[#EFF6FF]/40 transition-colors">
                    <td className="py-3.5 px-4 font-bold text-[#2563EB]">{item.word}</td>
                    <td className="py-3.5 px-4 font-mono text-xs text-[#64748B]">{item.phonetic || "—"}</td>
                    <td className="py-3.5 px-4 text-[#0F172A]">{item.meaning}</td>
                    <td className="py-3.5 px-4">
                      <span className="px-2.5 py-1 rounded-full text-xs font-semibold bg-[#EFF6FF] text-[#2563EB]">
                        {item.category || "Chưa phân loại"}
                      </span>
                    </td>
                    <td className="py-3.5 px-4 text-right whitespace-nowrap space-x-1">
                      <button
                        onClick={() => handleOpenEdit(item)}
                        className="p-1.5 rounded-lg text-[#64748B] hover:text-[#2563EB] hover:bg-[#EFF6FF]"
                        title="Sửa"
                      >
                        <Edit size={15} />
                      </button>
                      <button
                        onClick={() => handleDeleteWord(item._id)}
                        className="p-1.5 rounded-lg text-[#64748B] hover:text-[#EF4444] hover:bg-red-50"
                        title="Xóa"
                      >
                        <Trash2 size={15} />
                      </button>
                    </td>
                  </tr>
                ))
              ) : (
                <tr>
                  <td colSpan="5" className="p-10 text-center text-sm text-[#64748B]">Không tìm thấy từ vựng phù hợp.</td>
                </tr>
              )}
            </tbody>
          </table>
        </div>
      </div>

      {isModalOpen && (
        <div className="fixed inset-0 bg-slate-900/45 backdrop-blur-xs flex items-center justify-center z-50 p-4">
          <div className="w-full max-w-md bg-white rounded-[16px] border border-[#E2E8F0] shadow-2xl overflow-hidden">
            <div className="flex justify-between items-center px-6 py-4 border-b border-[#E2E8F0]">
              <h2 className="text-base font-bold text-[#0F172A]">{editingId ? "Cập nhật từ vựng" : "Thêm từ vựng mới"}</h2>
              <button onClick={() => setIsModalOpen(false)} className="text-[#64748B] hover:text-[#0F172A]"><X size={18} /></button>
            </div>
            <form onSubmit={handleSaveWord} className="p-6 space-y-4">
              <div>
                <label className="block text-xs font-semibold text-[#0F172A] mb-1">Từ tiếng Anh *</label>
                <input type="text" required value={formData.word} onChange={(e) => setFormData({ ...formData, word: e.target.value })} className="w-full px-3.5 py-2 text-sm rounded-[10px] bg-[#F8FAFC] border border-[#E2E8F0] focus:bg-white focus:outline-none focus:border-[#2563EB]" />
              </div>
              <div>
                <label className="block text-xs font-semibold text-[#0F172A] mb-1">Phiên âm IPA</label>
                <input type="text" value={formData.phonetic} onChange={(e) => setFormData({ ...formData, phonetic: e.target.value })} className="w-full px-3.5 py-2 text-sm rounded-[10px] bg-[#F8FAFC] border border-[#E2E8F0] focus:bg-white focus:outline-none focus:border-[#2563EB]" />
              </div>
              <div>
                <label className="block text-xs font-semibold text-[#0F172A] mb-1">
                  Nghĩa tiếng Việt {!editingId && <span className="font-normal text-[#64748B]">(để trống = tự dịch)</span>}
                </label>
                <input
                  type="text"
                  required={Boolean(editingId)}
                  placeholder="Để trống để hệ thống tự dịch sang tiếng Việt"
                  value={formData.meaning}
                  onChange={(e) => setFormData({ ...formData, meaning: e.target.value })}
                  className="w-full px-3.5 py-2 text-sm rounded-[10px] bg-[#F8FAFC] border border-[#E2E8F0] focus:bg-white focus:outline-none focus:border-[#2563EB]"
                />
              </div>
              <div>
                <label className="block text-xs font-semibold text-[#0F172A] mb-1">Chủ đề TOEIC</label>
                <select value={formData.category} onChange={(e) => setFormData({ ...formData, category: e.target.value })} className="w-full px-3.5 py-2 text-sm rounded-[10px] bg-[#F8FAFC] border border-[#E2E8F0] focus:bg-white focus:outline-none focus:border-[#2563EB]">
                  {CATEGORIES.map((c) => <option key={c} value={c}>{c}</option>)}
                </select>
              </div>
              <div className="flex gap-2.5 pt-2">
                <button type="button" onClick={() => setIsModalOpen(false)} className="flex-1 py-2 rounded-[10px] border border-[#E2E8F0] text-[#64748B] text-xs font-semibold">Hủy</button>
                <button type="submit" disabled={saving} className="flex-1 py-2 rounded-[10px] bg-[#2563EB] hover:bg-blue-700 disabled:opacity-60 text-white text-xs font-semibold">{saving ? "Đang lưu & dịch..." : editingId ? "Cập nhật" : "Lưu từ vựng"}</button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
