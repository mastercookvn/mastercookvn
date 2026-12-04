import { apiRequest, HTTP_METHOD } from "./client";
import type { BodyOf, QueryOf, ResultOf } from "./operations";

// UC-TK-01..03: registration, session, password and internal accounts.

export const registerCustomer = (body: BodyOf<"register">) =>
  apiRequest<ResultOf<"register">>({
    method: HTTP_METHOD.Post,
    path: "/auth/registrations",
    body,
  });

export const signIn = (body: BodyOf<"signIn">) =>
  apiRequest<ResultOf<"signIn">>({
    method: HTTP_METHOD.Post,
    path: "/auth/session",
    body,
  });

export const signOut = () =>
  apiRequest<void>({ method: HTTP_METHOD.Delete, path: "/auth/session" });

export const getCurrentSession = () =>
  apiRequest<ResultOf<"session">>({
    method: HTTP_METHOD.Get,
    path: "/auth/session",
  });

export const changePassword = (body: BodyOf<"changePassword">) =>
  apiRequest<void>({ method: HTTP_METHOD.Put, path: "/auth/password", body });

export const listAccounts = (query: QueryOf<"accounts"> = {}) =>
  apiRequest<ResultOf<"accounts">>({
    method: HTTP_METHOD.Get,
    path: "/accounts",
    query,
  });

export const getAccount = (accountId: string) =>
  apiRequest<ResultOf<"account">>({
    method: HTTP_METHOD.Get,
    path: `/accounts/${accountId}`,
  });

export const createAccount = (body: BodyOf<"createAccount">) =>
  apiRequest<ResultOf<"createAccount">>({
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

export const setAccountLock = (accountId: string, body: BodyOf<"lock">) =>
  apiRequest<ResultOf<"lock">>({
    method: HTTP_METHOD.Put,
    path: `/accounts/${accountId}/lock`,
    body,
  });

export const resetAccountPassword = (
  accountId: string,
  body: BodyOf<"reset">
) =>
  apiRequest<void>({
    method: HTTP_METHOD.Put,
    path: `/accounts/${accountId}/password`,
    body,
  });

export const searchCustomers = (query: QueryOf<"customers"> = {}) =>
  apiRequest<ResultOf<"customers">>({
    method: HTTP_METHOD.Get,
    path: "/customers",
    query,
  });
