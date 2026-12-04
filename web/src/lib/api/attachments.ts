import { apiRequest, HTTP_METHOD } from "./client";
import type { QueryOf, ResultOf } from "./operations";

export const uploadAttachment = (
  file: File,
  purpose: QueryOf<"upload">["purpose"],
  idempotencyKey: string
) => {
  const body = new FormData();
  body.append("file", file);
  return apiRequest<ResultOf<"upload">>({
    method: HTTP_METHOD.Post,
    path: "/attachments",
    query: { purpose },
    body,
    idempotencyKey,
  });
};

export const getAttachment = (attachmentId: string) =>
  apiRequest<ResultOf<"attachment">>({
    method: HTTP_METHOD.Get,
    path: `/attachments/${attachmentId}`,
  });
