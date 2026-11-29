"use client";

import { useState } from "react";

import { StarIcon } from "@/components/icons";
import { Button } from "@/components/ui/Button";
import { EmptyState } from "@/components/ui/EmptyState";
import { TextareaField } from "@/components/ui/TextareaField";
import { useToast } from "@/components/ui/Toast";
import { recordReview } from "@/lib/backend/actions";
import { dispatch, useSession } from "@/lib/backend/client";
import type { Meal, Review } from "@/lib/backend/types";

import { mealLabel } from "../../lib/contractView";

import { StarRating } from "./StarRating";

/** UC-CS-01: one optional review per completed meal; the person who typed it is kept. */
export function ReviewForm({
  meal,
  review,
  onBehalf = false,
}: {
  meal: Meal;
  review: Review | null;
  onBehalf?: boolean;
}) {
  const showToast = useToast();
  const session = useSession();
  const [score, setScore] = useState(0);
  const [comment, setComment] = useState("");

  if (review) {
    return (
      <EmptyState>
        <StarIcon size={36} />
        <h3 className="text-body-lg font-semibold">
          {mealLabel(meal)}: {review.rating}/5 điểm
        </h3>
        {review.comment ? <p className="text-soft">{review.comment}</p> : null}
        {onBehalf ? (
          <p className="text-small text-soft">Người ghi: {review.enteredBy}</p>
        ) : null}
      </EmptyState>
    );
  }

  return (
    <form
      className="card l-stack"
      onSubmit={(event) => {
        event.preventDefault();
        const outcome = dispatch(
          recordReview,
          { mealId: meal.id, rating: score, comment },
          session?.name ?? "Khách hàng"
        );
        showToast(
          outcome.ok
            ? onBehalf
              ? "Đã ghi đánh giá của khách"
              : "Cảm ơn bạn đã đánh giá"
            : outcome.errors[0],
          outcome.ok ? "success" : "error"
        );
      }}
    >
      <h3 className="card-title card-title-flush">
        {onBehalf ? "Ghi đánh giá của khách" : "Bữa tiệc thế nào?"} ·{" "}
        {mealLabel(meal)}
      </h3>
      <p className="text-small text-soft">
        Không bắt buộc. Đánh giá giúp chúng tôi phục vụ tốt hơn và không đăng
        công khai.
      </p>
      <StarRating value={score} onChange={setScore} />
      <TextareaField
        id={`review-comment-${meal.id}`}
        label="Nhận xét"
        placeholder="Món ăn, phục vụ, thu dọn..."
        value={comment}
        onChange={(event) => setComment(event.target.value)}
      />
      <div className="l-row justify-end">
        <Button type="submit" variant="primary" disabled={score === 0}>
          Gửi đánh giá
        </Button>
      </div>
    </form>
  );
}
