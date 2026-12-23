local lsp = vim.lsp
local root = vim.fn.expand("%:p:h")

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
