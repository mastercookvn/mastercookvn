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
- `deploy/kustomization.yaml` đã khai báo digest backend và web; xác minh digest thực tế
  đang chạy và digest được duyệt, không suy luận từ repository. PostgreSQL dùng `postgres:18`,
  tag có thể thay đổi: cũng cần pin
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
1.507 recipe line; `operations-v1` bổ sung 4 equipment type, 11 Staff độc lập và
3 service dọn dẹp, trang trí cổng, karaoke. `food-cost-v1` bổ sung demo food cost cố
định cho ngày 2026-12-29, không tính mốc động theo đồng hồ: kỳ 09/2026 đã chốt không
có doanh thu bữa (food cost thực tế chưa xác định), kỳ 10/2026 đã chốt 35% kèm chấp
nhận food cost mục tiêu có hiệu lực ngay, kỳ 11/2026 đã chốt 9% không có chấp nhận,
và đợt đề xuất giá 12/2026 đang mở với giá tăng/giảm/không đổi cùng một số quyết định
chấp nhận, chỉnh, bỏ qua và chờ xử lý; hai đơn demo dùng kênh `ON_BEHALF` do tài
khoản tư vấn tạo cho hồ sơ khách riêng, không tạo hoặc liên kết tài khoản. Seed tạo
khách hàng, đơn, bữa đã phục vụ, phiếu nhập, kiểm kê, cấu hình và chấp nhận mục tiêu
thật trong database; không tạo tài khoản, hợp đồng, thanh toán, menu set hoặc dữ liệu
browser-local. `food-cost.json` ghi rõ `countConvention`
`OMITTED_CATALOG_INGREDIENTS_ZERO`: mỗi kỳ liệt kê tường minh mọi nguyên liệu có tồn
đầu hoặc phát sinh nhập (kể cả lượng đóng 0), các nguyên liệu còn lại được hiểu là 0
có chủ đích và được ghi đủ dòng kiểm kê cho cả 222 nguyên liệu khi apply; validator
từ chối nếu thiếu dòng kiểm kê cho nguyên liệu có hoạt động. Giá, số lượng, công thức
và số điện thoại Staff là ví dụ phi thương mại; công thức chưa được chuyên gia xác
minh. Bootstrap manager và cấp tài khoản là thao tác riêng; khởi động thông thường
không chạy seed.

`showcase-v1` bổ sung phần các bộ trên để trống: 6 set thực đơn, 5 equipment type, 13 Staff,
5 service và 4 đơn `ON_BEHALF` đang chờ xử lý với 5 bữa từ 17/01/2027 đến 07/03/2027 (đơn một
bữa, đơn hai bữa mỗi bữa 10 bàn, bữa phục vụ hai lượt 30 bàn ăn trên 15 bàn dựng). Các đơn
chưa có khảo sát, hợp đồng hoặc thanh toán để đi tiếp quy trình từ đầu. Bộ này ghi trong
transaction riêng sau ba bộ kia; cần apply trước 17/01/2027.

`APP_SEED_CATALOG_DATASETS` chọn tập con của `catalog,operations,foodCost,showcase` (mặc định cả
bốn; tên không phân biệt hoa thường, mục rỗng/trùng/không biết bị từ chối). Bộ không chọn in
`SKIPPED`, không bị kiểm tra marker/checksum và không bị ghi. `foodCost` cần `catalog` hiện có
hoặc được chọn cùng lượt; `showcase` cần `catalog` và `operations` hiện có hoặc được chọn cùng
lượt; thiếu dependency dừng với `MISSING_DEPENDENCY` trước khi ghi bất kỳ dữ liệu nào. Trên database
homelab đã seed trước đó với marker catalog/operations cũ, có thể dùng
`APP_SEED_CATALOG_DATASETS=showcase` sau preflight để bổ sung riêng showcase mà không sửa hay đối
chiếu checksum của các marker cũ.

**Cảnh báo apply:** apply không chỉ là ghi dữ liệu demo: lệnh chạy migration schema,
khóa các bảng danh mục, vận hành, khách/đơn, nhập/kho, cấu hình và đề xuất giá, ghi
cấu hình/chấp nhận food cost và thay đổi giá nguyên liệu hiện hành (theo dòng được
chấp nhận/chỉnh trong đề xuất tháng 12). Chỉ dùng database demo được owner phê duyệt:
database cô lập dùng một lần, bản khôi phục demo đã duyệt, hoặc database demo homelab đang
triển khai (`mastercookvn`) khi có phê duyệt rõ ràng. Với database homelab đang triển khai,
được phép dùng datasource `jdbc:postgresql://postgres:5432/mastercookvn` và Secret
`postgres-credentials` hiện có của API cho Job seed sau khi xác nhận target; luôn inject
credentials qua `secretKeyRef`/biến môi trường, không in giá trị ra lệnh, log hay output.
Không chạy trên dữ liệu vận hành thật hoặc production. Phải preflight chỉ đọc
target/lịch sử migration/marker của các bộ được chọn/sáu account và xác nhận không có xung
đột với dữ liệu hiện có (kỳ kho, cấu hình/chấp nhận, phiếu nhập/bữa trong các tháng demo,
đợt đề xuất tháng 12 hoặc xung đột khách/đơn/menu-set/nhân sự/danh mục); cần owner phê
duyệt và cửa sổ yên tĩnh, dừng khi có xung đột; không xóa/sửa marker hoặc reset database
để vượt qua xung đột. Nếu dữ liệu cần giữ, thống nhất phương án backup/restore trước khi chạy.

