/** Turns what Spring answers into Vietnamese that says where the problem is. */

/** First path segment below /api/v1, and the screen it belongs to. */
const AREA_LABEL: Record<string, string> = {
  accounts: "Tài khoản",
  addenda: "Phụ lục hợp đồng",
  attachments: "Tệp đính kèm",
  auth: "Đăng nhập",
  "booking-policy": "Quy định đặt tiệc",
  "business-settings": "Tham số",
  "cancellation-requests": "Hủy bữa",
  contracts: "Hợp đồng",
  customers: "Khách hàng",
  dashboard: "Tổng quan",
  "dish-categories": "Nhóm món",
  dishes: "Món ăn",
  "equipment-issues": "Xuất và thu dụng cụ",
  "equipment-purchases": "Nhập mua dụng cụ",
  "equipment-stock": "Tồn dụng cụ",
  "equipment-types": "Dụng cụ",
  estimates: "Dự toán",
  "ingredient-purchases": "Phiếu nhập nguyên liệu",
  ingredients: "Nguyên liệu",
  "inventory-periods": "Kiểm kê và chốt kỳ",
  meals: "Bữa tiệc",
  "menu-sets": "Set menu",
  "online-payment-requests": "Thanh toán",
  "operational-policy": "Tham số vận hành bữa",
  orders: "Đơn đặt tiệc",
  "price-proposal-batches": "Đề xuất giá",
  "price-proposal-lines": "Đề xuất giá",
  "refund-obligations": "Hoàn tiền",
  reports: "Báo cáo",
  reviews: "Đánh giá",
  services: "Dịch vụ",
  staff: "Nhân viên",
  "staff-assignments": "Phân công",
};

/** Accepting an order is what issues its contract. */
const ISSUANCE_AREA = "Phát hành hợp đồng";

export function errorArea(url: string): string | undefined {
  const [segment, ...rest] = url.split("/api/v1/")[1]?.split(/[/?]/) ?? [];
  if (segment === "orders" && rest.includes("acceptance")) {
    return ISSUANCE_AREA;
  }
  if (segment === "meals" && rest.includes("equipment-issue-plan")) {
    return "Số dụng cụ đã giữ";
  }
  return segment ? AREA_LABEL[segment] : undefined;
}

/** Items of a list field, shown with their position. */
const ITEM_LABEL: Record<string, string> = {
  answers: "Câu hỏi",
  depositRefundTiers: "Bậc hoàn cọc",
  dishes: "Món",
  dishIds: "Món",
  lines: "Dòng",
  meals: "Bữa",
  mealIds: "Bữa",
  services: "Dịch vụ",
  surcharges: "Phụ thu",
};

const FIELD_LABEL: Record<string, string> = {
  accepted: "Chấp thuận",
  actualClosingQuantity: "Lượng thực tế cuối kỳ",
  address: "Địa chỉ",
  agreedAdditionalCharge: "Phí phát sinh đã thỏa thuận",
  agreedSurcharge: "Phụ thu đã thỏa thuận",
  amount: "Số tiền",
  contactName: "Người liên hệ",
  countedAt: "Thời điểm đếm",
  currentPassword: "Mật khẩu hiện tại",
  currentPrice: "Giá hiện tại",
  customerAddress: "Địa chỉ khách hàng",
  customerPhone: "Số điện thoại khách",
  decision: "Quyết định",
  distanceKm: "Khoảng cách (km)",
  endsAt: "Giờ kết thúc",
  equipmentEndsAt: "Dụng cụ đến",
  equipmentStartsAt: "Dụng cụ từ",
  eventType: "Loại tiệc",
  from: "Từ ngày",
  fromMonth: "Từ tháng",
  imageId: "Ảnh",
  name: "Tên",
  notes: "Ghi chú",
  password: "Mật khẩu",
  phone: "Số điện thoại",
  quantity: "Số lượng",
  rate: "Định mức",
  reason: "Lý do",
  referenceCode: "Mã chứng từ",
  roles: "Vai trò",
  servingTables: "Số bàn ăn",
  setupTables: "Số bàn bày cùng lúc",
  setupChairs: "Số ghế",
  signedAt: "Ngày ký",
  standardPrice: "Đơn giá",
  standardUnit: "Đơn vị",
  startsAt: "Giờ bắt đầu",
  supplierName: "Nhà cung cấp",
  task: "Công việc",
  temporaryPassword: "Mật khẩu tạm",
  terms: "Điều khoản hợp đồng",
  to: "Đến ngày",
  toMonth: "Đến tháng",
  transactionDate: "Ngày giao dịch",
  type: "Loại",
  unit: "Đơn vị",
  unitPrice: "Đơn giá",
};

/** "meals[0].servingTables" becomes "Bữa 1, Số bàn ăn". Names without a label are left out. */
export function fieldLabel(path: string): string {
  return path
    .split(".")
    .map((part) => {
      const [, name, index] = /^([^[]+)(?:\[(\d+)\])?/.exec(part) ?? [];
      if (index !== undefined) {
        return `${ITEM_LABEL[name] ?? "Mục"} ${Number(index) + 1}`;
      }
      return FIELD_LABEL[name] ?? ITEM_LABEL[name];
    })
    .filter(Boolean)
    .join(", ");
}

const TECHNICAL_TEXT =
  /\b(?:java|javax|jakarta|org|com|tools)\.\w+|\w+Exception\b|\bSQL\b|\bconstraint\b/i;

/** Text from a framework or the database: English only, or naming code. Never shown to users. */
const isTechnical = (text: string) =>
  /^[\x20-\x7e\s]*$/.test(text) || TECHNICAL_TEXT.test(text);

/** Default messages of Spring's validator, which has no Vietnamese bundle. */
const VALIDATION_MESSAGES: [RegExp, string][] = [
  [/^must not be (?:null|blank|empty)$/, "chưa nhập"],
  [/^must be greater than or equal to (.+)$/, "phải từ $1 trở lên"],
  [/^must be less than or equal to (.+)$/, "không được quá $1"],
  [/^must be greater than (.+)$/, "phải lớn hơn $1"],
  [/^must be less than (.+)$/, "phải nhỏ hơn $1"],
  [/^size must be between (\d+) and (\d+)$/, "độ dài phải từ $1 đến $2"],
  [/^must match /, "sai định dạng"],
  [/^numeric value out of bounds/, "số vượt quá giới hạn cho phép"],
  [/^must be true$/, "chưa được xác nhận"],
];

export function validationMessage(message: string): string {
  const known = VALIDATION_MESSAGES.find(([pattern]) => pattern.test(message));
  if (known) return message.replace(known[0], known[1]);
  return isTechnical(message) ? "chưa hợp lệ" : message;
}

const STATUS_MESSAGE: Record<number, string> = {
  400: "Yêu cầu không hợp lệ.",
  404: "Không tìm thấy dữ liệu trên máy chủ.",
  405: "Máy chủ không hỗ trợ thao tác này.",
  413: "Tệp tải lên quá lớn.",
  415: "Định dạng tệp không được hỗ trợ.",
  500: "Máy chủ đang gặp lỗi. Vui lòng thử lại sau.",
  502: "Không kết nối được máy chủ. Vui lòng thử lại sau.",
  503: "Máy chủ đang tạm ngưng. Vui lòng thử lại sau.",
};

/** Our own messages are Vietnamese; anything else is replaced by one for the status. */
export const readableDetail = (status: number, detail: string): string =>
  isTechnical(detail)
    ? (STATUS_MESSAGE[status] ?? "Có lỗi xảy ra. Vui lòng thử lại.")
    : detail;
