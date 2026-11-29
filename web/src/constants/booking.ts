export const MENU_MODE = {
  Set: "set",
  Custom: "custom",
} as const;

export type MenuMode = (typeof MENU_MODE)[keyof typeof MENU_MODE];

export const MENU_MODE_LABEL: Record<MenuMode, string> = {
  [MENU_MODE.Set]: "Chọn set có sẵn",
  [MENU_MODE.Custom]: "Tự chọn món",
};

export const BOOKING_STEP = {
  Event: "event",
  Contact: "contact",
  Menu: "menu",
  Services: "services",
  Review: "review",
  Sent: "sent",
} as const;

export type BookingStep = (typeof BOOKING_STEP)[keyof typeof BOOKING_STEP];
