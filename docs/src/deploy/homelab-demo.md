# Homelab demo operator procedure

## Phạm vi và trạng thái

Đây là hướng dẫn cho demo được phê duyệt riêng, không phải xác nhận production.
Homelab đã được triển khai và kiểm tra một phần; kiểm thử browser, các workflow,
di chuyển dữ liệu và toàn bộ acceptance vẫn chưa hoàn tất.
Chỉ dùng dữ liệu thử nghiệm không nhạy cảm: bucket công khai có thể làm lộ cả hợp đồng,
chứng từ thanh toán và hoàn tiền cho bất kỳ ai có URL. HTTPS không biến demo thành
môi trường production. Đăng ký công khai có thể liên kết khách hàng bằng tên và số
điện thoại đã biết mà không xác minh quyền sở hữu số điện thoại.

## Quyền sở hữu và điều kiện tiên quyết

- Repository ứng dụng sở hữu `deploy/`: PostgreSQL, backend, web, route, image digest
  và các Secret được mã hóa. Repository homelab sở hữu namespace, Flux source và
  Kustomization tại `kubernetes/apps/mastercookvn/`, cùng gateway, RustFS và cấu hình
  SOPS chung. Hai tài nguyên Flux đã được bật sau phê duyệt rollout; không thay đổi
  trạng thái reconcile nếu chưa được phép. Xác nhận namespace, gateway, RustFS, substitution
  `clustersetting`, quyền giải mã và thứ tự sẵn sàng trước khi tiếp tục; chưa có
  dependency liên Kustomization được khai báo.
- Kiểm tra quyền Flux đọc repository ứng dụng `main`, quyền Actions ghi GHCR và đẩy
  `main`, quy tắc bảo vệ nhánh, quyền kéo image từ cluster và tính khả dụng của
  image. Không suy luận các quyền này từ cấu hình cục bộ.
- `deploy/kustomization.yaml` còn hai tag `release-required`; phải thay bằng digest
  đã được xác minh. PostgreSQL dùng `postgres:18`, tag có thể thay đổi: cũng cần pin
  digest đã xác minh trước rollout. Xác nhận local-path, scheduling và dung lượng.
- Kiểm thử migration và khởi động API trên PostgreSQL 18 dùng một lần chưa hoàn tất,
  kể cả integration test seed. Với database đã tồn tại, kiểm tra `flyway_schema_history`
  chỉ đọc và lịch sử V8 trước; cần chiến lược forward-only được duyệt cho đúng lịch sử.
  Không sửa checksum, giả lập lịch sử, đổi tên migration đã áp dụng hoặc reset dữ liệu.
  Xem `backend/AUTHENTICATION.md` để drain API và giao dịch trước migration, tránh
  chạy lẫn giao thức xác thực cũ/mới; rollback cũng cần drain và đánh giá tương thích.
- Chưa có backup PostgreSQL theo phạm vi demo được chấp nhận: toàn bộ dữ liệu có thể
  mất khi node, đĩa hoặc volume hỏng. Nếu dữ liệu cần giữ lại, dừng và thống nhất
  phương án backup, restore và kiểm thử trước khi triển khai. PVC và namespace có
  annotation Flux chống prune, nhưng không chống xóa thủ công, xóa PV, reclaim hoặc
  hỏng đĩa. Không xóa PVC hay namespace để rollback; xác nhận annotation đã được áp dụng
  trước khi bỏ tài nguyên khỏi inventory. Không scale PostgreSQL quá một replica hoặc
  force-delete pod khi tiến trình cũ có thể còn chạy: `ReadWriteOnce` không fencing.

## Secret và RustFS

Chỉ sau khi được phép, tạo Kubernetes Secret bằng SOPS/age trong môi trường riêng tư,
không ghi plaintext vào repository, Git, log, terminal history hay artifact.
Repository ứng dụng có `.sops.yaml` cho `deploy/*.sops.yaml`, dùng recipient age công
khai hiện tại của homelab; quy tắc của homelab không tự áp dụng cho repository này.
Xác nhận Flux `sops-age` có identity tương ứng trước rollout.
Các Secret cần có `apiVersion: v1`, `kind: Secret`, `metadata.namespace: mastercookvn`,
tên và key như bảng dưới; có thể dùng `stringData` plaintext hoặc `data` base64
trong tệp nguồn riêng tư. Base64 không phải mã hóa.

