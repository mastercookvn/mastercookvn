import type { ReactNode } from "react";

export type FormulaTerm = {
  label: string;
  value: ReactNode;
  note?: ReactNode;
};

/** Reads a calculation left to right: first ÷ second = result. */
export function FormulaRow({
  dividend,
  divisor,
  result,
}: {
  dividend: FormulaTerm;
  divisor: FormulaTerm;
  result: FormulaTerm;
}) {
  const term = ({ label, value, note }: FormulaTerm) => (
    <>
      <dt>{label}</dt>
      <dd>{value}</dd>
      {note ? <dd className="formula-note">{note}</dd> : null}
    </>
  );

  return (
    <dl className="formula-row">
      <div>{term(dividend)}</div>
      <div>{term(divisor)}</div>
      <div className="is-result">{term(result)}</div>
    </dl>
  );
}
