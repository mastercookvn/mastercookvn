"use client";

import { useState } from "react";

import { Button } from "@/components/ui/Button";
import { PhotoGalleryField } from "@/components/ui/PhotoGalleryField";
import { TextField } from "@/components/ui/TextField";

/** UC-HD-02 1a and UC-HD-05 step 7: signer plus the scanned pages, which are required (1f). */
export function PaperSignatureForm({
  idPrefix,
  title,
  defaultSigner,
  onSubmit,
}: {
  idPrefix: string;
  title: string;
  defaultSigner: string;
  onSubmit: (input: {
    signerName: string;
    attachments: string[];
  }) => Promise<boolean>;
}) {
  const [signer, setSigner] = useState(defaultSigner);
  const [pages, setPages] = useState<string[]>([]);
  const [submitted, setSubmitted] = useState(false);
  const error =
    submitted && pages.length === 0
      ? "Cần ít nhất một ảnh bản đã ký."
      : submitted && signer.trim() === ""
        ? "Nhập người ký."
        : null;

  return (
    <section className="card l-stack">
      <h3 className="card-title card-title-flush">{title}</h3>
      <TextField
        id={`${idPrefix}-signer`}
        label="Người ký"
        value={signer}
        onChange={(event) => setSigner(event.target.value)}
      />
      <PhotoGalleryField
        id={`${idPrefix}-pages`}
        label="Ảnh các trang đã ký (bắt buộc)"
        photos={pages}
        onChange={setPages}
        max={10}
        hint="Chụp đủ các trang có chữ ký, rõ nét."
      />
      {error ? (
        <p className="field-error" role="alert">
          {error}
        </p>
      ) : null}
      <div className="l-row justify-end">
        <Button
          variant="primary"
          onClick={async () => {
            setSubmitted(true);
            if (pages.length === 0 || signer.trim() === "") return;
            if (await onSubmit({ signerName: signer, attachments: pages })) {
              setPages([]);
              setSubmitted(false);
            }
          }}
        >
          Lưu bản ký
        </Button>
      </div>
    </section>
  );
}
