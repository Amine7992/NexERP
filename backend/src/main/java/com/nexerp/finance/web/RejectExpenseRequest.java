package com.nexerp.finance.web;

import jakarta.validation.constraints.Size;

public record RejectExpenseRequest(@Size(max = 500) String reason) {
}