| Secret                 | Key bắt buộc                                                                       |
| ---------------------- | ---------------------------------------------------------------------------------- |
| `postgres-credentials` | `username`, `password`                                                             |
| `backend-credentials`  | `jwt-secret`, `auth-rate-limit-secret`, `storage-access-key`, `storage-secret-key` |

Hai Secret đã được mã hóa offline và đưa vào Kustomize. Cần xác minh quyền và phạm vi
credentials RustFS trước rollout. Mật khẩu PostgreSQL chỉ dùng để khởi tạo data
directory rỗng.

Khi mở `deploy/*.sops.yaml` bằng cấu hình Neovim của project, `<localleader>d` giải
mã trong buffer; `:write` mã hóa trước khi ghi, và `<localleader>e` ghi rồi thay
nội dung buffer bằng ciphertext. Cấu hình dùng identity tại
`~/projects/homelab/secret/age.agekey`, tắt swap, persistent undo và backup cho
buffer đó. Plaintext vẫn hiện trong bộ nhớ và có thể bị plugin, clipboard hoặc công
cụ bên ngoài lưu lại; chỉ dùng môi trường tin cậy.

Ví dụ cho từng Secret: tạo tệp YAML nguồn trong thư mục riêng có quyền chỉ owner,
không nằm trong repository; không nhập giá trị vào tham số lệnh. Chạy SOPS ghi ra
một tệp tạm trong cùng thư mục riêng, rồi chỉ sau khi lệnh thành công và đã kiểm tra
an toàn, đưa ciphertext vào một đường dẫn mới dưới `deploy/`:

```sh
sops --encrypt \
  --age age1ytym5g6mxf0974syp2g2ecrh0y74tnl0u9ee4xm8caawhyv25pls3f2sy4 \
  --encrypted-regex '^(data|stringData)$' \
  --input-type yaml --output-type yaml \
  /secure/private/postgres-credentials.yaml \
  > /secure/private/postgres-credentials.enc.yaml
```

Lặp lại với tệp backend và tên output riêng. Kiểm tra cả `data` lẫn `stringData`,
nếu có, chỉ chứa giá trị `ENC[...]` và có metadata `sops`; không in secret, bản giải
mã hoặc so sánh plaintext ra terminal hay log. Các trường metadata khác không được
mã hóa: không đặt thông tin nhạy cảm vào đó. Xác nhận decrypt bằng identity của
Flux theo quy trình an toàn được duyệt mà không hiển thị plaintext; việc mã hóa
offline không chứng minh cluster giải mã được. Kiểm tra tệp đích không tồn tại trước
khi chuyển ciphertext để không ghi đè công việc khác, thêm Secret mới vào
`deploy/kustomization.yaml` khi cần, rồi review trước khi commit được phê duyệt. Xóa tệp
nguồn và tệp tạm theo policy; nếu SOPS thất bại, không sử dụng output một phần.

`jwt-secret` và `auth-rate-limit-secret` phải được tạo độc lập, mỗi giá trị base64
giải mã ít nhất 32 byte. Các instance API dùng chung bộ đếm phải dùng cùng rate-limit
secret và policy, đồng hồ đồng bộ. Thay Secret PostgreSQL không xoay mật khẩu role
trong database đã khởi tạo; credentials khởi tạo chỉ áp dụng cho data directory rỗng.
Không đặt credentials thật trong ví dụ hoặc báo cáo.

Sau phê duyệt riêng, tạo bucket `mastercookvn-assets` trên RustFS, cấu hình anonymous
read chỉ với dữ liệu thử nghiệm không nhạy cảm, và cấp credentials write/delete giới
hạn theo bucket nếu hệ thống hỗ trợ. Nếu chỉ dùng được root credentials, cần đánh giá
và chấp nhận rủi ro đặc quyền riêng trước khi dùng. Backend ghi qua S3 endpoint nội bộ
`http://rustfs-svc.rustfs.svc.cluster.local:9000` và trả URL công khai dưới
`https://rustfs-api.kevinnitro.id.vn/mastercookvn-assets`; URL này không được ký.
Việc tạo bucket, policy, scope, upload, TLS và truy cập từ browser đều chưa được xác minh.

