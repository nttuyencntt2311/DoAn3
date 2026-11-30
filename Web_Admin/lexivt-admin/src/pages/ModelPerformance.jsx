export default function ModelPerformance() {
  const metrics = [
    { label: "Post-Quiz ROC-AUC", val: "0.7523", sub: "7 đặc trưng · Test set" },
    { label: "Pre-Quiz ROC-AUC", val: "0.7476", sub: "6 đặc trưng · Chống OOD" },
    { label: "Test Accuracy", val: "67.17%", sub: "User-grouped split" },
    { label: "Test LogLoss", val: "0.5923", sub: "EdNet KT1 (1.42M rows)" },
  ];

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-[28px] font-extrabold text-[#0F172A]">Hiệu suất &amp; Độ tin cậy Model AI</h1>
        <p className="text-sm text-[#64748B]">XGBoost 2.0.3 · Huấn luyện trên 1,427,687 tương tác EdNet KT1 (1,000 học viên, GroupShuffleSplit không rò rỉ dữ liệu).</p>
      </div>

      <div className="grid grid-cols-2 lg:grid-cols-4 gap-5">
        {metrics.map((m) => (
          <div key={m.label} className="soft-card soft-card-hover p-5">
            <div className="text-xs font-medium text-[#64748B]">{m.label}</div>
            <div className="text-[30px] font-extrabold text-[#2563EB] mt-2">{m.val}</div>
            <div className="text-xs text-[#64748B] mt-1">{m.sub}</div>
          </div>
        ))}
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        <div className="soft-card p-6">
          <h2 className="text-[18px] font-bold text-[#0F172A]">So sánh 2 mô hình chuyên biệt</h2>
          <p className="text-xs text-[#64748B] mb-4">Tách riêng mô hình trước và sau khi làm bài để loại bỏ lỗi Out-of-Distribution</p>
          <table className="w-full text-left text-xs border-collapse">
            <thead>
              <tr className="border-b border-[#E2E8F0] text-[#64748B] uppercase">
                <th className="py-2.5">Mô hình</th>
                <th className="py-2.5">Số biến</th>
                <th className="py-2.5">Test ROC-AUC</th>
                <th className="py-2.5">Ứng dụng</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-[#E2E8F0]">
              <tr>
                <td className="py-3 font-semibold text-[#0F172A]">ednet_xgboost_model_final.json</td>
                <td className="py-3">7 biến</td>
                <td className="py-3 font-bold text-[#2563EB]">0.7523</td>
                <td className="py-3 text-[#64748B]">Bệnh án XAI &amp; What-If</td>
              </tr>
              <tr>
                <td className="py-3 font-semibold text-[#0F172A]">ednet_xgboost_prequiz_model.json</td>
                <td className="py-3">6 biến</td>
                <td className="py-3 font-bold text-[#2563EB]">0.7476</td>
                <td className="py-3 text-[#64748B]">Thử thách x3 XP &amp; Sổ tay Tiên tri</td>
              </tr>
            </tbody>
          </table>
        </div>

        <div className="soft-card p-6 space-y-3">
          <h2 className="text-[18px] font-bold text-[#0F172A]">Kiểm soát rò rỉ dữ liệu &amp; Responsible AI</h2>
          <ul className="space-y-2 text-xs text-[#64748B] leading-relaxed">
            <li>• <strong className="text-[#0F172A]">User-level Split:</strong> Chia 70/15/15 bằng GroupShuffleSplit theo user_id, đảm bảo 0% trùng học viên giữa Train/Val/Test.</li>
            <li>• <strong className="text-[#0F172A]">Bayesian Smoothing:</strong> Chỉ tính question_difficulty trên tập Train (m=10) để chống Target Leakage.</li>
            <li>• <strong className="text-[#0F172A]">Human-in-the-Loop:</strong> Dự đoán AI chỉ dùng hỗ trợ giáo viên can thiệp sớm, không tự động chấm điểm hay xếp loại học viên.</li>
          </ul>
        </div>
      </div>
    </div>
  );
}