Đọc [catalog seeding runbook](https://github.com/mastercookvn/mastercookvn/blob/main/backend/docs/catalog-seeding.md)
trước khi chạy: xác minh target, migration và dữ liệu hiện có, review rủi ro không có
backup, và chọn maintenance window. Dry-run chỉ xác thực dữ liệu đóng gói; không kiểm tra
xung đột database. Chỉ chạy apply với target demo được owner phê duyệt (cô lập hoặc
deployed homelab), datasource/Secret cấu hình qua biến môi trường hoặc `secretKeyRef`.
Không kết hợp profile này với API hoặc bootstrap.

Lịch sử ghi nhận homelab đã chạy catalog, operations và food-cost; marker catalog cũ có thể khác
checksum manifest hiện tại. Không sửa checksum, xóa marker hoặc reset dữ liệu để ép khớp. Khi thêm
bộ mới vào database đã seed, sau preflight dùng `APP_SEED_CATALOG_DATASETS` chọn đúng bộ còn thiếu
(ví dụ `showcase`) để giữ nguyên các marker cũ. Trước thay đổi seed/migration, chạy kiểm thử
integration trên PostgreSQL 18 dùng một lần hoặc target demo đã duyệt; dừng khi có xung đột.

Trước thao tác ghi, xác nhận context, namespace, image digest đang chạy, service PostgreSQL
và tên/key Secret chỉ bằng metadata; không hiển thị nội dung Secret. `deploy/backend.yaml`
tham chiếu `jdbc:postgresql://postgres:5432/mastercookvn` và Secret `postgres-credentials`
với key `username`, `password` cho API vận hành. Với phê duyệt rõ ràng của owner, seed Job có thể
dùng chính datasource và Secret này trên database demo homelab, hoặc dùng datasource/Secret riêng
cho database demo cô lập; luôn xác nhận lại target với cluster trước khi chạy. Đối chiếu marker
của các bộ được chọn, sáu account và toàn bộ migration đang chờ, bao gồm lịch sử V8.
Account preflight chạy khi có bộ được chọn chưa có marker; không sửa tài khoản để vượt kiểm tra.
Không chạy Job khi bất kỳ điều kiện nào chưa rõ hoặc chưa được duyệt.

Sau khi hoàn tất các gate và release image theo workflow ở trên, operator có thể review
Job một lần dưới đây. Thay namespace, tên Job, digest image đã được duyệt và target
datasource/Secret bằng giá trị đã xác minh; ví dụ dưới dùng database demo homelab và
`postgres-credentials` sau khi owner phê duyệt. Với database cô lập hãy thay bằng
datasource/Secret riêng. Có thể bật `APP_SEED_CATALOG_DATASETS` để chỉ áp dụng các bộ cần thêm
(ví dụ `showcase`); mặc định cả bốn. Không thêm Job vào Kustomization hoặc sửa Deployment API
để chạy seed.

```yaml
apiVersion: batch/v1
kind: Job
metadata:
  name: catalog-seed-REPLACE-WITH-UNIQUE-ID
  namespace: mastercookvn
spec:
  backoffLimit: 0
  template:
    spec:
      restartPolicy: Never
      containers:
        - name: seed
          image: ghcr.io/mastercookvn/mastercookvn/backend@sha256:REPLACE-WITH-APPROVED-DIGEST
          env:
            - name: SPRING_PROFILES_ACTIVE
              value: seed-catalog
            - name: APP_SEED_CATALOG_APPLY
              value: "true"
            # Tùy chọn: chỉ áp dụng các bộ cần thêm, ví dụ showcase
            # - name: APP_SEED_CATALOG_DATASETS
            #   value: showcase
            - name: SPRING_DATASOURCE_URL
              value: jdbc:postgresql://postgres:5432/mastercookvn
            - name: SPRING_DATASOURCE_USERNAME
              valueFrom:
                secretKeyRef:
                  name: postgres-credentials
                  key: username
            - name: SPRING_DATASOURCE_PASSWORD
              valueFrom:
                secretKeyRef:
                  name: postgres-credentials
                  key: password
```

Mọi placeholder tên Job/digest phải được thay bằng giá trị đã xác minh; nếu dùng database cô lập,
thay URL và Secret bằng target riêng đã được duyệt. Trong maintenance window được duyệt, theo dõi
kết quả Job và log an toàn; xác minh riêng từng bộ được chọn (`catalog`, `operations`, `foodCost`,
`showcase`) và các bộ không chọn báo `SKIPPED`, dữ liệu mới và catalog cũ không đổi, rồi chạy lại
một Job riêng để xác minh trạng thái mong đợi (`ALREADY_APPLIED` cho bộ đã áp dụng, `SKIPPED` cho
bộ không chọn). Seed food cost dừng an toàn
khi đã có bất kỳ kỳ kho nào (trước, trong hoặc sau các tháng demo), phiếu nhập, bữa,
cấu hình/chấp nhận food cost, đợt đề xuất tháng 12 hoặc giá nguyên liệu liên quan khác
dữ liệu demo; không ghi đè dữ liệu quản lý. Lưu
digest, target đã ẩn thông tin nhạy cảm, trạng thái và bằng chứng; dừng khi lỗi, không
reset dữ liệu. Flyway có thể ghi migration trước transaction seed và không được rollback
cùng transaction đó.