Luồng media của Next.js khác với attachment backend: khi đủ biến `MEDIA_S3_BUCKET`,
`MEDIA_S3_REGION`, `MEDIA_S3_ACCESS_KEY_ID`, `MEDIA_S3_SECRET_ACCESS_KEY` và endpoint
tùy chọn, `/api/media/<key>` chuyển hướng 307 tới GET presigned có hạn 15 phút;
thiếu cấu hình thì chuyển tới `/images/<key>` cục bộ. Manifest web hiện không cấu
hình luồng này. Endpoint được ký phải truy cập được từ browser bên ngoài; không đổi
hostname sau khi ký và không ghi URL đã ký vào log. Cần kiểm tra riêng tính tương
thích, object tồn tại, TLS và đường mạng trước khi sử dụng.

## Cấu hình web, mạng và giới hạn

Web đọc `API_PUBLIC_URL=https://mastercookvn-api.kevinnitro.id.vn` lúc chạy ở phía
server và cung cấp qua `GET /api/config` với `Cache-Control: no-store`; URL thiếu
hoặc không hợp lệ trả 503. Browser gọi API trực tiếp qua origin khác, không qua web
proxy; server Next.js cũng phải tới được public API cho xác thực. Backend phải cho phép
origin chính xác `https://mastercookvn.kevinnitro.id.vn` qua `APP_CORS_ALLOWED_ORIGINS`.
`NEXT_PUBLIC_SITE_URL` được nhúng lúc build; workflow web hiện đặt public web origin,
thay biến runtime không sửa được image đã build.

Kiểm tra DNS, route gateway, chứng chỉ và truy cập từ browser sau khi được phép.
Rate limiting dùng địa chỉ kết nối trực tiếp, không tin forwarded headers: gateway và
Next.js có thể chia sẻ cùng hạn mức IP. Không bật tin forwarded headers nếu chưa
review ranh giới trusted proxy. Một số workflow chưa kết nối backend và dữ liệu vẫn
nằm trong browser-local state; seed database không tạo hay đồng bộ dữ liệu browser đó.
Ảnh món ăn từ API dùng `imageUrl` do backend trả. Không coi mọi chức năng hay upload
đã hoàn thiện.

## Release, kiểm tra và rollback

Sau khi hoàn tất các điều kiện trên và được phê duyệt triển khai:

1. Kiểm tra target và lịch sử database; drain theo `backend/AUTHENTICATION.md`, sau đó
   chỉ định digest đã xác minh và Secret mã hóa. Review thay đổi ở cả hai repository.
   Commit và bỏ suspend Flux source/application có chủ đích theo quy trình GitOps được
   duyệt; không xóa namespace hoặc volume để thử lại.
2. Trên GitHub Actions, chạy thủ công workflow `Backend` hoặc `Web` từ `main`, chọn
   `release=true`; `tag` tùy chọn, mặc định là commit SHA. Workflow kiểm thử commit
   được chọn, publish image lên GHCR rồi cập nhật digest và source watermark trong
   `deploy/.image-sources.yaml` trên `main`. Theo dõi cả bước publish lẫn cập nhật Git:
   publish thành công không đảm bảo GitOps push thành công. Không có tag `latest` tự động.
3. Job release cùng image được serialize nhưng pending job có thể bị thay thế và thứ
   tự không đảm bảo FIFO. Watermark ngăn source cũ ghi đè source mới, không phân biệt
   hai build của cùng source: tránh chạy chồng các rebuild cùng source khi digest cuối
   cùng quan trọng. Không force-push hoặc viết lại lịch sử watermark.
