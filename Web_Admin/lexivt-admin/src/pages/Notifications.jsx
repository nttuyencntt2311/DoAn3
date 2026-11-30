import { useState, useEffect } from "react";
import { Send, MessageSquare, CheckCircle2, Clock, Bell, RefreshCw } from "lucide-react";
import { adminFetch } from "../utils/adminApi";

export default function Notifications() {
  const [activeTab, setActiveTab] = useState("support");
  const [tickets, setTickets] = useState([]);
  const [notifications, setNotifications] = useState([]);
  const [students, setStudents] = useState([]);
  const [loading, setLoading] = useState(true);

  // Form gửi thông báo Admin -> App
  const [title, setTitle] = useState("");
  const [message, setMessage] = useState("");
  const [type, setType] = useState("ANNOUNCEMENT");
  const [targetUserId, setTargetUserId] = useState("");
  const [sending, setSending] = useState(false);

  // Reply state cho từng ticket
  const [replyTexts, setReplyTexts] = useState({});

  useEffect(() => {
    fetchAll();
  }, []);

  const fetchAll = async () => {
    setLoading(true);
    try {
      const [notifRes, usersRes] = await Promise.all([
        adminFetch("/api/notifications/admin/all"),
        adminFetch("/api/users"),
      ]);
      if (notifRes.ok) {
        const d = await notifRes.json();
        setTickets(d.tickets || []);
        setNotifications(d.notifications || []);
      }
      if (usersRes.ok) {
        const u = await usersRes.json();
        const raw = Array.isArray(u) ? u : u?.users || [];
        setStudents(raw.filter((x) => x.role !== "admin"));
      }
    } catch (e) {
      console.error("Lỗi tải thông báo & hỗ trợ:", e);
    } finally {
      setLoading(false);
    }
  };

  const handleSendNotification = async (e) => {
    e.preventDefault();
    if (!title.trim() || !message.trim()) return;
    setSending(true);
    try {
      const res = await adminFetch("/api/notifications/admin/send", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ title, message, type, targetUserId: targetUserId || null }),
      });
      const data = await res.json();
      if (res.ok) {
        alert(data.message || "Đã gửi thông báo thành công!");
        setTitle("");
        setMessage("");
        setTargetUserId("");
        fetchAll();
      } else {
        alert(data.error || "Không thể gửi thông báo!");
      }
    } catch {
      alert("Lỗi kết nối máy chủ!");
    } finally {
      setSending(false);
    }
  };

  const handleReplyTicket = async (ticketId) => {
    const reply = (replyTexts[ticketId] || "").trim();
    if (!reply) return alert("Vui lòng nhập nội dung phản hồi!");
    try {
      const res = await adminFetch(`/api/notifications/admin/support/${ticketId}/reply`, {
        method: "PUT",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ adminReply: reply }),
      });
      if (res.ok) {
        alert("Đã gửi phản hồi tới App của học viên!");
        setReplyTexts((prev) => ({ ...prev, [ticketId]: "" }));
        fetchAll();
      } else {
        const err = await res.json().catch(() => ({}));
        alert(err.error || "Lỗi gửi phản hồi!");
      }
    } catch {
      alert("Lỗi kết nối máy chủ!");
    }
  };

  const openCount = tickets.filter((t) => t.status === "OPEN").length;

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <h1 className="text-[28px] font-extrabold text-[#0F172A]">Thông báo &amp; Hỗ trợ 2 chiều</h1>
          <p className="text-sm text-[#64748B]">Gửi thông báo trực tiếp xuống App Android và phản hồi yêu cầu từ học viên.</p>
        </div>
        <button onClick={fetchAll} className="self-start px-4 py-2 rounded-[10px] bg-white border border-[#E2E8F0] hover:bg-[#EFF6FF] text-[#2563EB] text-xs font-semibold flex items-center gap-1.5">
          <RefreshCw size={14} /> Làm mới
        </button>
      </div>

      {/* Sub-tabs */}
      <div className="inline-flex gap-1.5 bg-white p-1.5 rounded-[12px] border border-[#E2E8F0]">
        <button
          onClick={() => setActiveTab("support")}
          className={`px-4 py-2 rounded-[10px] text-xs font-semibold flex items-center gap-1.5 transition-colors ${
            activeTab === "support" ? "bg-[#2563EB] text-white" : "text-[#64748B] hover:text-[#0F172A]"
          }`}
        >
          <MessageSquare size={14} />
          Yêu cầu từ học viên ({openCount} chờ xử lý)
        </button>
        <button
          onClick={() => setActiveTab("broadcast")}
          className={`px-4 py-2 rounded-[10px] text-xs font-semibold flex items-center gap-1.5 transition-colors ${
            activeTab === "broadcast" ? "bg-[#2563EB] text-white" : "text-[#64748B] hover:text-[#0F172A]"
          }`}
        >
          <Send size={14} />
          Gửi thông báo xuống App ({notifications.length})
        </button>
      </div>

      {activeTab === "support" ? (
        <div className="space-y-4">
          {loading ? (
            <div className="soft-card p-10 text-center text-sm text-[#64748B]">Đang tải danh sách yêu cầu hỗ trợ...</div>
          ) : tickets.length === 0 ? (
            <div className="soft-card p-10 text-center text-sm text-[#64748B]">Chưa có yêu cầu hỗ trợ nào từ học viên.</div>
          ) : (
            tickets.map((t) => (
              <div key={t._id} className="soft-card p-5 space-y-3">
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <div>
                    <span className="text-xs font-bold text-[#2563EB] bg-[#EFF6FF] px-2.5 py-1 rounded-full mr-2">{t.topic}</span>
                    <span className="font-bold text-sm text-[#0F172A]">{t.userName}</span>
                    <span className="text-xs text-[#64748B] ml-2">({t.userEmail})</span>
                  </div>
                  <span className={`inline-flex items-center gap-1 px-2.5 py-1 rounded-full text-xs font-semibold border ${
                    t.status === "OPEN" ? "bg-amber-50 text-amber-700 border-amber-200" : "bg-emerald-50 text-emerald-700 border-emerald-200"
                  }`}>
                    {t.status === "OPEN" ? <Clock size={12} /> : <CheckCircle2 size={12} />}
                    {t.status === "OPEN" ? "Chờ xử lý" : "Đã phản hồi"}
                  </span>
                </div>

                <p className="text-sm text-[#0F172A] bg-[#F8FAFC] p-3.5 rounded-[10px] border border-[#E2E8F0]">{t.content}</p>

                {t.status === "RESOLVED" && t.adminReply ? (
                  <div className="text-xs p-3.5 rounded-[10px] bg-[#EFF6FF] border border-blue-200 text-[#0F172A]">
                    <strong className="text-[#2563EB]">Phản hồi của Admin:</strong> {t.adminReply}
                  </div>
                ) : (
                  <div className="flex flex-col sm:flex-row gap-2 pt-1">
                    <input
                      type="text"
                      value={replyTexts[t._id] || ""}
                      onChange={(e) => setReplyTexts((prev) => ({ ...prev, [t._id]: e.target.value }))}
                      placeholder="Nhập câu trả lời gửi về App của học viên..."
                      className="flex-1 px-3.5 py-2 text-xs rounded-[10px] bg-[#F8FAFC] border border-[#E2E8F0] focus:bg-white focus:outline-none focus:border-[#2563EB]"
                    />
                    <button
                      onClick={() => handleReplyTicket(t._id)}
                      className="px-4 py-2 rounded-[10px] bg-[#2563EB] hover:bg-blue-700 text-white text-xs font-semibold shrink-0"
                    >
                      Gửi phản hồi &amp; Đóng yêu cầu
                    </button>
                  </div>
                )}
              </div>
            ))
          )}
        </div>
      ) : (
        <div className="grid grid-cols-1 lg:grid-cols-12 gap-6">
          <form onSubmit={handleSendNotification} className="lg:col-span-5 soft-card p-6 space-y-4 self-start">
            <h2 className="text-[18px] font-bold text-[#0F172A]">Soạn thông báo gửi xuống App</h2>

            <div>
              <label className="block text-xs font-semibold text-[#0F172A] mb-1">Đối tượng nhận</label>
              <select
                value={targetUserId}
                onChange={(e) => setTargetUserId(e.target.value)}
                className="w-full px-3.5 py-2 text-xs rounded-[10px] bg-[#F8FAFC] border border-[#E2E8F0]"
              >
                <option value="">Toàn bộ học viên ({students.length} người)</option>
                {students.map((s) => (
                  <option key={s._id} value={s._id}>Riêng: {s.name} ({s.email})</option>
                ))}
              </select>
            </div>

            <div>
              <label className="block text-xs font-semibold text-[#0F172A] mb-1">Phân loại</label>
              <select
                value={type}
                onChange={(e) => setType(e.target.value)}
                className="w-full px-3.5 py-2 text-xs rounded-[10px] bg-[#F8FAFC] border border-[#E2E8F0]"
              >
                <option value="ANNOUNCEMENT">Thông báo chung</option>
                <option value="XAI_WARNING">Cảnh báo học tập XAI</option>
                <option value="REMINDER">Nhắc lịch ôn tập</option>
              </select>
            </div>

            <div>
              <label className="block text-xs font-semibold text-[#0F172A] mb-1">Tiêu đề *</label>
              <input
                type="text"
                required
                value={title}
                onChange={(e) => setTitle(e.target.value)}
                placeholder="VD: Nhắc ôn tập từ vựng tuần này"
                className="w-full px-3.5 py-2 text-sm rounded-[10px] bg-[#F8FAFC] border border-[#E2E8F0] focus:bg-white focus:outline-none focus:border-[#2563EB]"
              />
            </div>

            <div>
              <label className="block text-xs font-semibold text-[#0F172A] mb-1">Nội dung thông báo *</label>
              <textarea
                rows="4"
                required
                value={message}
                onChange={(e) => setMessage(e.target.value)}
                placeholder="Nhập nội dung gửi tới học viên trên ứng dụng Android..."
                className="w-full px-3.5 py-2 text-sm rounded-[10px] bg-[#F8FAFC] border border-[#E2E8F0] focus:bg-white focus:outline-none focus:border-[#2563EB]"
              />
            </div>

            <button
              type="submit"
              disabled={sending}
              className="w-full py-2.5 rounded-[10px] bg-[#2563EB] hover:bg-blue-700 disabled:opacity-60 text-white text-xs font-semibold flex items-center justify-center gap-2"
            >
              <Send size={14} />
              {sending ? "Đang gửi..." : "Gửi thông báo ngay"}
            </button>
          </form>

          <div className="lg:col-span-7 soft-card overflow-hidden">
            <div className="p-5 border-b border-[#E2E8F0] flex items-center gap-2">
              <Bell size={17} className="text-[#2563EB]" />
              <h2 className="text-[18px] font-bold text-[#0F172A]">Lịch sử thông báo đã gửi</h2>
            </div>
            <div className="divide-y divide-[#E2E8F0]">
              {notifications.length > 0 ? notifications.map((n) => (
                <div key={n._id} className="p-4 hover:bg-[#EFF6FF]/40">
                  <div className="flex items-center justify-between gap-2">
                    <span className="font-bold text-sm text-[#0F172A]">{n.title}</span>
                    <span className="text-[11px] font-semibold px-2 py-0.5 rounded-full bg-[#EFF6FF] text-[#2563EB]">
                      {n.targetUserId ? `Riêng: ${n.targetUserId.name}` : "Toàn hệ thống"}
                    </span>
                  </div>
                  <p className="text-xs text-[#64748B] mt-1">{n.message}</p>
                  <div className="text-[11px] text-slate-400 mt-1.5">
                    {new Date(n.createdAt).toLocaleString("vi-VN")} · Đã đọc: {(n.readBy || []).length}
                  </div>
                </div>
              )) : (
                <div className="p-10 text-center text-sm text-[#64748B]">Chưa có thông báo nào được gửi.</div>
              )}
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
