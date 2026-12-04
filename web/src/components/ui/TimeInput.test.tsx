import { fireEvent, render, screen } from "@testing-library/react";
import { describe, expect, it, vi } from "vitest";

import { TimeInput } from "./TimeInput";

describe("TimeInput", () => {
  it("shapes typed digits and saves the time once complete", () => {
    const onChange = vi.fn();
    render(<TimeInput id="start" value="17:30" onChange={onChange} />);
    const input = screen.getByRole("textbox");

    fireEvent.change(input, { target: { value: "183" } });
    expect(input).toHaveValue("18:3");
    expect(onChange).not.toHaveBeenCalled();

    fireEvent.change(input, { target: { value: "1830" } });
    expect(onChange).toHaveBeenLastCalledWith("18:30");
  });

  it("completes a short time on leaving the field", () => {
    const onChange = vi.fn();
    render(<TimeInput id="start" value="17:30" onChange={onChange} />);
    const input = screen.getByRole("textbox");

    fireEvent.change(input, { target: { value: "9" } });
    fireEvent.blur(input);

    expect(onChange).toHaveBeenLastCalledWith("09:00");
  });

  it("steps a quarter hour with the arrow keys", () => {
    const onChange = vi.fn();
    render(<TimeInput id="start" value="17:30" onChange={onChange} />);

    fireEvent.keyDown(screen.getByRole("textbox"), { key: "ArrowUp" });

    expect(onChange).toHaveBeenLastCalledWith("17:45");
  });
});