4. Kiểm tra Flux source và Kustomization đã reconcile đúng revision, trạng thái pod,
   sự kiện, log không chứa secret và digest image đang chạy so với digest được duyệt.
   Kiểm tra migration, kết nối database, API, CORS, đăng nhập, upload và browser bằng
   dữ liệu thử nghiệm sau khi được phép. Probe TCP backend chỉ chứng minh có listener;
   `/api/health` của web không kiểm tra dependency. Cả hai không chứng minh ứng dụng
   đã sẵn sàng về chức năng.
5. Nếu lỗi, dừng rollout và điều tra. Rollback source cũ không được workflow release
   bình thường hỗ trợ: cần thay digest và watermark cùng nhau bằng thay đổi GitOps
   thủ công được duyệt, sau khi drain và review tương thích schema, xác thực và yêu cầu
   thu hồi token family theo `backend/AUTHENTICATION.md`. Không tự downgrade schema,
   reset database hoặc xóa PVC; rollback image không khôi phục dữ liệu đã mất.

## Manager ban đầu

Theo [hướng dẫn cấp và khôi phục manager](https://github.com/mastercookvn/mastercookvn/blob/main/backend/README.md#operator-only-manager-provisioning-and-recovery)
sau khi xác nhận target, migration và lịch sử manager. Thiết lập datasource bằng cơ chế
quản lý secret của operator. Tạo tệp mật khẩu UTF-8 thông thường, chỉ owner đọc được,
trong thư mục riêng của operator, không có newline cuối; không để mật khẩu trong shell
history, tham số lệnh hoặc log. Chọn mật khẩu thỏa policy, đặt `BACKEND_JAR` tới
executable đã build và chạy không có tham số:

```sh
SPRING_PROFILES_ACTIVE=bootstrap-admin \
APP_BOOTSTRAP_ADMIN_ACTION=provision \
APP_BOOTSTRAP_ADMIN_DISPLAY_NAME='Demo manager' \
APP_BOOTSTRAP_ADMIN_PHONE='<operator-selected-phone>' \
APP_BOOTSTRAP_ADMIN_PASSWORD_FILE=/secure/private/manager-password \
java -jar "$BACKEND_JAR"
```

Provision chỉ hoạt động trước khi có _bất kỳ_ lần gán manager nào, không phải chỉ
khi không có manager đang hoạt động. Nếu không rõ lịch sử, dừng để review. Khi mọi
manager đều inactive, recovery cần `APP_BOOTSTRAP_ADMIN_ACTION=recover` và
`APP_BOOTSTRAP_ADMIN_ACCOUNT_ID` của manager hiện có; thao tác này reset tài khoản
và thu hồi token family của tài khoản. Không xóa guard hoặc gán role để vượt qua.
Xóa tệp mật khẩu an toàn theo policy sau khi dùng. Không kết hợp bootstrap profile
với API hoặc seed profile.

## Demo seed

Profile riêng `seed-catalog` cung cấp 5 category, 195 dish, 222 ingredient và
1.507 recipe line. Giá và công thức chỉ để minh họa, không được chuyên gia xác minh.
Profile không tạo equipment type, kỳ kho, tài khoản, đơn hàng hoặc dữ liệu browser-local.

Đọc [catalog seeding runbook](https://github.com/mastercookvn/mastercookvn/blob/main/backend/docs/catalog-seeding.md)
trước khi chạy: xác minh target, migration và dữ liệu hiện có, review rủi ro không có
backup, và chọn maintenance window. Dry-run chỉ xác thực dữ liệu đóng gói; không kiểm tra
xung đột database. Chỉ chạy apply với phê duyệt target riêng và cấu hình datasource
được bảo vệ. Không kết hợp profile này với API hoặc bootstrap.

Homelab đã chạy `catalog-v1` trên PostgreSQL 18 và nhận `ALREADY_APPLIED` khi chạy lại;
điều này không thay thế kiểm thử rollback và bảo toàn chỉnh sửa trên database dùng một lần.
Marker khớp không khôi phục dữ liệu bị sửa hoặc xóa; marker khác gây lỗi. Không xóa marker
hoặc catalog để vượt qua xung đột. Khởi động ứng dụng bình thường không chạy seed.
