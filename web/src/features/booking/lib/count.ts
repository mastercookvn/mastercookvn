export function normalizeCountInput(text: string) {
  const normalized = text.replace(/^0+(?=\d)/, "");

  return Math.max(0, Math.floor(Number(normalized) || 0));
}
