import type { operations } from "./schema";

/** Spring operation ids from the OpenAPI document, e.g. "dishes" or "createOrder". */
export type OperationId = keyof operations;

export type QueryOf<Id extends OperationId> = NonNullable<
  operations[Id]["parameters"]["query"]
>;

export type BodyOf<Id extends OperationId> =
  NonNullable<operations[Id]["requestBody"]> extends {
    content: { "application/json": infer Body };
  }
    ? Body
    : never;

type Responses<Id extends OperationId> = operations[Id]["responses"];

export type ResultOf<Id extends OperationId> =
  Responses<Id> extends { 200: { content: { "*/*": infer Result } } }
    ? Result
    : Responses<Id> extends { 201: { content: { "*/*": infer Result } } }
      ? Result
      : void;
