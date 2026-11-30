const mongoose = require("mongoose");

const notificationSchema = new mongoose.Schema(
  {
    title: { type: String, required: true, trim: true },
    message: { type: String, required: true, trim: true },
    type: {
      type: String,
      enum: ["ANNOUNCEMENT", "XAI_WARNING", "REMINDER", "SUPPORT_REPLY"],
      default: "ANNOUNCEMENT",
    },
    // null = gửi toàn bộ học viên; có ObjectId = gửi riêng 1 học viên
    targetUserId: {
      type: mongoose.Schema.Types.ObjectId,
      ref: "User",
      default: null,
    },
    createdByName: { type: String, default: "Admin LexiVT" },
    readBy: { type: [String], default: [] },
  },
  { timestamps: true }
);

notificationSchema.index({ targetUserId: 1, createdAt: -1 });

module.exports = mongoose.model("Notification", notificationSchema);
