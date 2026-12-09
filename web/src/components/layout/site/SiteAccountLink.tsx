import { ROUTES } from "@/constants/routes";
import { getSession } from "@/lib/auth";

import { CustomerNoticeCount } from "@/features/account/components/orders/CustomerNoticeCount";

import { SignInLink } from "./SignInLink";
import { SiteAccountMenu } from "./SiteAccountMenu";

export async function SiteAccountLink() {
  const session = await getSession();
  if (!session) return <SignInLink />;

  return session.kind === "staff" ? (
    <SiteAccountMenu
      name={session.name}
      accountHref={ROUTES.workspace}
      accountLabel="Khu làm việc"
    />
  ) : (
    <SiteAccountMenu
      name={session.name}
      accountHref={ROUTES.account}
      accountLabel="Tài khoản của tôi"
      notice={<CustomerNoticeCount phone={session.phone} />}
    />
  );
}
