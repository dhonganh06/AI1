chỉ cần ở mapdata thay đổi level count từ 3 thành 9,
logic:
bổ sung thêm tọa độ ở LevelSecect;
ở trong gamemap thì đặt từ level 1 đến 3 thì ăn ảnh ...1 cứ như vậy

## Thực nghiệm MCTS/UCT

Mở PowerShell tại thư mục gốc của dự án, sau đó biên dịch và chạy chương trình
thực nghiệm:

```powershell
javac -encoding UTF-8 -d bin --module-path javafx-sdk-25.0.5\lib --add-modules javafx.controls -sourcepath . src\Ai\MctsExperiment.java
java --module-path javafx-sdk-25.0.5\lib --add-modules javafx.controls -cp bin src.Ai.MctsExperiment 10 20261130 50,100,250,500
```

Các tham số lần lượt là: số ván cho mỗi cấu hình, seed ngẫu nhiên và danh sách
số iteration, ngăn cách bằng dấu phẩy. Kết quả được lưu trong `results\mcts`:

- `c_sweep.csv` và `c_vs_win_rate.svg`: kết quả rollout heuristic với
  `c = 0.5, 1.0, 1.4, 2.0`.
- `rollout_comparison.csv` và `rollout_vs_win_rate.svg`: so sánh rollout ngẫu
  nhiên với rollout heuristic, dùng `c = sqrt(2)`.

MCTS luân phiên đánh trước và đánh sau. Đối thủ được giữ giống nhau trong mọi
cấu hình: nếu có thể thắng ngay thì sẽ đánh thắng, nếu đối phương sắp thắng
thì sẽ chặn, còn lại ưu tiên nước gần trung tâm. Tỷ lệ thắng được tính bằng số
ván thắng chia cho tổng số ván; số ván hòa và thua cũng được ghi lại. Nên chạy
nhiều ván hơn để kết quả ổn định hơn. Khi so sánh các cấu hình, hãy giữ seed và
chiến lược của đối thủ không đổi.

Nước đi cuối cùng ở nút gốc được chọn theo số lượt thăm `N` lớn nhất, thay vì
giá trị thưởng trung bình `W/N` lớn nhất. Trong quá trình tìm kiếm, UCT đã dùng
thưởng trung bình để cân bằng giữa khai thác và khám phá. Khi kết thúc, chọn
nước có `N` lớn nhất sẽ ưu tiên nước đã được mô phỏng nhiều hơn, tránh chọn
một nước chỉ vì một vài mô phỏng tình cờ cho kết quả trung bình cao.

Rollout heuristic tạo ra các kết quả mô phỏng có định hướng hơn so với cách
đánh ngẫu nhiên. Điều này cho thấy một hàm đánh giá vị trí có thể giúp cải
thiện quá trình tìm kiếm: value network ước lượng kết quả có khả năng xảy ra
từ một thế cờ mà không cần mô phỏng toàn bộ các nước còn lại. Thực nghiệm này
dùng heuristic được viết thủ công, không phải value network đã được huấn luyện;
kết quả cũng không chứng minh MCTS sẽ không bao giờ thua.