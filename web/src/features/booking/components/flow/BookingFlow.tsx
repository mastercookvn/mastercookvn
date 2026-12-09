"use client";

import { useRouter } from "next/navigation";
import { Suspense, useEffect, useRef, useState } from "react";

import { ChevronLeftIcon } from "@/components/icons";
import { Button } from "@/components/ui/Button";
import { useToast } from "@/components/ui/Toast";
import { BOOKING_STEP, type BookingStep } from "@/constants/booking";
import { ROUTES } from "@/constants/routes";
import { useQueryParam } from "@/hooks/useQueryParam";
import { useBusinessSettings } from "@/hooks/useBusinessSettings";
import { useToday } from "@/hooks/useToday";
import { submitOrder } from "@/lib/backend/actions";
import { dispatch } from "@/lib/backend/client";
import { ORDER_CHANNEL } from "@/constants/orders";
import {
  readDemoState,
  updateDemoState,
  useDemoLoaded,
  useDemoState,
  type BookingMeal,
} from "@/lib/demoStore";

import { ContactStep } from "@/features/booking/components/contact/ContactStep";
import { EventStep } from "@/features/booking/components/event/EventStep";
import { MenuStep } from "@/features/booking/components/menu/MenuStep";
import { OrderReview } from "@/features/booking/components/review/OrderReview";
import { OrderSentState } from "@/features/booking/components/review/OrderSentState";
import { ServicesStep } from "@/features/booking/components/services/ServicesStep";
import { BookingSummary } from "@/features/booking/components/summary/BookingSummary";
import {
  contactErrors,
  estimateMeal,
  mealInfoErrors,
  mealMenuErrors,
} from "@/features/booking/lib/estimate";

import {
  MealPagerProvider,
  useMealPager,
} from "@/features/booking/lib/mealPager";

import { BookingStepper } from "./BookingStepper";

const STEPS: { step: BookingStep; label: string; next: string }[] = [
  { step: BOOKING_STEP.Event, label: "Thông tin tiệc", next: "Tiếp tục" },
  { step: BOOKING_STEP.Contact, label: "Người đặt", next: "Tiếp tục chọn món" },
  { step: BOOKING_STEP.Menu, label: "Chọn món", next: "Tiếp tục chọn dịch vụ" },
  { step: BOOKING_STEP.Services, label: "Dịch vụ", next: "Xem lại đơn" },
  { step: BOOKING_STEP.Review, label: "Xem lại", next: "Gửi đơn" },
];

type SignedInCustomer = { name: string; phone: string } | null;

