## PHẦN 1: PHÂN TÍCH KỊCH BẢN ĐA NGƯỜI DÙNG PHỨC TẠP (RACE CONDITION)

### 1. Mô tả kịch bản thực tế
* **Bước 1:** Sản phẩm X ban đầu có tồn kho là `10`.
* **Bước 2:** Người dùng A thêm sản phẩm X vào giỏ hàng với số lượng là `5`. (Hệ thống kiểm tra $5 \le 10$, hợp lệ. Tồn kho thực tế trong DB vẫn giữ nguyên là `10` vì giỏ hàng chỉ là bước giữ chỗ tạm thời).
* **Bước 3:** Người dùng B tiến hành đặt mua thành công và thanh toán `8` sản phẩm X. Lúc này, hệ thống trừ tồn kho thực tế của sản phẩm X xuống còn `2` ($10 - 8 = 2$).
* **Bước 4:** Người dùng A quay lại giỏ hàng và cố gắng tăng số lượng sản phẩm X từ `5` lên `7`.

### 2. Các điểm tiềm ẩn gây lỗi logic nghiêm trọng trong `ShoppingCartService`
Nếu hệ thống không được thiết kế và kiểm thử chặt chẽ, các hành vi sai lệch nghiệp vụ sau sẽ xảy ra:

* **Lỗi 1: Bán lố hàng (Overselling / Phá vỡ tính toàn vẹn tồn kho)**
    * *Hành vi sai:* Hệ thống chỉ kiểm tra số lượng tăng thêm ($7 - 5 = 2$) so với tồn kho hiện tại trong DB (`2`), hoặc tệ hơn là chỉ so sánh tổng số lượng mới (`7`) với tồn kho tại thời điểm thêm vào giỏ ban đầu (`10`).
    * *Hậu quả:* Hệ thống cho phép người dùng A cập nhật lên 7 sản phẩm trong khi DB thực tế chỉ còn 2, dẫn đến tình trạng bán âm kho, không thể giao hàng cho A.
* **Lỗi 2: Không cập nhật giá hiện hành (Stale Price Bug)**
    * *Hành vi sai:* Nếu trong khoảng thời gian giữa Bước 2 và Bước 4, quản trị viên thay đổi giá của sản phẩm X. Khi người dùng A cập nhật số lượng lên 7, hệ thống vẫn giữ nguyên đơn giá cũ của sản phẩm X lưu trong thực thể `CartItem`.
    * *Hậu quả:* Thất thoát doanh thu hoặc vi phạm quy định pháp lý về niêm yết giá.
* **Lỗi 3: Nuốt lỗi ngoại lệ (Swallowed Exception / Trải nghiệm tệ)**
    * *Hành vi sai:* Khi kiểm tra thấy $7 > 2$, hệ thống ném ra `NullPointerException` hoặc lỗi `Database Constraint` chung chung khiến ứng dụng crash, thay vì ném ra một lỗi nghiệp vụ tường minh (như `InsufficientStockException`).

---