import type { BusinessSettings } from "@/constants/settings";
import { MEDIA_FOLDER, mediaKey } from "@/lib/media";

export type JourneyStepData = { title: string; description: string };

export const journeyStepsFor = (
  settings: Pick<BusinessSettings, "referenceRadiusKm">
): JourneyStepData[] => [
  {
    title: "Nấu tại bếp",
    description: "Món được nấu theo thực đơn bạn đã chọn, xong trước giờ tiệc.",
  },
  {
    title: "Giao đến nơi",
    description: `Chúng tôi mang món, bàn ghế và dụng cụ đến đúng giờ hẹn, trong phạm vi ${settings.referenceRadiusKm} km.`,
  },
  {
    title: "Phục vụ tại tiệc",
    description: "Nhân viên bày bàn, lên món và dọn dẹp sau tiệc.",
  },
];

export const journeyImage = (index: number) =>
  mediaKey(MEDIA_FOLDER.Scenes, `journey${index + 1}.jpg`);
