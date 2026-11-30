import { useState, useEffect } from "react";
import { adminFetch } from "../utils/adminApi";

export default function LearningAnalytics() {
  const [dash, setDash] = useState({ vocabByCategory: [], quizActivity7Days: [], topStudents: [], totalQuizzes: 0, avgRecentAccuracy: 0 });

  useEffect(() => {
    adminFetch("/api/stats/dashboard")
      .then((r) => (r.ok ? r.json() : null))
      .then((d) => { if (d) setDash(d); })
      .catch(() => {});
  }, []);

  const cats = dash.vocabByCategory || [];
  const maxCat = Math.max(1, ...cats.map((c) => c.count));
  const top = dash.topStudents || [];
  const maxXp = Math.max(1, ...top.map((s) => s.xp || 0));

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-[28px] font-extrabold text-[#0F172A]">Learning Analytics</h1>
        <p className="text-sm text-[#64748B]">Phân tích chuyên sâu kho từ vựng theo chủ đề TOEIC, mức độ luyện tập và phân bố XP học viên.</p>
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        <div className="soft-card p-6">
          <h2 className="text-[18px] font-bold text-[#0F172A]">Phân bố từ vựng theo chủ đề TOEIC</h2>
          <p className="text-xs text-[#64748B] mb-5">Tổng số từ vựng hiện có trong từng nhóm kiến thức</p>
          <div className="space-y-4">
            {cats.map((c) => (
              <div key={c.category}>
                <div className="flex justify-between text-xs mb-1.5">
                  <span className="font-semibold text-[#0F172A]">{c.category}</span>
                  <span className="font-bold text-[#2563EB]">{c.count} từ</span>
                </div>
                <div className="w-full h-2.5 bg-slate-100 rounded-full overflow-hidden">
                  <div className="h-full primary-gradient rounded-full" style={{ width: `${Math.max(5, Math.round((c.count / maxCat) * 100))}%` }} />
                </div>
              </div>
            ))}
          </div>
        </div>

        <div className="soft-card p-6">
          <h2 className="text-[18px] font-bold text-[#0F172A]">So sánh XP &amp; Tiến độ Top học viên</h2>
          <p className="text-xs text-[#64748B] mb-5">Đánh giá mức độ gắn kết thông qua điểm XP và số bài Quiz</p>
          <div className="space-y-4">
            {top.map((s) => (
              <div key={s.id}>
                <div className="flex justify-between text-xs mb-1.5">
                  <span className="font-semibold text-[#0F172A]">{s.name} ({s.quizzesCount} Quiz · {s.wordsLearned} từ)</span>
                  <span className="font-bold text-[#2563EB]">{s.xp.toLocaleString()} XP</span>
                </div>
                <div className="w-full h-2.5 bg-slate-100 rounded-full overflow-hidden">
                  <div className="h-full bg-[#3B82F6] rounded-full" style={{ width: `${Math.max(6, Math.round((s.xp / maxXp) * 100))}%` }} />
                </div>
              </div>
            ))}
          </div>
        </div>
      </div>
    </div>
  );
}
