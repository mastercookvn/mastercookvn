import { Reveal } from "@/components/motion/Reveal";

export function ServicesHeader() {
  return (
    <div className="l-stack gap-1.5">
      <Reveal as="h1" variant="up" immediate className="h1-page">
        Dịch vụ và chính sách
      </Reveal>
      <p className="text-soft">
        Giá và điều khoản được ghi rõ trong hợp đồng trước khi bạn đồng ý.
      </p>
    </div>
  );
}
