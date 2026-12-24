"use client";

import type { PaymentMethod } from "@/constants/payment";
import { uploadAttachment } from "@/lib/api/attachments";
import { apiErrorMessage } from "@/lib/api/error";
import { newIdempotencyKey } from "@/lib/api/client";
import {
  cancelAddendum,
  closeSettlement,
  confirmAddendumOnline,
  confirmAddendumOnPaper,
  confirmCancellation,
  confirmContractOnline,
  confirmContractOnPaper,
  createAddendum,
  recordNoShow,
  requestCancellation,
} from "@/lib/api/contracts";
import {
  recordManualPayment,
  recordRefund,
  requestOnlinePayment,
} from "@/lib/api/payments";
import { submitMealReview } from "@/lib/api/reporting";
import type { components } from "@/lib/api/schema";
import type { PaymentAllocation } from "@/lib/backend/types";
import { readDemoState } from "@/lib/demoStore";

import { mutate, once, type Outcome } from "./mutate";

type UploadPurpose = Parameters<typeof uploadAttachment>[1];

/** A picked photo arrives as a data URL; the API stores files and returns their ids. */
export async function uploadDataUrl(dataUrl: string, purpose: UploadPurpose) {
  const blob = await (await fetch(dataUrl)).blob();
  const file = new File([blob], `${purpose.toLowerCase()}.jpg`, {
    type: blob.type,
  });
  const attachment = await once("upload", [purpose, dataUrl], (key) =>
    uploadAttachment(file, purpose, key)
  );
  return attachment.id ?? "";
}

const firstPage = (pages: string[]) => {
  if (!pages[0]) throw new Error("Thiếu ảnh bản đã ký.");
  return pages[0];
};

const contractOf = (contractId: string) => {
  const contract = readDemoState().contracts.find(
    (item) => item.id === contractId
  );
  if (!contract) throw new Error("Không tìm thấy hợp đồng.");
  return contract;
};

export const confirmContractByCustomer = (contractId: string) =>
  mutate(() =>
    confirmContractOnline(contractId, {
      accepted: true,
      contentVersion: contractOf(contractId).version,
    })
  );

/** The API keeps one signed file per confirmation; extra pages are uploaded beside it. */
const uploadPages = async (pages: string[], purpose: UploadPurpose) => {
  const ids: string[] = [];
  for (const page of pages) ids.push(await uploadDataUrl(page, purpose));
  return firstPage(ids);
};

export const confirmContractByPaper = (
  contractId: string,
  signerName: string,
  pages: string[]
) =>
  mutate(async () => {
    const signedAttachmentId = await uploadPages(pages, "SIGNED_CONTRACT");
    await confirmContractOnPaper(contractId, {
      signerName: signerName.trim(),
      signedAt: new Date().toISOString(),
      signedAttachmentId,
      contentVersion: contractOf(contractId).version,
    });
  });

const addendumVersion = (addendumId: string) =>
  readDemoState().addenda.find((item) => item.id === addendumId)
    ?.contentVersion ?? "";

export type AddendumDraft = components["schemas"]["AddendumInput"];

export const draftAddendum = (mealId: string, input: AddendumDraft) =>
  mutate(() =>
    once("addendum", [mealId, input], (key) =>
      createAddendum(mealId, key, input)
    )
  );

export const acceptAddendum = (addendumId: string) =>
  mutate(() =>
    confirmAddendumOnline(addendumId, {
      accepted: true,
      contentVersion: addendumVersion(addendumId),
    })
  );

export const signAddendum = (
  addendumId: string,
  signerName: string,
  pages: string[]
) =>
  mutate(async () => {
    const signedAttachmentId = await uploadPages(pages, "SIGNED_ADDENDUM");
    await confirmAddendumOnPaper(addendumId, {
      signerName: signerName.trim(),
      signedAt: new Date().toISOString(),
      signedAttachmentId,
      contentVersion: addendumVersion(addendumId),
    });
  });

