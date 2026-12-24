import { z } from "zod";

import type { BusinessSettings } from "@/constants/settings";

type NumericKey = Exclude<keyof BusinessSettings, "depositRefundTiers">;

/** Ratios are typed as percents; the stored value is the ratio. */
type FieldUnit = "percent" | "count" | "decimal";

export type SettingField = {
  key: NumericKey;
  /** TS number in the spec; food cost and tax have none. */
  code?: string;
  label: string;
  unit: FieldUnit;
  /** Lowest allowed value in the unit the manager types. */
  min: number;
  /** When true, `min` itself is not allowed. */
  exclusiveMin?: boolean;
  max?: number;
  hint?: string;
};

export type SettingSection = { title: string; fields: SettingField[] };

/** UC-DM-07: every TS01–TS29 value, grouped the way managers look for them. */
export const SETTING_SECTIONS: SettingSection[] = [
  {
    title: "Giá và thuế",
    fields: [
      {
        key: "targetFoodCost",
        label: "Food cost mục tiêu (%)",
        unit: "percent",
        min: 0,
        exclusiveMin: true,
        max: 100,
        hint: "Gợi ý giá bán món. Food cost thực tế sau chốt kỳ không tự ghi đè.",
      },
      {
        key: "taxRate",
        label: "Thuế suất (%)",
        unit: "percent",
        min: 0,
        max: 100,
      },
      {
        key: "holidaySurchargeRate",
        code: "TS28",
        label: "Phụ thu ngày lễ (%)",
        unit: "percent",
        min: 0,
      },
      {
        key: "tetSurchargeRate",
        code: "TS29",
        label: "Phụ thu Tết (%)",
        unit: "percent",
        min: 0,
      },
      {
        key: "moneyRoundingUnit",
        code: "TS26",
        label: "Đơn vị làm tròn tiền (đ)",
        unit: "count",
        min: 0,
        exclusiveMin: true,
      },
      {
        key: "quotationValidityDays",
        code: "TS05",
        label: "Hiệu lực báo giá (ngày)",
        unit: "count",
        min: 0,
        exclusiveMin: true,
      },
    ],
  },
  {
    title: "Đặt tiệc",
    fields: [
      {
        key: "recommendedDishCount",
        code: "TS01",
        label: "Số món khuyến nghị",
        unit: "count",
        min: 0,
        exclusiveMin: true,
        hint: "Ít hơn chỉ cảnh báo, không chặn.",
      },
      {
        key: "minimumAdvanceBookingDays",
        code: "TS08",
        label: "Đặt trước tối thiểu (ngày)",
        unit: "count",
        min: 0,
      },
      {
        key: "maximumAdvanceBookingDays",
        code: "TS09",
        label: "Đặt trước tối đa (ngày)",
        unit: "count",
        min: 0,
        exclusiveMin: true,
      },
      {
        key: "minimumServingTables",
        code: "TS10",
        label: "Số bàn ăn tối thiểu",
        unit: "count",
        min: 0,
        exclusiveMin: true,
      },
    ],
  },
  {
    title: "Cọc và thanh toán",
    fields: [
      {
        key: "minimumDepositRate",
        code: "TS02",
        label: "Cọc tối thiểu (%)",
        unit: "percent",
        min: 50,
        max: 100,
      },
      {
        key: "maximumDepositRate",
        code: "TS03",
        label: "Cọc tối đa (%)",
        unit: "percent",
        min: 50,
        max: 100,
      },
      {
        key: "temporaryHoldHours",
        code: "TS06",
        label: "Hạn giữ chỗ chờ ký và cọc (giờ)",
        unit: "count",
        min: 0,
        exclusiveMin: true,
      },
      {
        key: "qrValidityMinutes",
        code: "TS07",
        label: "Hiệu lực mã QR (phút)",
        unit: "count",
        min: 0,
        exclusiveMin: true,
      },
    ],
  },
  {
    title: "Điều chỉnh hợp đồng",
    fields: [
      {
        key: "dishChangeDeadlineDays",
        code: "TS11",
        label: "Mốc đổi món (ngày trước tiệc)",
        unit: "count",
        min: 0,
      },
      {
        key: "tableChangeDeadlineDays",
        code: "TS12",
        label: "Mốc đổi số bàn (ngày trước tiệc)",
        unit: "count",
        min: 0,
      },
      {
        key: "maximumTableReductionRate",
        code: "TS13",
        label: "Giảm bàn tối đa (%)",
        unit: "percent",
        min: 0,
        max: 100,
      },
    ],
  },
  {
    title: "Vận chuyển",
    fields: [
      {
        key: "freeDeliveryRadiusKm",
        code: "TS15",
        label: "Bán kính miễn phí (km)",
        unit: "decimal",
        min: 0,
      },
      {
        key: "deliveryFeePerKm",
        code: "TS16",
        label: "Phí mỗi km vượt (đ)",
        unit: "count",
        min: 0,
      },
      {
        key: "referenceRadiusKm",
        code: "TS17",
        label: "Bán kính phục vụ tham khảo (km)",
        unit: "decimal",
        min: 0,
        hint: "Chỉ hiển thị, không dùng để chặn đơn.",
      },
    ],
  },
  {
    title: "Nhân sự",
    fields: [
      {
        key: "staffArrivalBeforeHours",
        code: "TS18",
        label: "Có mặt trước tiệc (giờ)",
        unit: "count",
        min: 0,
      },
      {
        key: "maximumWorkingHoursPerDay",
        code: "TS20",
        label: "Giờ làm tối đa mỗi ngày",
        unit: "count",
        min: 0,
        exclusiveMin: true,
        max: 24,
      },
      {
        key: "minimumRestHoursBetweenShifts",
        code: "TS21",
        label: "Nghỉ tối thiểu giữa hai ca (giờ)",
        unit: "count",
        min: 0,
      },
      {
        key: "setupTablesPerServer",
        code: "TS22",
        label: "Bàn bố trí cho một người phục vụ",
        unit: "count",
        min: 0,
        exclusiveMin: true,
      },
      {
        key: "servingTablesPerCook",
        code: "TS23",
        label: "Bàn ăn cho một đầu bếp",
        unit: "count",
        min: 0,
        exclusiveMin: true,
      },
      {
        key: "minimumCooks",
        code: "TS23",
        label: "Số đầu bếp tối thiểu",
        unit: "count",
        min: 0,
        exclusiveMin: true,
      },
      {
        key: "driversPerTenTables",
        code: "TS24",
        label: "Bốc vác cho mỗi 10 bàn",
        unit: "count",
        min: 0,
      },
    ],
  },
  {
    title: "Dụng cụ và tài khoản",
    fields: [
      {
        key: "defaultEquipmentReserveRate",
        code: "TS04",
        label: "Dự phòng dụng cụ mặc định (%)",
        unit: "percent",
        min: 0,
      },
      {
        key: "equipmentCleaningBufferHours",
        code: "TS19",
        label: "Cách ly vệ sinh dụng cụ (giờ)",
        unit: "count",
        min: 0,
      },
      {
        key: "compensationExemptLossRate",
        code: "TS25",
        label: "Hao hụt miễn bồi thường (%)",
        unit: "percent",
        min: 0,
        max: 100,
      },
      {
        key: "maximumFailedLoginAttempts",
        code: "TS27",
        label: "Đăng nhập sai tối đa (lần)",
        unit: "count",
        min: 0,
        exclusiveMin: true,
      },
    ],
  },
];