function BookingSteps({ customer }: { customer: SignedInCustomer }) {
  const signedIn = customer !== null;
  const [param, setParam] = useQueryParam("step");
  const router = useRouter();
  const showToast = useToast();
  const [showErrors, setShowErrors] = useState(false);
  const [attempt, setAttempt] = useState(0);
  const flowRef = useRef<HTMLDivElement>(null);
  const loaded = useDemoLoaded();
  const [submitting, setSubmitting] = useState(false);
  const submitLock = useRef(false);

  // The lock stays on after a successful send so a second click queued before the
  // Sent screen renders is ignored; coming back to the form releases it.
  useEffect(() => {
    if (param !== BOOKING_STEP.Sent) submitLock.current = false;
  }, [param]);

  const meals = useDemoState((state) => state.estimate);
  const pager = useMealPager(meals.length);
  const dishes = useDemoState((state) => state.dishes);
  const services = useDemoState((state) => state.services);
  const menuSets = useDemoState((state) => state.menuSets);
  const catalog = { dishes, services, menuSets };
  const savedContact = useDemoState((state) => state.bookingContact);
  const contact = customer ? { ...savedContact, ...customer } : savedContact;
  const today = useToday();
  const settings = useBusinessSettings();
  const estimates = meals.map((meal) =>
    estimateMeal(meal, catalog, today, settings)
  );

  const requested = Math.max(
    0,
    STEPS.findIndex(({ step }) => step === param)
  );

  const mealProblems = (check: (meal: BookingMeal) => string[]) =>
    meals.flatMap((meal, index) =>
      check(meal).map((problem) => `Bữa ${index + 1}: ${problem}`)
    );
  const problemsByStep: Record<BookingStep, string[]> = {
    [BOOKING_STEP.Event]: mealProblems((meal) =>
      mealInfoErrors(meal, today, settings)
    ),
    [BOOKING_STEP.Contact]: Object.values(contactErrors(contact)).filter(
      (problem) => problem !== null
    ),
    [BOOKING_STEP.Menu]: mealProblems((meal) => mealMenuErrors(meal, catalog)),
    [BOOKING_STEP.Services]: [],
    [BOOKING_STEP.Review]: estimates.flatMap((estimate) => estimate.errors),
    [BOOKING_STEP.Sent]: [],
  };
  const firstIncomplete = STEPS.findIndex(
    ({ step }) => problemsByStep[step].length > 0
  );
  /** The furthest step the customer may open: every step before it is complete. */
  const reachable = firstIncomplete === -1 ? STEPS.length - 1 : firstIncomplete;
  // A shared link or the back button can land past an unfinished step: show that step instead.
  const current = loaded ? Math.min(requested, reachable) : requested;
  const { step, next } = STEPS[current];
  const problems = problemsByStep[step];

  const correctedStep =
    loaded && param !== BOOKING_STEP.Sent && requested > reachable
      ? STEPS[reachable].step
      : null;
  // Keep the address bar on the step shown, so finishing it does not jump ahead.
  useEffect(() => {
    if (!correctedStep) return;
    const params = new URLSearchParams(window.location.search);
    if (correctedStep === BOOKING_STEP.Event) params.delete("step");
    else params.set("step", correctedStep);
    const query = params.toString();
    window.history.replaceState(
      null,
      "",
      query ? `${window.location.pathname}?${query}` : window.location.pathname
    );
  }, [correctedStep]);

  // Bring the first field to fix into view after a blocked "Tiếp tục".
  useEffect(() => {
    if (!attempt) return;
    const target = flowRef.current?.querySelector<HTMLElement>(
      '[aria-invalid="true"], .meal-card-foot'
    );
    target?.scrollIntoView({ behavior: "smooth", block: "center" });
    target?.focus({ preventScroll: true });
  }, [attempt]);

  if (param === BOOKING_STEP.Sent) return <OrderSentState />;

  const goTo = (target: BookingStep) => {
    setShowErrors(false);
    pager.settle();
    setParam(target === BOOKING_STEP.Event ? null : target);
    window.scrollTo(0, 0);
  };

  const submit = () => {
    if (!signedIn) {
      showToast("Đăng nhập để gửi đơn, lựa chọn của bạn vẫn được giữ", "info");
      router.push(
        `${ROUTES.login}?next=${encodeURIComponent(`${ROUTES.booking}?step=${BOOKING_STEP.Review}`)}`
      );
      return;
    }
    if (submitLock.current) return;
    submitLock.current = true;
    setSubmitting(true);

    const submissionKey =
      readDemoState().bookingSubmissionKey ?? crypto.randomUUID();
    updateDemoState({ bookingSubmissionKey: submissionKey });

    // Placeholder for POST /orders with an Idempotency-Key header: a resent key
    // returns the order already created for it.
    const outcome = dispatch(
      submitOrder,
      {
        contact,
        meals,
        channel: ORDER_CHANNEL.Online,
        submissionKey,
      },
      contact.name
    );
    setSubmitting(false);
    if (!outcome.ok) {
      submitLock.current = false;
      console.error("Could not send booking", outcome.errors);
      showToast(
        outcome.errors[0] ?? "Chưa gửi được đơn, vui lòng thử lại",
        "error"
      );
      return;
    }
    updateDemoState({ bookingSubmissionKey: null });
    goTo(BOOKING_STEP.Sent);
  };

  const proceed = () => {
    if (problems.length) {
      const mealErrors = {
        [BOOKING_STEP.Event]: (meal: BookingMeal) =>
          mealInfoErrors(meal, today, settings),
        [BOOKING_STEP.Menu]: (meal: BookingMeal) =>
          mealMenuErrors(meal, catalog),
      }[step as string];
      const firstBadMeal = mealErrors
        ? meals.findIndex((meal) => mealErrors(meal).length > 0)
        : -1;
      if (firstBadMeal !== -1) pager.goTo(firstBadMeal);
      setShowErrors(true);
      setAttempt((count) => count + 1);
      return;
    }
    if (step === BOOKING_STEP.Review) {
      submit();
      return;
    }
    goTo(STEPS[current + 1].step);
  };

  return (
    <>
      <BookingStepper
        steps={STEPS.map(({ label }) => label)}
        current={current}
        reachable={reachable}
        onSelect={(index) => goTo(STEPS[index].step)}
      />
      <div className="l-grid l-grid-main">
        <div ref={flowRef} key={step} className="tab-panel l-stack gap-4">
          {step === BOOKING_STEP.Event ? (
            <EventStep showErrors={showErrors} />
          ) : null}
          {step === BOOKING_STEP.Contact ? (
            <ContactStep
              contact={contact}
              signedIn={signedIn}
              showErrors={showErrors}
            />
          ) : null}
          {step === BOOKING_STEP.Menu ? (
            <MenuStep showErrors={showErrors} />
          ) : null}
          {step === BOOKING_STEP.Services ? <ServicesStep /> : null}
          {step === BOOKING_STEP.Review ? (
            <OrderReview
              meals={meals}
              estimates={estimates}
              contact={contact}
              onEdit={goTo}
            />
          ) : null}
        </div>
        <BookingSummary
          meals={meals}
          estimates={estimates}
          problems={showErrors ? problems : []}
          listProblems={step === BOOKING_STEP.Review}
        >
          <div className="booking-actions">
            {current > 0 ? (
              <Button
                size="sm"
                aria-label="Quay lại bước trước"
                onClick={() => goTo(STEPS[current - 1].step)}
              >
                <ChevronLeftIcon size={16} />
                Quay lại
              </Button>
            ) : null}
            <Button
              variant="primary"
              size="sm"
              disabled={submitting}
              onClick={proceed}
            >
              {submitting ? "Đang gửi đơn..." : next}
            </Button>
          </div>
        </BookingSummary>
      </div>
    </>
  );
}

export function BookingFlow({ customer }: { customer: SignedInCustomer }) {
  return (
    <Suspense fallback={null}>
      <MealPagerProvider>
        <BookingSteps customer={customer} />
      </MealPagerProvider>
    </Suspense>
  );
}
