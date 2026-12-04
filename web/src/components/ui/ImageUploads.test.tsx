import { act, fireEvent, render, screen } from "@testing-library/react";
import { beforeEach, describe, expect, it, vi } from "vitest";

import { ImageUploadField } from "./ImageUploadField";
import { PhotoGalleryField } from "./PhotoGalleryField";
import { resizeImage } from "@/lib/image";

vi.mock("@/lib/image", () => ({
  MAX_UPLOAD_BYTES: 5 * 1024 * 1024,
  resizeImage: vi.fn(),
}));

describe("image upload concurrency", () => {
  beforeEach(() => {
    vi.mocked(resizeImage).mockReset();
  });

  it.each(["single", "gallery"])(
    "ignores overlapping drops in %s upload",
    async (mode) => {
      let finish!: (url: string) => void;
      vi.mocked(resizeImage).mockImplementation(
        () =>
          new Promise<string>((resolve) => {
            finish = resolve;
          })
      );
      const onChange = vi.fn();
      const { container } = render(
        mode === "single" ? (
          <ImageUploadField
            id="image"
            label="Ảnh"
            alt=""
            value={null}
            onChange={onChange}
          />
        ) : (
          <PhotoGalleryField
            id="image"
            label="Ảnh"
            photos={[]}
            onChange={onChange}
          />
        )
      );
      const target = container.querySelector(
        mode === "single" ? ".image-upload-preview" : ".photo-gallery"
      )!;
      const file = new File(["image"], "test.png", { type: "image/png" });
      fireEvent.drop(target, { dataTransfer: { files: [file] } });
      fireEvent.drop(target, { dataTransfer: { files: [file] } });
      expect(resizeImage).toHaveBeenCalledOnce();
      expect(
        screen.getByLabelText("Ảnh", { selector: "input" })
      ).toBeDisabled();
      await act(async () => finish("data:image/png;base64,aW1hZ2U="));
      expect(onChange).toHaveBeenCalledOnce();
      expect(onChange).toHaveBeenCalledWith(
        mode === "single"
          ? "data:image/png;base64,aW1hZ2U="
          : ["data:image/png;base64,aW1hZ2U="]
      );
    }
  );
});