const FIELDS = SETTING_SECTIONS.flatMap((section) => section.fields);

const fieldSchema = (field: SettingField) => {
  let schema = z.number({ error: "Nhập một số." });
  if (field.unit === "count") schema = schema.int("Nhập số nguyên.");
  schema = field.exclusiveMin
    ? schema.gt(field.min, `Phải lớn hơn ${field.min}.`)
    : schema.min(field.min, `Không nhỏ hơn ${field.min}.`);
  return field.max === undefined
    ? schema
    : schema.max(field.max, `Không lớn hơn ${field.max}.`);
};

const tierSchema = z.object({
  minimumDays: z
    .number({ error: "Nhập số ngày." })
    .int("Nhập số nguyên.")
    .min(0, "Không nhỏ hơn 0."),
  refundPercent: z
    .number({ error: "Nhập tỷ lệ." })
    .min(0, "Không nhỏ hơn 0.")
    .max(100, "Không lớn hơn 100."),
});

export const settingsFormSchema = z
  .object({
    ...(Object.fromEntries(
      FIELDS.map((field) => [field.key, fieldSchema(field)])
    ) as Record<NumericKey, z.ZodNumber>),
    depositRefundTiers: z.array(tierSchema).min(1, "Cần ít nhất một bậc."),
  })
  .superRefine((values, context) => {
    if (values.maximumDepositRate < values.minimumDepositRate) {
      context.addIssue({
        code: "custom",
        path: ["maximumDepositRate"],
        message: "Cọc tối đa không nhỏ hơn cọc tối thiểu.",
      });
    }
    if (values.maximumAdvanceBookingDays < values.minimumAdvanceBookingDays) {
      context.addIssue({
        code: "custom",
        path: ["maximumAdvanceBookingDays"],
        message: "Đặt trước tối đa không nhỏ hơn tối thiểu.",
      });
    }
    const tiers = values.depositRefundTiers;
    tiers.forEach((tier, index) => {
      if (
        tiers.findIndex((other) => other.minimumDays === tier.minimumDays) !==
        index
      ) {
        context.addIssue({
          code: "custom",
          path: ["depositRefundTiers", index, "minimumDays"],
          message: "Mốc ngày bị trùng.",
        });
      }
      const longerNotice = tiers.filter(
        (other) => other.minimumDays > tier.minimumDays
      );
      if (
        longerNotice.some((other) => other.refundPercent < tier.refundPercent)
      ) {
        context.addIssue({
          code: "custom",
          path: ["depositRefundTiers", index, "refundPercent"],
          message: "Hủy càng sát ngày thì tỷ lệ hoàn không được cao hơn.",
        });
      }
    });
    if (!tiers.some((tier) => tier.minimumDays === 0)) {
      context.addIssue({
        code: "custom",
        path: ["depositRefundTiers"],
        message: "Cần một bậc từ 0 ngày để mọi lần hủy đều có tỷ lệ.",
      });
    }
  });

