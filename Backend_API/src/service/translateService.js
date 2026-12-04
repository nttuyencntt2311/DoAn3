// File: Backend_API/src/service/translateService.js
const axios = require("axios");
const aiService = require("./aiService");

const PLACEHOLDER_EXACT = new Set([
  "",
  "từ vựng mới",
  "từ vựng ai sinh ra",
  "cần ôn tập gấp",
  "chưa có định nghĩa",
  "chưa có nghĩa",
  "đang cập nhật",
]);

const VIETNAMESE_DIACRITIC_REGEX =
  /[àáạảãâầấậẩẫăằắặẳẵèéẹẻẽêềếệểễìíịỉĩòóọỏõôồốộổỗơờớợởỡùúụủũưừứựửữỳýỵỷỹđ]/i;

/**
 * Kiểm tra xem nghĩa hiện tại có đang bị thiếu, là placeholder,
 * giống y hệt từ tiếng Anh, hay là định nghĩa tiếng Anh dài từ Dictionary API không.
 */
function isMissingOrPlaceholderMeaning(meaning, word = "") {
  const m = String(meaning || "").trim();
  const w = String(word || "").trim();
  const lower = m.toLowerCase();

  if (!m || PLACEHOLDER_EXACT.has(lower)) return true;
  if (lower.startsWith("thuật ngữ:") || lower.startsWith("nhấn loa")) return true;
  if (w && lower === w.toLowerCase()) return true;

  // Phát hiện định nghĩa tiếng Anh chưa dịch (không dấu tiếng Việt, >= 3 từ)
  const wordCount = m.split(/\s+/).filter(Boolean).length;
  if (!VIETNAMESE_DIACRITIC_REGEX.test(m) && wordCount >= 3 && /^[a-zA-Z0-9\s.,;:'"()\-/!?]+$/.test(m)) {
    return true;
  }

  return false;
}

function capitalizeFirst(str) {
  const s = String(str || "").trim();
  if (!s) return "";
  return s.charAt(0).toUpperCase() + s.slice(1);
}

/**
 * Dịch EN -> VI theo chuỗi dự phòng 3 tầng:
 * 1. Google Translate (gtx)
 * 2. Gemini AI (dịch chuẩn ngữ cảnh TOEIC / cụm động từ tự nhiên)
 * 3. MyMemory API (dự phòng miễn phí khi cả Google Translate lẫn Gemini lỗi/hết quota)
 */
async function translateEnToVi(rawWord) {
  const cleanWord = String(rawWord || "").trim();
  if (!cleanWord) return "";

  // Tầng 1: Google Translate (ghép đủ tất cả các đoạn trả về)
  try {
    const transUrl = `https://translate.googleapis.com/translate_a/single?client=gtx&sl=en&tl=vi&dt=t&q=${encodeURIComponent(cleanWord)}`;
    const res = await axios.get(transUrl, {
      timeout: 4500,
      headers: { "User-Agent": "Mozilla/5.0" },
    });
    const segs = Array.isArray(res.data?.[0]) ? res.data[0] : [];
    const combined = segs
      .map((s) => (Array.isArray(s) ? s[0] || "" : ""))
      .join("")
      .trim();
    if (combined && combined.toLowerCase() !== cleanWord.toLowerCase()) {
      return capitalizeFirst(combined);
    }
  } catch (err) {
    console.warn(`⚠️ Google Translate lỗi cho '${cleanWord}':`, err.message);
  }

  // Tầng 2: Gemini AI (ưu tiên trước MyMemory để dịch sát nghĩa TOEIC & phrasal verbs)
  if (aiService.genAI && process.env.GEMINI_API_KEY) {
    try {
      const model = aiService.genAI.getGenerativeModel({ model: "gemini-2.5-flash" });
      const prompt = `Dịch ngắn gọn (tối đa 8 từ) từ hoặc cụm từ tiếng Anh "${cleanWord}" sang tiếng Việt tự nhiên theo ngữ cảnh TOEIC/công sở/học thuật phổ biến nhất. Chỉ trả về đúng nghĩa tiếng Việt, không giải thích thêm, không dấu ngoặc kép.`;
      const aiRes = await model.generateContent(prompt);
      const translated = aiRes.response
        .text()
        .replace(/["*`\n]/g, "")
        .trim();
      if (translated && translated.toLowerCase() !== cleanWord.toLowerCase()) {
        return capitalizeFirst(translated);
      }
    } catch (err) {
      console.warn(`⚠️ Gemini dịch lỗi cho '${cleanWord}':`, err.message);
    }
  }

  // Tầng 3: MyMemory API (miễn phí, không cần key)
  try {
    const mmUrl = `https://api.mymemory.translated.net/get?q=${encodeURIComponent(cleanWord)}&langpair=en|vi`;
    const mmRes = await axios.get(mmUrl, { timeout: 4500 });
    const candidate = String(mmRes.data?.responseData?.translatedText || "").trim();
    if (
      candidate &&
      candidate.toLowerCase() !== cleanWord.toLowerCase() &&
      !candidate.toUpperCase().includes("MYMEMORY WARNING")
    ) {
      return capitalizeFirst(candidate);
    }
  } catch (err) {
    console.warn(`⚠️ MyMemory lỗi cho '${cleanWord}':`, err.message);
  }

  return "";
}

/**
 * Lấy phiên âm IPA từ Dictionary API.
 * Chỉ lấy khớp đúng từ/cụm từ (không lấy nhầm IPA của riêng chữ đầu tiên cho cụm nhiều từ).
 */
async function fetchPhoneticIPA(rawWord) {
  const cleanWord = String(rawWord || "").trim();
  if (!cleanWord) return "";

  try {
    const dictRes = await axios.get(
      `https://api.dictionaryapi.dev/api/v2/entries/en/${encodeURIComponent(cleanWord.toLowerCase())}`,
      { timeout: 3500 }
    );
    const entry = Array.isArray(dictRes.data) ? dictRes.data[0] : null;
    if (!entry) return "";
    return (
      entry.phonetic ||
      (Array.isArray(entry.phonetics) ? entry.phonetics.find((p) => p && p.text)?.text || "" : "")
    );
  } catch (_) {
    return "";
  }
}

/**
 * Bổ sung tự động cả meaning (tiếng Việt) lẫn phonetic (IPA) nếu đang thiếu.
 */
async function enrichWordFields({ word, meaning = "", phonetic = "" }) {
  const cleanWord = String(word || "").trim();
  const currentMeaning = String(meaning || "").trim();
  const currentPhonetic = String(phonetic || "").trim();

  const needsMeaning = isMissingOrPlaceholderMeaning(currentMeaning, cleanWord);
  const needsPhonetic = !currentPhonetic;

  let nextMeaning = currentMeaning;
  let nextPhonetic = currentPhonetic;

  const [translated, ipa] = await Promise.all([
    needsMeaning ? translateEnToVi(cleanWord) : Promise.resolve(""),
    needsPhonetic ? fetchPhoneticIPA(cleanWord) : Promise.resolve(""),
  ]);

  if (needsMeaning && translated) {
    nextMeaning = translated;
  }
  if (needsPhonetic && ipa) {
    nextPhonetic = ipa;
  }

  return {
    meaning: nextMeaning,
    phonetic: nextPhonetic,
    meaningChanged: nextMeaning !== currentMeaning && Boolean(nextMeaning),
    phoneticChanged: nextPhonetic !== currentPhonetic && Boolean(nextPhonetic),
  };
}

module.exports = {
  isMissingOrPlaceholderMeaning,
  translateEnToVi,
  fetchPhoneticIPA,
  enrichWordFields,
};