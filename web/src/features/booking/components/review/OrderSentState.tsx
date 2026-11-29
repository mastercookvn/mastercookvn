import { Mascot } from "@/components/brand/Mascot";
import { ButtonLink } from "@/components/ui/ButtonLink";
import { ROUTES } from "@/constants/routes";

export function OrderSentState() {
  return (
    <section className="order-sent" aria-live="polite">
      <div className="order-sent-stage" aria-hidden="true">
        <Mascot mood="happy" size={180} className="order-sent-mascot" />
      </div>
      <h2 className="order-sent-title">Đã gửi đơn</h2>
      <p className="order-sent-text">
        Cảm ơn bạn. Chúng tôi sẽ gọi hoặc nhắn Zalo trong hôm nay để trao đổi về
        địa điểm tổ chức.
      </p>
      <div className="l-row justify-center gap-2">
        <ButtonLink href={ROUTES.account} variant="primary">
          Xem đơn của tôi
        </ButtonLink>
        <ButtonLink href={ROUTES.home}>Về trang chủ</ButtonLink>
      </div>
    </section>
  );
}