export const dropAddendum = (addendumId: string) =>
  mutate(() => cancelAddendum(addendumId));

export const createPaymentCheckout = async (
  contractId: string,
  input: { amount: number; mealId?: string; addendumId?: string },
  requestSlot: string
): Promise<Outcome<components["schemas"]["OnlinePaymentView"]>> => {
  try {
    const keySlot = `payment-checkout-key:${JSON.stringify([contractId, input])}`;
    const key = sessionStorage.getItem(keySlot) ?? newIdempotencyKey();
    sessionStorage.setItem(keySlot, key);
    const value = await requestOnlinePayment(contractId, key, input);
    if (!value.requestId) throw new Error("Thiếu mã yêu cầu thanh toán.");
    sessionStorage.setItem(requestSlot, value.requestId);
    sessionStorage.removeItem(keySlot);
    return { ok: true, value };
  } catch (error) {
    console.error("Could not create payment request", error);
    return { ok: false, errors: [apiErrorMessage(error)] };
  }
};

export const recordPayment = (input: {
  contractId: string;
  method: Exclude<PaymentMethod, "ONLINE">;
  amount: number;
  occurredAt: string;
  referenceCode: string;
  evidence: string[];
  allocations: PaymentAllocation[];
}) =>
  mutate(async () => {
    const evidenceAttachmentId = input.evidence[0]
      ? await uploadDataUrl(input.evidence[0], "PAYMENT_EVIDENCE")
      : undefined;
    const body = {
      amount: input.amount,
      method: input.method,
      occurredAt: input.occurredAt,
      referenceCode: input.referenceCode.trim(),
      evidenceAttachmentId,
      allocations: input.allocations.filter((item) => item.amount > 0),
    };
    await once("payment", [input.contractId, body], (key) =>
      recordManualPayment(input.contractId, key, body)
    );
  });

export const recordMealRefund = (input: {
  contractId: string;
  method: Exclude<PaymentMethod, "ONLINE">;
  occurredAt: string;
  referenceCode: string;
  evidence: string[];
  allocations: PaymentAllocation[];
}) =>
  mutate(async () => {
    const body = {
      amount: input.allocations.reduce((sum, item) => sum + item.amount, 0),
      method: input.method,
      occurredAt: input.occurredAt,
      referenceCode: input.referenceCode.trim(),
      evidenceAttachmentId: await uploadDataUrl(
        firstPage(input.evidence),
        "REFUND_EVIDENCE"
      ),
      allocations: input.allocations,
    };
    await once("refund", [input.contractId, body], (key) =>
      recordRefund(input.contractId, key, body)
    );
  });

export const closeMealSettlement = (mealId: string) =>
  mutate(() => once("close", mealId, (key) => closeSettlement(mealId, key)));

/** The API prices a cancellation as a request first, then applies it on confirmation. */
export async function quoteCancellation(
  orderId: string,
  mealIds: string[],
  reason: string
): Promise<Outcome<components["schemas"]["CancellationView"]>> {
  const body = { mealIds, reason };
  try {
    const value = await once("cancel-quote", [orderId, body], (key) =>
      requestCancellation(orderId, key, body)
    );
    return { ok: true, value };
  } catch (error) {
    console.error("Could not quote the cancellation", error);
    return { ok: false, errors: [apiErrorMessage(error)] };
  }
}

export const applyCancellation = (requestId: string) =>
  mutate(() =>
    once("cancel", requestId, (key) => confirmCancellation(requestId, key))
  );

export const markNoShow = (
  mealId: string,
  input: {
    reason: string;
    agreedAdditionalCharge: number;
    agreementNotes?: string;
  }
) =>
  mutate(async () => {
    await once("no-show", [mealId, input], (key) =>
      recordNoShow(mealId, key, input)
    );
  });

export const reviewMeal = (mealId: string, rating: number, comment: string) =>
  mutate(() => {
    const body = { rating, comment: comment.trim() };
    return once("review", [mealId, body], (key) =>
      submitMealReview(mealId, body, key)
    );
  });
