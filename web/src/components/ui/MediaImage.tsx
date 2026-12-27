"use client";

import Image from "next/image";
import { useState, type ReactNode } from "react";

import { mediaUrl, type MediaKey } from "@/lib/media";

/** Resolves a stored media key or a URL the API returned. */
export function useMediaSrc(imageKey: MediaKey | undefined) {
  return imageKey ? mediaUrl(imageKey) : null;
}

export function MediaImage({
  imageKey,
  src: sourceUrl,
  alt,
  sizes,
  fallback = null,
  priority = false,
}: {
  imageKey?: MediaKey;
  /** A ready URL from Spring (e.g. DishView.imageUrl); wins over imageKey. */
  src?: string;
  alt: string;
  sizes: string;
  fallback?: ReactNode;
  priority?: boolean;
}) {
  const mediaSrc = useMediaSrc(imageKey);
  const localFallback =
    imageKey && !imageKey.startsWith("http") ? `/images/${imageKey}` : null;
  const src =
    sourceUrl ??
    (process.env.NODE_ENV !== "production" ? localFallback : mediaSrc);
  const [failedSrc, setFailedSrc] = useState<string | null>(null);
  const renderedSrc = failedSrc === src && localFallback ? localFallback : src;

  if (!renderedSrc || failedSrc === renderedSrc) return fallback;

  return (
    <Image
      src={renderedSrc}
      alt={alt}
      fill
      sizes={sizes}
      priority={priority}
      // Signed bucket URLs expire, so they skip the Next image cache.
      unoptimized
      className="object-cover"
      onError={() => {
        console.warn(`Media ${imageKey ?? renderedSrc} could not be loaded`);
        setFailedSrc(renderedSrc);
      }}
    />
  );
}
