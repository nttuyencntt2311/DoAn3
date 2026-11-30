import { useState, useEffect } from "react";
import { Search, Eye, ShieldBan, ShieldCheck, X } from "lucide-react";
import { adminFetch } from "../utils/adminApi";

export default function Users() {
  const [users, setUsers] = useState([]);
  const [searchTerm, setSearchTerm] = useState("");
  const [filterStatus, setFilterStatus] = useState("All");
  const [sortBy, setSortBy] = useState("newest");
  const [selectedUser, setSelectedUser] = useState(null);

  useEffect(() => {
    fetchUsers();
  }, []);

  const fetchUsers = async () => {
    try {
      const response = await adminFetch("/api/users");
      if (response.ok) {
        const data = await response.json();
        const raw = Array.isArray(data) ? data : data?.users || [];
        setUsers(raw.filter((u) => u.role !== "admin"));
      }
    } catch (error) {
      console.error("Lỗi tải danh sách học viên:", error);
    }
  };

  const filteredUsers = users
    .filter((u) => {
      const q = searchTerm.toLowerCase();
      const matchQ = (u.name || "").toLowerCase().includes(q) || (u.email || "").toLowerCase().includes(q);
      const status = u.status || "Active";
      return matchQ && (filterStatus === "All" || status === filterStatus);
    })
    .sort((a, b) => {
      if (sortBy === "xp") return (b.xp || 0) - (a.xp || 0);
      if (sortBy === "words") return (b.wordsLearned || 0) - (a.wordsLearned || 0);
      if (sortBy === "quizzes") return (b.quizzesCount || 0) - (a.quizzesCount || 0);
      return new Date(b.createdAt || 0) - new Date(a.createdAt || 0);
    });

  const handleToggleStatus = async (id, currentStatus) => {
    const status = currentStatus || "Active";
    const action = status === "Active" ? "khóa" : "mở khóa";
    if (!window.confirm(`Bạn có chắc chắn muốn ${action} tài khoản này?`)) return;

    try {
      const newStatus = status === "Active" ? "Banned" : "Active";
      const response = await adminFetch(`/api/users/${id}/status`, {
        method: "PUT",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ status: newStatus }),
      });
      if (response.ok) {
        setUsers((prev) => prev.map((u) => (u._id === id ? { ...u, status: newStatus } : u)));
      } else {
        alert("Lỗi khi cập nhật trạng thái!");
      }
    } catch {
      alert("Không thể kết nối đến máy chủ!");
    }
  };

  const formatDate = (d) => (d ? new Date(d).toLocaleDateString("vi-VN") : "Chưa học");
  const calcLevel = (xp) => Math.floor(Math.sqrt(Math.max(0, Number(xp) || 0) / 100)) + 1;

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-[28px] font-extrabold text-[#0F172A]">Quản lý Học viên</h1>
        <p className="text-sm text-[#64748B]">Theo dõi tiến độ học tập, điểm XP, chuỗi Streak và trạng thái tài khoản.</p>
      </div>

      <div className="soft-card p-4 flex flex-col md:flex-row gap-3">
        <div className="relative flex-1">
          <Search className="absolute left-3.5 top-1/2 -translate-y-1/2 text-[#64748B]" size={16} />
          <input
            type="text"
            placeholder="Tìm kiếm theo tên hoặc email học viên..."
            value={searchTerm}
            onChange={(e) => setSearchTerm(e.target.value)}
            className="w-full pl-10 pr-4 py-2 text-sm rounded-[10px] bg-[#F8FAFC] border border-[#E2E8F0] focus:bg-white focus:outline-none focus:border-[#2563EB]"
          />
        </div>
        <select
          value={sortBy}
          onChange={(e) => setSortBy(e.target.value)}
          className="px-3.5 py-2 text-xs font-medium rounded-[10px] bg-[#F8FAFC] border border-[#E2E8F0] text-[#0F172A]"
        >
          <option value="newest">Sắp xếp: Mới nhất</option>
          <option value="xp">Sắp xếp: XP cao nhất</option>
          <option value="words">Sắp xếp: Nhiều từ thuộc nhất</option>
          <option value="quizzes">Sắp xếp: Nhiều bài Quiz nhất</option>
        </select>
        <select
          value={filterStatus}
          onChange={(e) => setFilterStatus(e.target.value)}
          className="px-3.5 py-2 text-xs font-medium rounded-[10px] bg-[#F8FAFC] border border-[#E2E8F0] text-[#0F172A]"
        >
          <option value="All">Tất cả trạng thái ({users.length})</option>
          <option value="Active">Đang hoạt động</option>
          <option value="Banned">Đã bị khóa</option>
        </select>
      </div>

      <div className="soft-card overflow-hidden">
        <div className="overflow-x-auto">
          <table className="w-full text-left border-collapse text-sm">
            <thead>
              <tr className="bg-[#F8FAFC] text-[#64748B] text-[11px] uppercase tracking-wider border-b border-[#E2E8F0]">
                <th className="py-3.5 px-4 font-semibold">Học viên</th>
                <th className="py-3.5 px-4 font-semibold">Cấp độ / XP</th>
                <th className="py-3.5 px-4 font-semibold">Từ thuộc / Quiz</th>
                <th className="py-3.5 px-4 font-semibold">Streak</th>
                <th className="py-3.5 px-4 font-semibold">Học gần nhất</th>
                <th className="py-3.5 px-4 font-semibold">Trạng thái</th>
                <th className="py-3.5 px-4 font-semibold text-right">Thao tác</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-[#E2E8F0]">
              {filteredUsers.length > 0 ? (
                filteredUsers.map((user) => {
                  const status = user.status || "Active";
                  return (
                    <tr key={user._id} className="hover:bg-[#EFF6FF]/40 transition-colors">
                      <td className="py-3.5 px-4">
                        <div className="flex items-center gap-3">
                          <div className="w-9 h-9 rounded-full bg-[#EFF6FF] text-[#2563EB] font-bold text-xs flex items-center justify-center uppercase border border-blue-200 shrink-0">
                            {(user.name || "?").charAt(0)}
                          </div>
                          <div>
                            <div className="font-semibold text-[#0F172A]">{user.name}</div>
                            <div className="text-xs text-[#64748B]">{user.email}</div>
                          </div>
                        </div>
                      </td>
                      <td className="py-3.5 px-4">
                        <div className="font-bold text-[#0F172A]">{(user.xp || 0).toLocaleString()} XP</div>
                        <div className="text-xs text-[#64748B]">Cấp {calcLevel(user.xp)}</div>
                      </td>
                      <td className="py-3.5 px-4">
                        <div className="font-semibold text-[#0F172A]">{user.wordsLearned || 0} từ</div>
                        <div className="text-xs text-[#64748B]">{user.quizzesCount || 0} bài Quiz</div>
                      </td>
                      <td className="py-3.5 px-4 font-medium text-[#0F172A]">{user.streakDays || 0} ngày</td>
                      <td className="py-3.5 px-4 text-xs text-[#64748B]">{formatDate(user.lastStudyDate)}</td>
                      <td className="py-3.5 px-4">
                        <span
                          className={`inline-flex items-center gap-1.5 px-2.5 py-1 rounded-full text-xs font-semibold border ${
                            status === "Active"
                              ? "bg-emerald-50 text-emerald-700 border-emerald-200"
                              : "bg-red-50 text-[#EF4444] border-red-200"
                          }`}
                        >
                          <span className={`w-1.5 h-1.5 rounded-full ${status === "Active" ? "bg-[#10B981]" : "bg-[#EF4444]"}`} />
                          {status === "Active" ? "Hoạt động" : "Bị khóa"}
                        </span>
                      </td>
                      <td className="py-3.5 px-4 text-right whitespace-nowrap space-x-1.5">
                        <button
                          onClick={() => setSelectedUser(user)}
                          className="px-2.5 py-1.5 rounded-[10px] bg-[#EFF6FF] hover:bg-[#2563EB] text-[#2563EB] hover:text-white text-xs font-semibold transition-colors"
                        >
                          Chi tiết
                        </button>
                        <button
                          onClick={() => handleToggleStatus(user._id, status)}
                          className={`p-1.5 rounded-[10px] border border-[#E2E8F0] transition-colors ${
                            status === "Active" ? "text-[#64748B] hover:text-[#EF4444] hover:bg-red-50" : "text-[#EF4444] hover:text-[#10B981] hover:bg-emerald-50"
                          }`}
                          title={status === "Active" ? "Khóa tài khoản" : "Mở khóa tài khoản"}
                        >
                          {status === "Active" ? <ShieldBan size={15} /> : <ShieldCheck size={15} />}
                        </button>
                      </td>
                    </tr>
                  );
                })
              ) : (
                <tr>
                  <td colSpan="7" className="p-10 text-center text-sm text-[#64748B]">Không tìm thấy học viên nào.</td>
                </tr>
              )}
            </tbody>
          </table>
        </div>
      </div>

      {selectedUser && (
        <div className="fixed inset-0 bg-slate-900/45 backdrop-blur-xs flex items-center justify-center z-50 p-4">
          <div className="w-full max-w-md bg-white rounded-[16px] border border-[#E2E8F0] shadow-2xl overflow-hidden">
            <div className="px-6 py-4 border-b border-[#E2E8F0] flex items-center justify-between">
              <div>
                <h2 className="text-base font-bold text-[#0F172A]">{selectedUser.name}</h2>
                <p className="text-xs text-[#64748B]">{selectedUser.email}</p>
              </div>
              <button onClick={() => setSelectedUser(null)} className="p-1.5 rounded-lg text-[#64748B] hover:bg-slate-100">
                <X size={18} />
              </button>
            </div>
            <div className="p-6 space-y-4">
              <div className="grid grid-cols-3 gap-3 text-center">
                {[
                  { label: "Tổng XP", val: (selectedUser.xp || 0).toLocaleString() },
                  { label: "Cấp độ", val: `Cấp ${calcLevel(selectedUser.xp)}` },
                  { label: "Streak", val: `${selectedUser.streakDays || 0} ngày` },
                  { label: "Từ đã thuộc", val: `${selectedUser.wordsLearned || 0}` },
                  { label: "Bài Quiz", val: `${selectedUser.quizzesCount || 0}` },
                  { label: "Mục tiêu tuần", val: `${selectedUser.weeklyLessonsCompleted || 0}/5` },
                ].map((b) => (
                  <div key={b.label} className="p-3 rounded-[10px] bg-[#F8FAFC] border border-[#E2E8F0]">
                    <div className="text-base font-bold text-[#0F172A]">{b.val}</div>
                    <div className="text-[11px] text-[#64748B] mt-0.5">{b.label}</div>
                  </div>
                ))}
              </div>
              <div className="text-xs text-[#64748B] space-y-1.5 pt-2 border-t border-[#E2E8F0]">
                <div className="flex justify-between">
                  <span>Thời gian học tích lũy:</span>
                  <span className="font-semibold text-[#0F172A]">
                    {selectedUser.timeLearnedMinutes > 100000 ? 0 : selectedUser.timeLearnedMinutes || 0} phút
                  </span>
                </div>
                <div className="flex justify-between">
                  <span>Từ đang theo dõi XAI:</span>
                  <span className="font-semibold text-[#0F172A]">{(selectedUser.vocabProgress || []).length} từ</span>
                </div>
                <div className="flex justify-between">
                  <span>Ngày tham gia:</span>
                  <span className="font-semibold text-[#0F172A]">{formatDate(selectedUser.createdAt)}</span>
                </div>
              </div>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
