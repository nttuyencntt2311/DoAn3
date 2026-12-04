// Chạy 1 lần từ thư mục Backend_API để dịch toàn bộ từ vựng thiếu nghĩa / thiếu IPA trong MongoDB:
//   node src/scripts/fixMissingMeanings.js
require("dotenv").config();
const mongoose = require("mongoose");
const connectDB = require("../config/db");
const Vocabulary = require("../models/Vocabulary");
const { isMissingOrPlaceholderMeaning, enrichWordFields } = require("../service/translateService");

(async () => {
  try {
    await connectDB();
    const allVocabs = await Vocabulary.find();
    const targets = allVocabs.filter(
      (v) => isMissingOrPlaceholderMeaning(v.meaning, v.word) || !(v.phonetic || "").trim()
    );

    console.log(`🔎 Tổng từ vựng trong DB: ${allVocabs.length} | Cần bổ sung nghĩa/IPA: ${targets.length}`);

    let updated = 0;
    let failed = 0;

    for (let i = 0; i < targets.length; i++) {
      const vocab = targets[i];
      const oldMeaning = vocab.meaning || "";
      const oldPhonetic = vocab.phonetic || "";

      const enriched = await enrichWordFields({
        word: vocab.word,
        meaning: oldMeaning,
        phonetic: oldPhonetic,
      });

      if (enriched.meaningChanged || enriched.phoneticChanged) {
        if (enriched.meaningChanged) vocab.meaning = enriched.meaning;
        if (enriched.phoneticChanged) vocab.phonetic = enriched.phonetic;
        await vocab.save();
        updated++;
        console.log(
          `✅ [${i + 1}/${targets.length}] ${vocab.word}: "${oldMeaning}" -> "${vocab.meaning}" | IPA: ${vocab.phonetic || "—"}`
        );
      } else {
        failed++;
        console.warn(`⚠️ [${i + 1}/${targets.length}] Không dịch được '${vocab.word}' (giữ nguyên: "${oldMeaning}")`);
      }

      // Nghỉ nhẹ 150ms tránh bị Google Translate giới hạn tần suất
      await new Promise((r) => setTimeout(r, 150));
    }

    console.log(`\n🎉 Hoàn tất! Đã cập nhật ${updated}/${targets.length} từ (bỏ qua/lỗi: ${failed}).`);
    await mongoose.connection.close();
    process.exit(0);
  } catch (err) {
    console.error("❌ Lỗi chạy fixMissingMeanings:", err);
    process.exit(1);
  }
})();
