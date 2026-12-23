import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import { test } from "node:test";
import { runInNewContext } from "node:vm";

const source = readFileSync(
  new URL("../../main/resources/static/swagger-demo.js", import.meta.url),
  "utf8"
);

function element() {
  return {
    children: [],
    attributes: {},
    append(...children) {
      this.children.push(...children);
    },
    prepend(child) {
      this.children.unshift(child);
    },
    setAttribute(name, value) {
      this.attributes[name] = value;
    },
    addEventListener(name, handler) {
      this[name] = handler;
    },
  };
}

async function setup(replies) {
  const document = {
    currentScript: { src: "https://example.test/backend/swagger-demo.js" },
    body: element(),
    createElement: element,
  };
  const calls = [];
  const authorizations = [];
  let clearCount = 0;
  let complete;
  const ui = {
    authActions: {
      logout() {
        clearCount++;
        authorizations.length = 0;
      },
    },
    preauthorizeApiKey(...args) {
      authorizations.push(args);
    },
  };
  const window = {
    SwaggerUIBundle(options) {
      complete = options.onComplete;
      return ui;
    },
  };
  runInNewContext(source, {
    document,
    window,
    URL,
    async fetch(url, options) {
      calls.push([url.href, options]);
      const reply = replies.shift();
      assert.ok(reply, "Unexpected request");
      return {
        ok: reply.status < 400,
        status: reply.status,
        json: async () => {
          if (reply.html) throw new SyntaxError("Invalid JSON");
          return reply.body;
        },
      };
    },
  });
  window.ui = window.SwaggerUIBundle({});
  complete();
  await new Promise(setImmediate);
  const toolbar = document.body.children[0];
  return {
    toolbar,
    buttons: toolbar.children[2].children,
    status: toolbar.children[3],
    calls,
    authorizations,
    clearCount: () => clearCount,
    async completeAgain() {
      complete();
      await new Promise(setImmediate);
    },
    toolbarCount: () => document.body.children.length,
    async click(index) {
      await toolbar.children[2].children[index].click();
      await new Promise(setImmediate);
    },
  };
}

test("role login authorizes Swagger and logout revokes the real token family", async () => {
  const page = await setup([
    { status: 200, body: ["CUSTOMER"] },
    {
      status: 200,
      body: {
        accessToken: "access",
        refreshToken: "refresh",
        account: { displayName: "Khách demo" },
      },
    },
    { status: 204 },
  ]);
  assert.equal(page.toolbar.lang, "vi");
  assert.equal(page.status.attributes.role, "status");
  await page.click(0);
  assert.deepEqual(page.authorizations, [["bearerAuth", "access"]]);
  assert.equal(
    page.calls[1][0],
    "https://example.test/backend/api/v1/demo/session/CUSTOMER"
  );
  assert.equal(page.calls[1][1].credentials, "omit");
  await page.click(1);
  assert.equal(page.authorizations.length, 0);
  assert.equal(page.calls[2][1].method, "DELETE");
  assert.equal(page.calls[2][1].body, '{"refreshToken":"refresh"}');
  assert.match(page.status.textContent, /Đã đăng xuất/);
});

test("failed role switch clears previous Swagger authorization", async () => {
  const page = await setup([
    { status: 200, body: ["CUSTOMER", "CONSULTANT"] },
    {
      status: 200,
      body: {
        accessToken: "old-access",
        refreshToken: "old-refresh",
        account: { displayName: "Khách demo" },
      },
    },
    { status: 204 },
    { status: 409, body: { detail: "Tài khoản demo bị khóa." } },
  ]);
  await page.click(0);
  await page.click(1);
  assert.equal(page.authorizations.length, 0);
  assert.equal(page.clearCount(), 2);
  assert.match(page.status.textContent, /Tài khoản demo bị khóa/);
  assert.equal(page.buttons[1].attributes["aria-disabled"], "false");
});

test("missing mappings explain configuration without inventing demo accounts", async () => {
  const page = await setup([{ status: 200, body: [] }]);
  assert.equal(page.buttons.length, 1);
  assert.match(page.status.textContent, /app.demo.accounts/);
});

test("non-JSON server failure shows its HTTP status", async () => {
  const page = await setup([{ status: 502, html: true }]);
  assert.match(page.status.textContent, /502/);
});

test("reloading the Swagger specification keeps one toolbar and revokes the original session", async () => {
  const page = await setup([
    { status: 200, body: ["CUSTOMER"] },
    {
      status: 200,
      body: {
        accessToken: "access",
        refreshToken: "original-refresh",
        account: { displayName: "Khách demo" },
      },
    },
    { status: 204 },
  ]);
  await page.click(0);
  await page.completeAgain();
  assert.equal(page.toolbarCount(), 1);
  await page.click(1);
  assert.equal(page.calls[2][1].method, "DELETE");
  assert.equal(page.calls[2][1].body, '{"refreshToken":"original-refresh"}');
});
