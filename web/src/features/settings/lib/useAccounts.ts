import { useApiResource } from "@/hooks/useApiResource";
import { listAccounts } from "@/lib/api/accounts";
import { fetchAllPages, MAX_PAGE_SIZE } from "@/lib/api/pages";
import type { components } from "@/lib/api/schema";

export type AccountView = components["schemas"]["AccountView"];

const fetchAllAccounts = () =>
  fetchAllPages((page) => listAccounts({ page, size: MAX_PAGE_SIZE }));

/** UC-TK-03: every account Spring lists, customers included. */
export const useAccounts = () => useApiResource(fetchAllAccounts);
