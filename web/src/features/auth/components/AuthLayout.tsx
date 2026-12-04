import type { ReactNode } from "react";

import {
  ClipboardIcon,
  LockIcon,
  PhoneIcon,
  ShieldIcon,
} from "@/components/icons";
import { MaskImage } from "@/components/motion/MaskImage";
import { MEDIA_FOLDER, mediaKey } from "@/lib/media";
import { Reveal } from "@/components/motion/Reveal";

export function AuthLayout({ children }: { children: ReactNode }) {
  return (
    <div className="auth">
      <div className="auth-media">
        <MaskImage
          imageKey={mediaKey(MEDIA_FOLDER.Scenes, "auth.jpg")}
          alt=""
          sizes="(max-width: 760px) 100vw, 520px"
        />
        <Reveal as="h2" variant="up" delayMs={400}>
          Chào mừng bạn
        </Reveal>
        <Reveal as="div" variant="up" delayMs={520}>
          <ol className="auth-flow">
            <li>
              <PhoneIcon size={18} />
              Đăng nhập bằng số điện thoại.
            </li>
            <li>
              <ShieldIcon size={18} />
              Tạo tài khoản chỉ cần họ tên, số điện thoại và mật khẩu.
            </li>
            <li>
              <LockIcon size={18} />
              Quên mật khẩu? Nhân viên cửa hàng sẽ đặt lại giúp bạn.
            </li>
            <li>
              <ClipboardIcon size={18} />
              Đơn chúng tôi đặt giúp bạn sẽ tự hiện trong tài khoản.
            </li>
          </ol>
        </Reveal>
        <Reveal as="p" variant="up" delayMs={640}>
          Nhân viên cũng đăng nhập tại đây.
        </Reveal>
      </div>
      <div className="auth-form">{children}</div>
    </div>
  );
}
