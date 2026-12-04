"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import { useFieldArray, useForm, type FieldErrors } from "react-hook-form";

import { CloseIcon, PlusIcon } from "@/components/icons";
import { Alert } from "@/components/ui/Alert";
import { Button } from "@/components/ui/Button";
import { PanelHeader } from "@/components/ui/PanelHeader";
import { Skeleton } from "@/components/ui/Skeleton";
import { TextField } from "@/components/ui/TextField";
import { useToast } from "@/components/ui/Toast";
import {
  DEFAULT_BUSINESS_SETTINGS,
  type BusinessSettings,
} from "@/constants/settings";
import { nowInstant, useSession } from "@/lib/backend/client";
import { formatInstant } from "@/lib/backend/rules";
import {
  updateDemoState,
  useDemoLoaded,
  useDemoState,
  type BusinessSettingsRecord,
} from "@/lib/demoStore";
import { LIVE_VALIDATION_MODE } from "@/lib/validation";

import {
  fromSettingsForm,
  SETTING_SECTIONS,
  settingsFormSchema,
  toSettingsForm,
  type SettingsFormValues,
} from "../../lib/settingsForm";

/** UC-DM-07: the branch manager edits TS01–TS27; new values apply from the moment they are saved. */
export function BusinessSettingsForm() {
  const loaded = useDemoLoaded();
  const record = useDemoState((state) => state.businessSettings);
  if (!loaded) {
    return (
      <>
        <PanelHeader title="Tham số nghiệp vụ" />
        <Skeleton className="h-96" />
      </>
    );
  }
  return (
    <SettingsEditor key={record.effectiveAt ?? "default"} record={record} />
  );
}

function SettingsEditor({ record }: { record: BusinessSettingsRecord }) {
  const showToast = useToast();
  const session = useSession();
  const {
    register,
    handleSubmit,
    reset,
    control,
    formState: { errors, isDirty },
  } = useForm<SettingsFormValues>({
    resolver: zodResolver(settingsFormSchema),
    mode: LIVE_VALIDATION_MODE,
    defaultValues: toSettingsForm(record.values),
  });
  const tiers = useFieldArray({ control, name: "depositRefundTiers" });

  const save = (values: SettingsFormValues) => {
    const next: BusinessSettings = fromSettingsForm(values);
    updateDemoState({
      businessSettings: {
        values: next,
        effectiveAt: nowInstant(),
        updatedBy: session?.name ?? "Quản lý chi nhánh",
      },
    });
    showToast("Đã lưu tham số, áp dụng từ bây giờ");
  };

  const invalid = (formErrors: FieldErrors<SettingsFormValues>) => {
    if (Object.keys(formErrors).length) {
      showToast("Còn tham số chưa hợp lệ", "error");
    }
  };

  return (
    <form noValidate onSubmit={handleSubmit(save, invalid)}>
      <PanelHeader title="Tham số nghiệp vụ" />
      <p className="text-small text-soft">
        {record.effectiveAt
          ? `Cập nhật lần cuối bởi ${record.updatedBy ?? "không rõ"} lúc ${formatInstant(record.effectiveAt)}.`
          : "Đang dùng giá trị chuẩn, chưa ai chỉnh sửa."}{" "}
        Giá trị mới áp dụng từ lúc lưu; hợp đồng đã phát hành giữ điều khoản lúc
        phát hành.
      </p>

      <div className="l-grid l-grid-3">
        {SETTING_SECTIONS.map((section) => (
          <section key={section.title} className="card l-stack">
            <h3 className="card-title card-title-flush">{section.title}</h3>
            {section.fields.map((field) => (
              <TextField
                key={field.key}
                id={`setting-${field.key}`}
                label={`${field.code} · ${field.label}`}
                type="number"
                inputMode={field.unit === "count" ? "numeric" : "decimal"}
                step={field.unit === "count" ? 1 : "any"}
                className="tabular-nums"
                hint={field.hint}
                error={errors[field.key]?.message}
                {...register(field.key, { valueAsNumber: true })}
              />
            ))}
          </section>
        ))}

        <section className="card l-stack">
          <h3 className="card-title card-title-flush">
            TS14 · Bậc hoàn cọc khi hủy
          </h3>
          <p className="text-small text-soft">
            Hủy khi còn ít nhất số ngày của bậc thì hoàn tỷ lệ của bậc đó trên
            phần cọc bắt buộc.
          </p>
          {tiers.fields.map((tier, index) => (
            <div key={tier.id} className="l-row items-start gap-2">
              <TextField
                id={`tier-${index}-days`}
                label="Còn ít nhất (ngày)"
                type="number"
                inputMode="numeric"
                step={1}
                className="tabular-nums"
                error={errors.depositRefundTiers?.[index]?.minimumDays?.message}
                {...register(`depositRefundTiers.${index}.minimumDays`, {
                  valueAsNumber: true,
                })}
              />
              <TextField
                id={`tier-${index}-rate`}
                label="Hoàn (%)"
                type="number"
                inputMode="decimal"
                step="any"
                className="tabular-nums"
                error={
                  errors.depositRefundTiers?.[index]?.refundPercent?.message
                }
                {...register(`depositRefundTiers.${index}.refundPercent`, {
                  valueAsNumber: true,
                })}
              />
              <Button
                size="sm"
                variant="text"
                aria-label={`Bỏ bậc ${index + 1}`}
                disabled={tiers.fields.length === 1}
                onClick={() => tiers.remove(index)}
              >
                <CloseIcon size={16} />
              </Button>
            </div>
          ))}
          {errors.depositRefundTiers?.root?.message ||
          errors.depositRefundTiers?.message ? (
            <Alert tone="error">
              {errors.depositRefundTiers.root?.message ??
                errors.depositRefundTiers.message}
            </Alert>
          ) : null}
          <div>
            <Button
              size="sm"
              onClick={() => tiers.append({ minimumDays: 0, refundPercent: 0 })}
            >
              <PlusIcon size={16} />
              Thêm bậc
            </Button>
          </div>
        </section>
      </div>

      <div className="form-actions l-between">
        <p className="text-small text-soft">
          Ngày lễ và phụ thu lễ dùng danh sách cố định, không sửa tại đây.
        </p>
        <div className="l-row gap-2">
          <Button
            onClick={() => reset(toSettingsForm(DEFAULT_BUSINESS_SETTINGS))}
          >
            Điền giá trị chuẩn
          </Button>
          <Button
            disabled={!isDirty}
            onClick={() => reset(toSettingsForm(record.values))}
          >
            Hoàn tác
          </Button>
          <Button type="submit" variant="primary" disabled={!isDirty}>
            Lưu tham số
          </Button>
        </div>
      </div>
    </form>
  );
}
