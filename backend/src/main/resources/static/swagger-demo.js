(() => {
  const baseUrl = new URL("./", document.currentScript.src);
  let mounted = false;
  const labels = {
    CUSTOMER: "Khách hàng",
    BRANCH_MANAGER: "Quản lý chi nhánh",
    CONSULTANT: "Tư vấn viên",
    ACCOUNTANT: "Kế toán",
    STOREKEEPER: "Thủ kho",
    HR_MANAGER: "Quản lý nhân sự",
  };

  async function mount(ui) {
    const toolbar = document.createElement("section");
    toolbar.className = "swagger-demo";
    toolbar.lang = "vi";
    toolbar.setAttribute("aria-label", "Đăng nhập demo");
    const heading = document.createElement("h2");
    heading.textContent = "Đăng nhập demo";
    const warning = document.createElement("p");
    warning.textContent =
      "Tài khoản thật, quyền thật. Thao tác có thể thay đổi dữ liệu.";
    const controls = document.createElement("div");
    controls.className = "swagger-demo-controls";
    const status = document.createElement("p");
    status.setAttribute("role", "status");
    toolbar.append(heading, warning, controls, status);
    document.body.prepend(toolbar);
    let refreshToken;
    let busy = false;

    async function request(path, options) {
      const response = await fetch(new URL(path, baseUrl), {
        credentials: "omit",
        cache: "no-store",
        ...options,
      });
      if (!response.ok) {
        let problem;
        try {
          problem = await response.json();
        } catch (cause) {
          throw new Error(`Yêu cầu thất bại (${response.status}).`, { cause });
        }
        throw new Error(
          problem.detail || `Yêu cầu thất bại (${response.status}).`
        );
      }
      return response.status === 204 ? null : response.json();
    }

    async function changeRole(role) {
      if (busy) return;
      busy = true;
      for (const button of controls.children) {
        button.setAttribute("aria-disabled", "true");
      }
      ui.authActions.logout(["bearerAuth"]);
      status.textContent = "";
      try {
        if (refreshToken) {
          await request("api/v1/auth/session", {
            method: "DELETE",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify({ refreshToken }),
          });
          refreshToken = undefined;
        }
        if (role) {
          const session = await request(`api/v1/demo/session/${role}`, {
            method: "POST",
          });
          refreshToken = session.refreshToken;
          ui.preauthorizeApiKey("bearerAuth", session.accessToken);
          status.textContent = `Đã đăng nhập: ${session.account.displayName} (${labels[role] || role}).`;
        } else {
          status.textContent = "Đã đăng xuất.";
        }
      } catch (error) {
        status.textContent = `Không thể hoàn tất: ${error.message}`;
      } finally {
        busy = false;
        for (const button of controls.children) {
          button.setAttribute("aria-disabled", "false");
        }
      }
    }

    try {
      const roles = await request("api/v1/demo/roles");
      for (const role of roles) {
        const button = document.createElement("button");
        button.type = "button";
        button.textContent = labels[role] || role;
        button.addEventListener("click", () => changeRole(role));
        controls.append(button);
      }
      const logout = document.createElement("button");
      logout.type = "button";
      logout.textContent = "Đăng xuất";
      logout.addEventListener("click", () => changeRole());
      controls.append(logout);
      status.textContent = roles.length
        ? "Chọn vai trò để Swagger tự dùng token. Token chỉ giữ trong bộ nhớ trang."
        : "Chưa có tài khoản demo. Cấu hình app.demo.accounts để thêm vai trò.";
    } catch (error) {
      status.textContent = `Không tải được vai trò demo: ${error.message}`;
    }
  }

  window.SwaggerUIBundle = new Proxy(window.SwaggerUIBundle, {
    apply(target, receiver, [options]) {
      const original = options.onComplete;
      return Reflect.apply(target, receiver, [
        {
          ...options,
          onComplete(...args) {
            original?.(...args);
            if (!mounted) {
              mounted = true;
              void mount(window.ui);
            }
          },
        },
      ]);
    },
  });
})();
