package mastercookvn.mastercookvn.accounts;

import java.util.UUID;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import mastercookvn.mastercookvn.api.*;
import mastercookvn.mastercookvn.api.ApiTypes.*;
import mastercookvn.mastercookvn.api.ApiTypes.Role;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import static mastercookvn.mastercookvn.accounts.AccountDtos.*;
import static mastercookvn.mastercookvn.api.ApiTypes.Role.*;

@RestController
@Profile({"api-review", "api"})
@RequestMapping("/api/v1")
@Tag(name = "01. Accounts")
public class AccountController {
	private final AccountOperations service;

	public AccountController(AccountOperations service) {
		this.service = service;
	}


	@GetMapping("/accounts")
	@Operation(operationId = "listAccounts", summary = "List accounts", description = "Sort fields: displayName (default: ascending), phone. q searches names and phone numbers.")
	@ApiAccess(value = BRANCH_MANAGER, rules = "UC-TK-03; BR02")
	public PageResponse<AccountView> accounts(@RequestParam(required = false) String q,
			@RequestParam(required = false) Role role, @RequestParam(required = false) Boolean locked,
			@Valid @ParameterObject PageQuery page) {
		return service.accounts(q, role, locked, page);
	}


	@PostMapping("/accounts")
	@ResponseStatus(HttpStatus.CREATED)
	@Operation(operationId = "createInternalAccount", summary = "Create an internal account")
	@ApiAccess(value = BRANCH_MANAGER, rules = "UC-TK-03; BR02")
	public AccountView createAccount(@Valid @RequestBody CreateInternalAccount request) {
		return service.createAccount(request);
	}


	@GetMapping("/accounts/{accountId}")
	@Operation(operationId = "getAccount", summary = "Get an account")
	@ApiAccess(value = BRANCH_MANAGER, rules = "UC-TK-03; BR02")
	public AccountView account(@PathVariable UUID accountId) {
		return service.account(accountId);
	}


	@PutMapping("/accounts/{accountId}")
	@Operation(operationId = "updateAccount", summary = "Update an account and its roles", description = "Cannot remove the last branch manager role. Preserves an existing linked CUSTOMER role. Not a self-service role assignment endpoint.")
	@ApiAccess(value = BRANCH_MANAGER, rules = "UC-TK-03; BR02")
	public AccountView updateAccount(@PathVariable UUID accountId, @Valid @RequestBody UpdateAccount request) {
		return service.updateAccount(accountId, request);
	}


	@PutMapping("/accounts/{accountId}/lock")
	@Operation(operationId = "setAccountLock", summary = "Lock or unlock an account")
	@ApiAccess(value = BRANCH_MANAGER, rules = "UC-TK-03; BR02; TS27")
	public AccountView lock(@PathVariable UUID accountId, @Valid @RequestBody AccountLock request) {
		return service.lock(accountId, request);
	}


	@PutMapping("/accounts/{accountId}/password")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@Operation(operationId = "resetAccountPassword", summary = "Reset an account password", description = "The manager communicates the new password outside the system. No email or OTP flow.")
	@ApiAccess(value = BRANCH_MANAGER, rules = "UC-TK-03; BR02")
	public void reset(@PathVariable UUID accountId, @Valid @RequestBody ResetPassword request) {
		service.reset(accountId, request);
	}


	@GetMapping("/customers")
	@Operation(operationId = "listCustomers", summary = "Find customer profiles for on-behalf bookings", description = "q searches names and phone numbers; phone matches the normalized number exactly. Sort fields: name (default: ascending), phone. Does not create an account.")
	@ApiAccess(value = CONSULTANT, rules = "UC-DT-02; BR02")
	public PageResponse<CustomerView> customers(@RequestParam(required = false) String q,
			@RequestParam(required = false) String phone, @Valid @ParameterObject PageQuery page) {
		return service.customers(q, phone, page);
	}
}
