import { apiRequest, HTTP_METHOD } from "./client";
import type { BodyOf, QueryOf, ResultOf } from "./operations";

// UC-TK-01..03: session, password and internal accounts.
// Registration, sign-in, refresh and sign-out issue tokens, so they are server-only, in accountTokens.ts.

export const getCurrentSession = () =>
  apiRequest<ResultOf<"currentAccount">>({
    method: HTTP_METHOD.Get,
    path: "/auth/session",
  });

export const changePassword = (body: BodyOf<"changePassword">) =>
  apiRequest<void>({ method: HTTP_METHOD.Put, path: "/auth/password", body });

export const listAccounts = (query: QueryOf<"listAccounts"> = {}) =>
  apiRequest<ResultOf<"listAccounts">>({
    method: HTTP_METHOD.Get,
    path: "/accounts",
    query,
  });

export const getAccount = (accountId: string) =>
  apiRequest<ResultOf<"getAccount">>({
    method: HTTP_METHOD.Get,
    path: `/accounts/${accountId}`,
  });

export const createAccount = (body: BodyOf<"createInternalAccount">) =>
  apiRequest<ResultOf<"createInternalAccount">>({
    method: HTTP_METHOD.Post,
    path: "/accounts",
    body,
  });

export const updateAccount = (
  accountId: string,
  body: BodyOf<"updateAccount">
) =>
  apiRequest<ResultOf<"updateAccount">>({
    method: HTTP_METHOD.Put,
    path: `/accounts/${accountId}`,
    body,
  });

export const setAccountLock = (
  accountId: string,
  body: BodyOf<"setAccountLock">
) =>
  apiRequest<ResultOf<"setAccountLock">>({
    method: HTTP_METHOD.Put,
    path: `/accounts/${accountId}/lock`,
    body,
  });

export const resetAccountPassword = (
  accountId: string,
  body: BodyOf<"resetAccountPassword">
) =>
  apiRequest<void>({
    method: HTTP_METHOD.Put,
    path: `/accounts/${accountId}/password`,
    body,
  });

export const searchCustomers = (query: QueryOf<"listCustomers"> = {}) =>
  apiRequest<ResultOf<"listCustomers">>({
    method: HTTP_METHOD.Get,
    path: "/customers",
    query,
  });
