/** Long enough for the target page to load its catalog and render the card. */
const WAIT_FOR_TARGET_MS = 4000;
const SPOTLIGHT_MS = 2400;

// A paginated grid has to turn to the card's page before the card exists.
let pending: string | null = null;
const listeners = new Set<() => void>();

const setPending = (id: string | null) => {
  pending = id;
  listeners.forEach((listener) => listener());
};

export const pendingSpotlight = () => pending;

export function subscribeSpotlight(listener: () => void) {
  listeners.add(listener);
  return () => {
    listeners.delete(listener);
  };
}

/**
 * Scrolls to the element with `id` once it is on the page, focuses it and
 * pulses it, so a customer arriving from the site search sees what they picked.
 */
export function spotlight(id: string) {
  const started = performance.now();
  setPending(id);
  const find = () => {
    const target = document.getElementById(id);
    if (!target) {
      if (performance.now() - started < WAIT_FOR_TARGET_MS) {
        requestAnimationFrame(find);
      } else {
        console.warn(`Spotlight target #${id} did not appear on the page`);
        if (pending === id) setPending(null);
      }
      return;
    }
    if (pending === id) setPending(null);
    const reduceMotion = window.matchMedia(
      "(prefers-reduced-motion: reduce)"
    ).matches;
    target.scrollIntoView({
      behavior: reduceMotion ? "auto" : "smooth",
      block: "center",
    });
    // Keyboard and screen reader users continue from what they picked.
    if (!target.hasAttribute("tabindex")) target.tabIndex = -1;
    target.setAttribute("data-spotlight-target", "");
    target.focus({ preventScroll: true });
    target.removeAttribute("data-spotlight");
    // Restart the pulse when the same card is picked twice in a row.
    void target.offsetWidth;
    target.setAttribute("data-spotlight", "");
    window.setTimeout(
      () => target.removeAttribute("data-spotlight"),
      SPOTLIGHT_MS
    );
  };
  requestAnimationFrame(find);
}