export type SettingsFormValues = z.infer<typeof settingsFormSchema>;

const PERCENT_PRECISION = 100;

const toPercent = (rate: number) =>
  Math.round(rate * 100 * PERCENT_PRECISION) / PERCENT_PRECISION;

const fromPercent = (percent: number) =>
  Math.round(percent * PERCENT_PRECISION) / (100 * PERCENT_PRECISION);

export function toSettingsForm(settings: BusinessSettings): SettingsFormValues {
  return {
    ...(Object.fromEntries(
      FIELDS.map((field) => [
        field.key,
        field.unit === "percent"
          ? toPercent(settings[field.key])
          : settings[field.key],
      ])
    ) as Record<NumericKey, number>),
    depositRefundTiers: [...settings.depositRefundTiers]
      .sort((first, second) => second.minimumDays - first.minimumDays)
      .map((tier) => ({
        minimumDays: tier.minimumDays,
        refundPercent: toPercent(tier.refundRate),
      })),
  };
}

export function fromSettingsForm(values: SettingsFormValues): BusinessSettings {
  return {
    ...(Object.fromEntries(
      FIELDS.map((field) => [
        field.key,
        field.unit === "percent"
          ? fromPercent(values[field.key])
          : values[field.key],
      ])
    ) as Record<NumericKey, number>),
    depositRefundTiers: [...values.depositRefundTiers]
      .sort((first, second) => second.minimumDays - first.minimumDays)
      .map((tier) => ({
        minimumDays: tier.minimumDays,
        refundRate: fromPercent(tier.refundPercent),
      })),
  };
}
