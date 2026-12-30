# Validator DSL (`validator`)

Lightweight, UI-free form validation DSL in `components:common` (`com.denchic45.template.components.validator`).

## Core Types
- `Validator`: base interface with `fun validate(): Boolean`.
- `ValueValidator<T>`: validates a value provider against a list of `Condition<T>` using an `Operator`.
- `CompositeValidator`: groups validators and exposes `onValid { ... }`.
- `Condition<T>`: predicate `(T) -> Boolean` with `.observable(onResult)` decorator.
- `Operator<T>`:
  - `Operator.allEach()` *(default)*: full-execution AND — evaluates **all** fields/conditions so every error callback fires simultaneously.
  - `Operator.all()`: short-circuit AND.
  - `Operator.anyEach()`: full-execution OR.
  - `Operator.any()`: short-circuit OR.
- `String.isEmail()`: regex-based email predicate.

## Usage

```kotlin
val formValidator = compositeValidator {
    value(this@SignUpViewModel::email) {
        onResult { isValid -> emailError = if (isValid) null else "Enter a valid email" }
        check({ it.isNotBlank() && it.isEmail() })
    }
    value(this@SignUpViewModel::password) {
        onResult { isValid -> passwordError = if (isValid) null else "Password too weak" }
        check({ it.length >= 8 }) { hasMinLength = it }
        check({ it.any(Char::isDigit) }) { hasDigit = it }
    }
}

fun onSubmit() {
    formValidator.onValid { submit() }
}
```
