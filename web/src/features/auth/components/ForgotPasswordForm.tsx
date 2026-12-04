import { Alert } from "@/components/ui/Alert";
import { Button } from "@/components/ui/Button";
import { siteConfig } from "@/config/site";

export function ForgotPasswordForm({ onBack }: { onBack: () => void }) {
  return (
    <div className="contents">
      <div className="l-stack gap-1">
        <h2 className="auth-title">Đặt lại mật khẩu</h2>
        <p className="text-small text-soft">
          Mật khẩu được đặt lại qua nhân viên cửa hàng.
        </p>
      </div>
      <Alert tone="info">
        Gọi <strong>{siteConfig.phone}</strong> hoặc đến cửa hàng, cung cấp số
        điện thoại đăng nhập. Nhân viên sẽ đặt mật khẩu mới cho bạn.
      </Alert>
      <Button variant="text" size="sm" onClick={onBack}>
        Quay lại đăng nhập
      </Button>
    </div>
  );
}
