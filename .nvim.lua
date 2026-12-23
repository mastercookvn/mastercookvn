local lsp = vim.lsp
local root = vim.fn.expand("%:p:h")
local project_root = vim.fs.dirname(vim.fn.fnamemodify(debug.getinfo(1, "S").source:sub(2), ":p"))
local sops_prefix = project_root .. "/deploy/"
local sops_group = vim.api.nvim_create_augroup("MastercookSops", { clear = true })
local sops_keyfile = vim.fn.expand("~/projects/homelab/secret/age.agekey")

vim.api.nvim_create_autocmd({ "BufReadPost", "BufNewFile" }, {
	group = sops_group,
	callback = function(event)
		local filename = vim.fs.normalize(vim.api.nvim_buf_get_name(event.buf))
		if filename:sub(1, #sops_prefix) ~= sops_prefix or not filename:match("%.sops%.ya?ml$") then
			return
		end

		local buffer = event.buf
		local decrypted = event.event == "BufNewFile"
		vim.bo[buffer].swapfile = false
		vim.bo[buffer].undofile = false

		local function run_sops(args, input)
			local result = vim.system(args, {
				stdin = input,
				text = true,
				env = { SOPS_AGE_KEY_FILE = sops_keyfile },
			}):wait()
			if result.code ~= 0 then
				error("SOPS failed: " .. (result.stderr or "unknown error"))
			end
			return result.stdout
		end

		local function contents()
			return table.concat(vim.api.nvim_buf_get_lines(buffer, 0, -1, false), "\n") .. "\n"
		end

		vim.keymap.set("n", "<localleader>d", function()
			if decrypted then
				return
			end
			if vim.bo[buffer].modified then
				error("Discard changes before decrypting")
			end
			local plaintext = run_sops({ "sops", "decrypt", "--input-type", "yaml", "--output-type", "yaml" }, contents())
			vim.api.nvim_buf_set_lines(buffer, 0, -1, false, vim.split(plaintext:gsub("\n$", ""), "\n", { plain = true }))
			decrypted = true
			vim.bo[buffer].modified = false
		end, { buffer = buffer, desc = "SOPS | Decrypt in buffer" })

		vim.api.nvim_create_autocmd("BufWriteCmd", {
			group = sops_group,
			buffer = buffer,
			callback = function(write_event)
				if vim.fs.normalize(vim.fn.fnamemodify(write_event.match, ":p")) ~= filename then
					error("Saving a SOPS buffer to another file is not supported")
				end
				if not decrypted then
					if not vim.bo[buffer].modified then
						return
					end
					error("Decrypt the SOPS buffer before editing or saving")
				end
				local ciphertext = run_sops({
					"sops", "--config", project_root .. "/.sops.yaml", "encrypt",
					"--filename-override", filename, "--input-type", "yaml", "--output-type", "yaml",
				}, contents())
				local uv = vim.uv
				local file, temporary = assert(uv.fs_mkstemp(filename .. ".XXXXXX"))
				local ok, err = pcall(function()
					local existing = uv.fs_stat(filename)
					if existing then
						assert(uv.fs_fchmod(file, existing.mode % 512))
					end
					local written = assert(uv.fs_write(file, ciphertext, 0))
					assert(written == #ciphertext, "Incomplete SOPS file write")
					assert(uv.fs_close(file))
					file = nil
					assert(uv.fs_rename(temporary, filename))
				end)
				if file then
					uv.fs_close(file)
				end
				if not ok then
					uv.fs_unlink(temporary)
					error(err)
				end
				vim.bo[buffer].modified = false
			end,
		})

		vim.api.nvim_create_autocmd({ "FileWriteCmd", "FileAppendCmd" }, {
			group = sops_group,
			buffer = buffer,
			callback = function()
				error("Writing a SOPS buffer to another file is not supported")
			end,
		})

		vim.keymap.set("n", "<localleader>e", function()
			if not decrypted then
				return
			end
			vim.cmd.write()
			vim.api.nvim_buf_set_lines(buffer, 0, -1, false, vim.fn.readfile(filename))
			decrypted = false
			vim.bo[buffer].modified = false
		end, { buffer = buffer, desc = "SOPS | Encrypt and close plaintext buffer" })
	end,
})

lsp.config("tsc", {
	cmd = { "./node_modules/.bin/tsc", "--lsp", "--stdio" },
	root_dir = function(_, on_dir)
		on_dir(root)
	end,
	---@type lspconfig.settings.vtsls
	settings = {
		javascript = {
			format = {
				enable = false,
			},
		},
		typescript = {
			format = {
				enable = false,
			},
			preferences = {
				importModuleSpecifier = "shortest",
				importModuleSpecifierEnding = "minimal",
			},
		},
	},
	on_attach = function(client)
		client.server_capabilities.documentFormattingProvider = false
		client.server_capabilities.documentRangeFormattingProvider = false
	end,
} --[[@as vim.lsp.Config]])

vim.lsp.config.tinymist = {
	root_dir = function(_, on_dir)
		on_dir(root .. "/report")
	end,
	settings = {
		outputPath = "./report/build/",
		fontPaths = {
			"./report/src/assets/fonts/",
		},
		projectResolution = "lockDatabase",
		lint = {
			enabled = true,
		},
		preview = {
			refresh = "onSave",
		},
		formatterMode = "disable",
		formatterProseWrap = true,
		formatterPrintWidth = 80,
		formatterIndentSize = 4,
	},
}

vim.lsp.config.texlab = {
	settings = {
		texlab = {
			formatterLineLength = 120,
		},
	},
}

---@type integer?
local pin_typst_aucmd

pin_typst_aucmd = vim.api.nvim_create_autocmd("LspAttach", {
	pattern = "*.typ",
	callback = function(arg)
		local client = vim.lsp.get_client_by_id(arg.data.client_id)
		if client == nil or client.name ~= "tinymist" then
			return
		end
		client:request("workspace/executeCommand", {
			command = "tinymist.pinMain",
			arguments = {
				vim.fn.fnamemodify("./report/src/main.typ", ":p"),
			},
		})
		---@cast pin_typst_aucmd integer
		vim.api.nvim_del_autocmd(pin_typst_aucmd)
	end,
})

vim.api.nvim_create_autocmd("FileType", {
	pattern = "typst",
	callback = function()
		vim.opt_local.wrap = true
		vim.opt_local.linebreak = true
	end,
})

lsp.config("yamlls", {
	---@module 'lspconfig'
	---@type lspconfig.settings.yamlls
	settings = {
		yaml = {
			schemas = {
				kubernetes = {
					"deploy/**/*.yaml",
				},
			},
			kubernetesCRDStore = {
				enable = true,
				url = "https://schemas.fluxoperator.dev/catalog",
			},
		},
	},
})
