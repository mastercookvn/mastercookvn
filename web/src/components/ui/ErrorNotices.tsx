"use client";

import { Toast } from "@base-ui/react/toast";

import { CloseIcon, WarningIcon } from "@/components/icons";
import { errorNoticeManager } from "@/lib/errorNotices";

const MAX_VISIBLE = 4;

function NoticeList() {
  const { toasts } = Toast.useToastManager();
  return toasts.map((toast) => (
    <Toast.Root
      key={toast.id}
      toast={toast}
      swipeDirection="right"
      className="error-notice"
    >
      <WarningIcon size={22} className="error-notice-icon" />
      <div>
        <Toast.Title className="error-notice-title">
          {toast.title ?? "Có lỗi xảy ra"}
        </Toast.Title>
        <Toast.Description className="error-notice-text" />
      </div>
      <Toast.Close className="toast-close" aria-label="Đóng thông báo lỗi">
        <CloseIcon size={16} />
      </Toast.Close>
    </Toast.Root>
  ));
}

/** Error cards in the top-right corner of every page. They stay until closed. */
export function ErrorNotices() {
  return (
    <Toast.Provider
      toastManager={errorNoticeManager}
      limit={MAX_VISIBLE}
      timeout={0}
    >
      <Toast.Portal>
        <Toast.Viewport className="error-notices" aria-label="Thông báo lỗi">
          <NoticeList />
        </Toast.Viewport>
      </Toast.Portal>
    </Toast.Provider>
  );
}
