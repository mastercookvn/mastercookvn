import { fireEvent, render, screen } from "@testing-library/react";
import { useState } from "react";
import { describe, expect, it } from "vitest";

import { formatAmountText } from "@/lib/format";

import { CountField } from "./CountInput";

function Harness({ minimum = 0 }: { minimum?: number }) {
  const [value, setValue] = useState(10);
  return (
    <>
      <CountField
        id="count"
        label="Số bàn"
        value={value}
        onValueChange={(next) => next >= minimum && setValue(next)}
      />
      <output>{value}</output>
    </>
  );
}

const box = () => screen.getByLabelText<HTMLInputElement>("Số bàn");
const type = (text: string) =>
  fireEvent.change(box(), { target: { value: text } });

describe("CountField", () => {
  it("stays empty when cleared and takes the next digits as typed", () => {
    render(<Harness />);
    type("");
    expect(box()).toHaveValue("");
    type("1");
    type("12");
    expect(box()).toHaveValue("12");
    expect(screen.getByRole("status")).toHaveTextContent("12");
  });

  it("drops leading zeros", () => {
    render(<Harness />);
    type("010");
    expect(box()).toHaveValue("10");
  });

  it("shows the kept value again after leaving a box the owner refused to clear", () => {
    render(<Harness minimum={1} />);
    type("");
    expect(box()).toHaveValue("");
    fireEvent.blur(box());
    expect(box()).toHaveValue("10");
  });
});

describe("formatAmountText", () => {
  it("keeps a cleared money box empty", () => {
    expect(formatAmountText("")).toBe("");
    expect(formatAmountText("0")).toBe("0");
    expect(formatAmountText("01000000")).toBe("1.000.000");
  });
});
