const express = require("express");
const router = express.Router();
const Notification = require("../models/Notification");
const SupportTicket = require("../models/SupportTicket");
const User = require("../models/User");
const verifyToken = require("../middleware/authMiddleware");
const requireAdmin = require("../middleware/requireAdmin");

// ======================================================
// 1. HỌC VIÊN: LẤY THÔNG BÁO TỪ ADMIN & PHẢN HỒI HỖ TRỢ
// GET /api/notifications/my
// ======================================================
router.get("/my", verifyToken, async (req, res) => {
  try {
    const userId = String(req.user.userId || req.user.id);
    const [notifications, myTickets] = await Promise.all([
      Notification.find({
        $or: [{ targetUserId: null }, { targetUserId: userId }],
      })
        .sort({ createdAt: -1 })
        .limit(30),
      SupportTicket.find({ userId }).sort({ createdAt: -1 }).limit(15),
    ]);

    const mapped = notifications.map((n) => ({
      _id: n._id,
      title: n.title,
      message: n.message,
      type: n.type,
      isPersonal: Boolean(n.targetUserId),
      isRead: (n.readBy || []).includes(userId),
      createdAt: n.createdAt,
    }));

    const unreadCount = mapped.filter((n) => !n.isRead).length;

    res.status(200).json({
      unreadCount,
      notifications: mapped,
      myTickets,
    });
  } catch (error) {
    console.error("Lỗi GET /api/notifications/my:", error);
    res.status(500).json({ error: "Không thể tải thông báo!" });
  }
});

// ======================================================
// 2. HỌC VIÊN: ĐÁNH DẤU ĐÃ ĐỌC THÔNG BÁO
// PUT /api/notifications/:id/read
// ======================================================
router.put("/:id/read", verifyToken, async (req, res) => {
  try {
    const userId = String(req.user.userId || req.user.id);
    await Notification.findByIdAndUpdate(req.params.id, {
      $addToSet: { readBy: userId },
    });
    res.status(200).json({ message: "Đã đánh dấu đã đọc." });
  } catch (error) {
    res.status(500).json({ error: "Lỗi cập nhật trạng thái đọc!" });
  }
});

// ======================================================
// 3. HỌC VIÊN -> ADMIN: GỬI BÁO LỖI / YÊU CẦU HỖ TRỢ
// POST /api/notifications/support
// ======================================================
router.post("/support", verifyToken, async (req, res) => {
  try {
    const userId = req.user.userId || req.user.id;
    const topic = (req.body.topic || "").trim();
    const content = (req.body.content || "").trim();

    if (!topic || content.length < 5) {
      return res.status(400).json({ error: "Vui lòng chọn chủ đề và nhập nội dung tối thiểu 5 ký tự!" });
    }

    const user = await User.findById(userId).select("name email");
    const ticket = new SupportTicket({
      userId,
      userName: user?.name || "Học viên",
      userEmail: user?.email || "",
      topic,
      content,
    });
    await ticket.save();

    res.status(201).json({
      message: "Đã gửi yêu cầu hỗ trợ tới quản trị viên!",
      ticket,
    });
  } catch (error) {
    console.error("Lỗi POST /api/notifications/support:", error);
    res.status(500).json({ error: "Lỗi máy chủ khi gửi yêu cầu hỗ trợ!" });
  }
});

// ======================================================
// 4. ADMIN -> APP: GỬI THÔNG BÁO (TOÀN HỆ THỐNG HOẶC CÁ NHÂN)
// POST /api/notifications/admin/send
// ======================================================
router.post("/admin/send", verifyToken, requireAdmin, async (req, res) => {
  try {
    const title = (req.body.title || "").trim();
    const message = (req.body.message || "").trim();
    const type = req.body.type || "ANNOUNCEMENT";
    const targetUserId = req.body.targetUserId ? String(req.body.targetUserId).trim() : null;

    if (!title || !message) {
      return res.status(400).json({ error: "Vui lòng nhập đầy đủ tiêu đề và nội dung thông báo!" });
    }

    const adminUser = await User.findById(req.user.userId).select("name");
    const notif = new Notification({
      title,
      message,
      type,
      targetUserId: targetUserId || null,
      createdByName: adminUser?.name || "Admin LexiVT",
    });
    await notif.save();

    res.status(201).json({
      message: targetUserId ? "Đã gửi thông báo riêng tới học viên!" : "Đã phát thông báo tới toàn bộ học viên!",
      notification: notif,
    });
  } catch (error) {
    console.error("Lỗi POST /api/notifications/admin/send:", error);
    res.status(500).json({ error: "Lỗi máy chủ khi gửi thông báo!" });
  }
});

// ======================================================
// 5. ADMIN: XEM TẤT CẢ YÊU CẦU HỖ TRỢ & LỊCH SỬ THÔNG BÁO
// GET /api/notifications/admin/all
// ======================================================
router.get("/admin/all", verifyToken, requireAdmin, async (req, res) => {
  try {
    const [tickets, notifications] = await Promise.all([
      SupportTicket.find().sort({ status: 1, createdAt: -1 }).limit(100),
      Notification.find().populate("targetUserId", "name email").sort({ createdAt: -1 }).limit(50),
    ]);
    const openTicketsCount = tickets.filter((t) => t.status === "OPEN").length;

    res.status(200).json({
      openTicketsCount,
      tickets,
      notifications,
    });
  } catch (error) {
    console.error("Lỗi GET /api/notifications/admin/all:", error);
    res.status(500).json({ error: "Lỗi tải danh sách thông báo & hỗ trợ!" });
  }
});

// ======================================================
// 6. ADMIN: PHẢN HỒI YÊU CẦU HỖ TRỢ CỦA HỌC VIÊN
// PUT /api/notifications/admin/support/:id/reply
// ======================================================
router.put("/admin/support/:id/reply", verifyToken, requireAdmin, async (req, res) => {
  try {
    const adminReply = (req.body.adminReply || "").trim();
    if (!adminReply) {
      return res.status(400).json({ error: "Vui lòng nhập nội dung phản hồi!" });
    }

    const ticket = await SupportTicket.findById(req.params.id);
    if (!ticket) {
      return res.status(404).json({ error: "Không tìm thấy yêu cầu hỗ trợ!" });
    }

    ticket.adminReply = adminReply;
    ticket.status = "RESOLVED";
    ticket.repliedAt = new Date();
    await ticket.save();

    // Tự động gửi 1 thông báo cá nhân về App Android của học viên đó
    await Notification.create({
      title: `Phản hồi hỗ trợ: ${ticket.topic}`,
      message: adminReply,
      type: "SUPPORT_REPLY",
      targetUserId: ticket.userId,
      createdByName: "Admin LexiVT",
    });

    res.status(200).json({
      message: "Đã gửi phản hồi và thông báo tới học viên!",
      ticket,
    });
  } catch (error) {
    console.error("Lỗi PUT /api/notifications/admin/support/:id/reply:", error);
    res.status(500).json({ error: "Lỗi máy chủ khi phản hồi yêu cầu!" });
  }
});

module.exports = router;
